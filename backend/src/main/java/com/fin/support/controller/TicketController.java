package com.fin.support.controller;

import com.fin.support.dto.*;
import com.fin.support.service.TicketService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TicketDto createTicket(@Valid @RequestBody CreateTicketRequest request) {
        return ticketService.createTicket(request);
    }

    @GetMapping
    public PagedResponse<TicketDto> listTickets(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit) {
        return ticketService.listTickets(status, priority, page, limit);
    }

    @GetMapping("/{id}")
    public TicketDto getTicket(@PathVariable String id) {
        return ticketService.getTicket(id);
    }

    @PatchMapping("/{id}")
    public TicketDto updateTicket(@PathVariable String id, @RequestBody UpdateTicketRequest request) {
        return ticketService.updateTicket(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTicket(@PathVariable String id,
                             @RequestParam(defaultValue = "false") boolean hard) {
        ticketService.deleteTicket(id, hard);
    }

    @PatchMapping("/{id}/status")
    public TicketDto advanceStatus(@PathVariable String id,
                                   @Valid @RequestBody AdvanceTicketStatusRequest request) {
        return ticketService.advanceStatus(id, request);
    }

    @PostMapping("/{id}/notes")
    @ResponseStatus(HttpStatus.CREATED)
    public NoteDto addNote(@PathVariable String id,
                           @Valid @RequestBody CreateNoteRequest request) {
        return ticketService.addNote(id, request);
    }

    @GetMapping("/{id}/notes")
    public List<NoteDto> getNotes(@PathVariable String id) {
        return ticketService.getNotes(id);
    }
}
