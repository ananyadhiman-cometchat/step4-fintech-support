package com.fin.support.service;

import com.fin.support.dto.*;
import com.fin.support.entity.SupportTicket;
import com.fin.support.entity.SupportTicket.TicketStatus;
import com.fin.support.entity.TicketNote;
import com.fin.support.repository.SupportTicketRepository;
import com.fin.support.repository.TicketNoteRepository;
import com.fin.support.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TicketService {

    private final SupportTicketRepository ticketRepository;
    private final TicketNoteRepository noteRepository;

    public TicketDto createTicket(CreateTicketRequest request) {
        String role = SecurityUtils.currentRole();
        String uid = SecurityUtils.currentUid();

        if ("guest".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Guests cannot create tickets");
        }
        if ("agent".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agents cannot create tickets");
        }

        SupportTicket.TicketCategory category;
        SupportTicket.TicketPriority priority;
        try {
            category = SupportTicket.TicketCategory.valueOf(request.getCategory());
            priority = SupportTicket.TicketPriority.valueOf(request.getPriority());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid category or priority");
        }

        String id = "fin-tkt-" + UUID.randomUUID().toString().substring(0, 8);
        SupportTicket ticket = SupportTicket.builder()
                .id(id)
                .title(request.getTitle())
                .description(request.getDescription())
                .category(category)
                .priority(priority)
                .status(TicketStatus.open)
                .customerId(uid)
                .linkedTransactionId(request.getLinkedTransactionId())
                .attachmentUrl(request.getAttachmentUrl())
                .build();

        return TicketDto.from(ticketRepository.save(ticket));
    }

    public PagedResponse<TicketDto> listTickets(String statusStr, String priorityStr, int page, int limit) {
        String role = SecurityUtils.currentRole();
        String uid = SecurityUtils.currentUid();
        PageRequest pr = PageRequest.of(page - 1, limit, Sort.by(Sort.Direction.DESC, "createdAt"));

        TicketStatus status = parseStatus(statusStr);
        SupportTicket.TicketPriority priority = parsePriority(priorityStr);

        Page<SupportTicket> result;

        if (SecurityUtils.isAdminOrManager()) {
            result = queryAll(status, priority, pr);
        } else if (SecurityUtils.isAgent()) {
            result = queryByAgent(uid, status, priority, pr);
        } else {
            // customer / guest
            result = queryByCustomer(uid, status, priority, pr);
        }

        return PagedResponse.of(result.map(TicketDto::from).toList(), page, limit, result.getTotalElements());
    }

    public TicketDto getTicket(String id) {
        SupportTicket ticket = findActiveTicket(id);
        checkReadAccess(ticket);
        return TicketDto.from(ticket);
    }

    public TicketDto updateTicket(String id, UpdateTicketRequest request) {
        SupportTicket ticket = findActiveTicket(id);
        String role = SecurityUtils.currentRole();
        String uid = SecurityUtils.currentUid();

        if (SecurityUtils.isAdminOrManager()) {
            applyFullUpdate(ticket, request);
        } else if (SecurityUtils.isAgent()) {
            if (!uid.equals(ticket.getAssignedAgentId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your ticket");
            }
            if (request.getPriority() != null) {
                ticket.setPriority(SupportTicket.TicketPriority.valueOf(request.getPriority()));
            }
            if (request.getAssignedAgentId() != null) {
                ticket.setAssignedAgentId(request.getAssignedAgentId());
            }
        } else if (SecurityUtils.isCustomer()) {
            if (!uid.equals(ticket.getCustomerId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your ticket");
            }
            if (ticket.getStatus() != TicketStatus.open && ticket.getStatus() != TicketStatus.assigned) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot edit ticket in current status");
            }
            if (request.getTitle() != null) ticket.setTitle(request.getTitle());
            if (request.getDescription() != null) ticket.setDescription(request.getDescription());
            if (request.getAttachmentUrl() != null) ticket.setAttachmentUrl(request.getAttachmentUrl());
        } else {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }

        return TicketDto.from(ticketRepository.save(ticket));
    }

    public TicketDto advanceStatus(String id, AdvanceTicketStatusRequest request) {
        SupportTicket ticket = findActiveTicket(id);
        String role = SecurityUtils.currentRole();
        String uid = SecurityUtils.currentUid();

        TicketStatus newStatus;
        try {
            newStatus = TicketStatus.valueOf(request.getStatus());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid status");
        }

        validateStatusTransition(ticket, newStatus, role, uid);
        ticket.setStatus(newStatus);
        SupportTicket saved = ticketRepository.save(ticket);

        // Auto-add note if provided
        if (request.getNote() != null && !request.getNote().isBlank()) {
            noteRepository.save(TicketNote.builder()
                    .ticketId(id)
                    .authorId(uid)
                    .content(request.getNote())
                    .isInternal(SecurityUtils.isAgent() || SecurityUtils.isAdminOrManager())
                    .build());
        }

        return TicketDto.from(saved);
    }

    public void deleteTicket(String id, boolean hard) {
        SupportTicket ticket = findActiveTicket(id);
        String role = SecurityUtils.currentRole();
        String uid = SecurityUtils.currentUid();

        if (SecurityUtils.isCustomer()) {
            if (!uid.equals(ticket.getCustomerId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your ticket");
            }
            if (ticket.getStatus() != TicketStatus.open && ticket.getStatus() != TicketStatus.assigned) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Can only cancel open or assigned tickets");
            }
            ticket.setStatus(TicketStatus.cancelled);
            ticketRepository.save(ticket);
        } else if (SecurityUtils.isAdminOrManager()) {
            if (hard && SecurityUtils.isAdmin()) {
                ticketRepository.deleteById(id);
            } else {
                ticket.setArchived(true);
                ticketRepository.save(ticket);
            }
        } else {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
    }

    public NoteDto addNote(String ticketId, CreateNoteRequest request) {
        SupportTicket ticket = findActiveTicket(ticketId);
        String uid = SecurityUtils.currentUid();
        String role = SecurityUtils.currentRole();

        if ("guest".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Guests cannot add notes");
        }
        if (SecurityUtils.isCustomer() && !uid.equals(ticket.getCustomerId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your ticket");
        }
        if (SecurityUtils.isAgent() && !uid.equals(ticket.getAssignedAgentId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your assigned ticket");
        }

        TicketNote note = TicketNote.builder()
                .ticketId(ticketId)
                .authorId(uid)
                .content(request.getContent())
                .isInternal(request.isInternal())
                .build();

        return NoteDto.from(noteRepository.save(note));
    }

    public List<NoteDto> getNotes(String ticketId) {
        SupportTicket ticket = findActiveTicket(ticketId);
        checkReadAccess(ticket);
        return noteRepository.findByTicketIdOrderByCreatedAtAsc(ticketId)
                .stream().map(NoteDto::from).toList();
    }

    // --- helpers ---

    private SupportTicket findActiveTicket(String id) {
        return ticketRepository.findByIdAndIsArchivedFalse(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found"));
    }

    private void checkReadAccess(SupportTicket ticket) {
        String uid = SecurityUtils.currentUid();
        if (SecurityUtils.isAdminOrManager()) return;
        if (SecurityUtils.isAgent() && uid.equals(ticket.getAssignedAgentId())) return;
        if (SecurityUtils.isCustomer() && uid.equals(ticket.getCustomerId())) return;
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
    }

    private void applyFullUpdate(SupportTicket ticket, UpdateTicketRequest req) {
        if (req.getTitle() != null) ticket.setTitle(req.getTitle());
        if (req.getDescription() != null) ticket.setDescription(req.getDescription());
        if (req.getPriority() != null) ticket.setPriority(SupportTicket.TicketPriority.valueOf(req.getPriority()));
        if (req.getAssignedAgentId() != null) ticket.setAssignedAgentId(req.getAssignedAgentId());
        if (req.getAttachmentUrl() != null) ticket.setAttachmentUrl(req.getAttachmentUrl());
        if (req.getLinkedTransactionId() != null) ticket.setLinkedTransactionId(req.getLinkedTransactionId());
    }

    private void validateStatusTransition(SupportTicket ticket, TicketStatus newStatus, String role, String uid) {
        TicketStatus current = ticket.getStatus();

        // State machine enforcement
        boolean allowed = switch (newStatus) {
            case assigned -> current == TicketStatus.open && SecurityUtils.isAdminOrManager();
            case in_progress -> (current == TicketStatus.assigned || current == TicketStatus.pending_review)
                    && (SecurityUtils.isAgent() || SecurityUtils.isAdminOrManager());
            case pending_review -> current == TicketStatus.in_progress
                    && (SecurityUtils.isAgent() || SecurityUtils.isAdminOrManager());
            case resolved -> current == TicketStatus.pending_review && SecurityUtils.isAdminOrManager();
            case closed -> current == TicketStatus.resolved && SecurityUtils.isAdminOrManager();
            case cancelled -> (current == TicketStatus.open || current == TicketStatus.assigned || current == TicketStatus.in_progress)
                    && (SecurityUtils.isCustomer() || SecurityUtils.isAdminOrManager());
            default -> false;
        };

        // Agent must own ticket for status advance
        if (SecurityUtils.isAgent() && !uid.equals(ticket.getAssignedAgentId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your assigned ticket");
        }
        // Customer can only cancel their own
        if (SecurityUtils.isCustomer() && newStatus == TicketStatus.cancelled
                && !uid.equals(ticket.getCustomerId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your ticket");
        }
        // Customer reopening resolved → in_progress
        if (SecurityUtils.isCustomer() && current == TicketStatus.resolved
                && newStatus == TicketStatus.in_progress && uid.equals(ticket.getCustomerId())) {
            allowed = true;
        }

        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Invalid status transition: " + current + " → " + newStatus);
        }
    }

    private TicketStatus parseStatus(String s) {
        if (s == null || s.isBlank()) return null;
        try { return TicketStatus.valueOf(s); }
        catch (IllegalArgumentException e) { throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid status filter"); }
    }

    private SupportTicket.TicketPriority parsePriority(String s) {
        if (s == null || s.isBlank()) return null;
        try { return SupportTicket.TicketPriority.valueOf(s); }
        catch (IllegalArgumentException e) { throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid priority filter"); }
    }

    private Page<SupportTicket> queryAll(TicketStatus status, SupportTicket.TicketPriority priority, PageRequest pr) {
        if (status != null && priority != null) return ticketRepository.findByIsArchivedFalseAndStatusAndPriority(status, priority, pr);
        if (status != null) return ticketRepository.findByIsArchivedFalseAndStatus(status, pr);
        if (priority != null) return ticketRepository.findByIsArchivedFalseAndPriority(priority, pr);
        return ticketRepository.findByIsArchivedFalse(pr);
    }

    private Page<SupportTicket> queryByAgent(String agentId, TicketStatus status, SupportTicket.TicketPriority priority, PageRequest pr) {
        if (status != null && priority != null) return ticketRepository.findByIsArchivedFalseAndAssignedAgentIdAndStatusAndPriority(agentId, status, priority, pr);
        if (status != null) return ticketRepository.findByIsArchivedFalseAndAssignedAgentIdAndStatus(agentId, status, pr);
        if (priority != null) return ticketRepository.findByIsArchivedFalseAndAssignedAgentIdAndPriority(agentId, priority, pr);
        return ticketRepository.findByIsArchivedFalseAndAssignedAgentId(agentId, pr);
    }

    private Page<SupportTicket> queryByCustomer(String customerId, TicketStatus status, SupportTicket.TicketPriority priority, PageRequest pr) {
        if (status != null && priority != null) return ticketRepository.findByIsArchivedFalseAndCustomerIdAndStatusAndPriority(customerId, status, priority, pr);
        if (status != null) return ticketRepository.findByIsArchivedFalseAndCustomerIdAndStatus(customerId, status, pr);
        if (priority != null) return ticketRepository.findByIsArchivedFalseAndCustomerIdAndPriority(customerId, priority, pr);
        return ticketRepository.findByIsArchivedFalseAndCustomerId(customerId, pr);
    }
}
