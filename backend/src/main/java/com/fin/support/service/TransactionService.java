package com.fin.support.service;

import com.fin.support.dto.*;
import com.fin.support.entity.Transaction;
import com.fin.support.entity.Transaction.TransactionStatus;
import com.fin.support.entity.Transaction.TransactionType;
import com.fin.support.repository.TransactionRepository;
import com.fin.support.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;

    public TransactionDto createTransaction(CreateTransactionRequest request) {
        if (!SecurityUtils.isAdminOrManager()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Manager or admin access required");
        }

        TransactionType type;
        try {
            type = TransactionType.valueOf(request.getType());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid transaction type");
        }

        TransactionStatus status = TransactionStatus.pending;
        if (request.getStatus() != null) {
            try {
                status = TransactionStatus.valueOf(request.getStatus());
            } catch (IllegalArgumentException e) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid status");
            }
        }

        String id = "fin-txn-" + UUID.randomUUID().toString().substring(0, 8);
        Transaction txn = Transaction.builder()
                .id(id)
                .customerId(request.getCustomerId())
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .type(type)
                .status(status)
                .description(request.getDescription())
                .referenceCode(request.getReferenceCode())
                .imageUrl(request.getImageUrl())
                .build();

        return TransactionDto.from(transactionRepository.save(txn));
    }

    public PagedResponse<TransactionDto> listTransactions(String statusStr, String typeStr, int page, int limit) {
        String uid = SecurityUtils.currentUid();
        String role = SecurityUtils.currentRole();
        PageRequest pr = PageRequest.of(page - 1, limit, Sort.by(Sort.Direction.DESC, "createdAt"));

        TransactionStatus status = parseStatus(statusStr);
        TransactionType type = parseType(typeStr);

        Page<Transaction> result;
        if (SecurityUtils.isCustomer()) {
            result = queryByCustomer(uid, status, type, pr);
        } else if (SecurityUtils.isAdminOrManager() || SecurityUtils.isAgent()) {
            result = queryAll(status, type, pr);
        } else {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }

        return PagedResponse.of(result.map(TransactionDto::from).toList(), page, limit, result.getTotalElements());
    }

    public TransactionDto getTransaction(String id) {
        Transaction txn = findActiveTransaction(id);
        String uid = SecurityUtils.currentUid();
        if (SecurityUtils.isCustomer() && !uid.equals(txn.getCustomerId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your transaction");
        }
        return TransactionDto.from(txn);
    }

    public TransactionDto updateTransaction(String id, UpdateTransactionRequest request) {
        Transaction txn = findActiveTransaction(id);

        if (SecurityUtils.isAdmin()) {
            // Admin can update all fields
            if (request.getAmount() != null) txn.setAmount(request.getAmount());
            if (request.getCurrency() != null) txn.setCurrency(request.getCurrency());
            if (request.getDescription() != null) txn.setDescription(request.getDescription());
            if (request.getReferenceCode() != null) txn.setReferenceCode(request.getReferenceCode());
            if (request.getImageUrl() != null) txn.setImageUrl(request.getImageUrl());
            if (request.getCustomerId() != null) txn.setCustomerId(request.getCustomerId());
            if (request.getType() != null) {
                try { txn.setType(TransactionType.valueOf(request.getType())); }
                catch (IllegalArgumentException e) { throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid type"); }
            }
            if (request.getStatus() != null) {
                try { txn.setStatus(TransactionStatus.valueOf(request.getStatus())); }
                catch (IllegalArgumentException e) { throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid status"); }
            }
        } else if (SecurityUtils.isManager()) {
            // Manager can only update status
            if (request.getStatus() != null) {
                try { txn.setStatus(TransactionStatus.valueOf(request.getStatus())); }
                catch (IllegalArgumentException e) { throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid status"); }
            }
        } else {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }

        return TransactionDto.from(transactionRepository.save(txn));
    }

    public TransactionDto advanceStatus(String id, AdvanceTransactionStatusRequest request) {
        if (!SecurityUtils.isAdminOrManager()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        Transaction txn = findActiveTransaction(id);

        TransactionStatus newStatus;
        try {
            newStatus = TransactionStatus.valueOf(request.getStatus());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid status");
        }

        validateTransactionStatusTransition(txn.getStatus(), newStatus);
        txn.setStatus(newStatus);
        return TransactionDto.from(transactionRepository.save(txn));
    }

    public void archiveTransaction(String id) {
        if (!SecurityUtils.isAdminOrManager()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        Transaction txn = findActiveTransaction(id);
        txn.setArchived(true);
        transactionRepository.save(txn);
    }

    private void validateTransactionStatusTransition(TransactionStatus current, TransactionStatus next) {
        boolean allowed = switch (next) {
            case processing -> current == TransactionStatus.pending;
            case completed -> current == TransactionStatus.processing;
            case refunded -> current == TransactionStatus.completed;
            case failed -> current == TransactionStatus.pending || current == TransactionStatus.processing;
            default -> false;
        };
        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Invalid status transition: " + current + " → " + next);
        }
    }

    private Transaction findActiveTransaction(String id) {
        return transactionRepository.findByIdAndIsArchivedFalse(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));
    }

    private TransactionStatus parseStatus(String s) {
        if (s == null || s.isBlank()) return null;
        try { return TransactionStatus.valueOf(s); }
        catch (IllegalArgumentException e) { throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid status filter"); }
    }

    private TransactionType parseType(String s) {
        if (s == null || s.isBlank()) return null;
        try { return TransactionType.valueOf(s); }
        catch (IllegalArgumentException e) { throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid type filter"); }
    }

    private Page<Transaction> queryAll(TransactionStatus status, TransactionType type, PageRequest pr) {
        if (status != null && type != null) return transactionRepository.findByIsArchivedFalseAndStatusAndType(status, type, pr);
        if (status != null) return transactionRepository.findByIsArchivedFalseAndStatus(status, pr);
        if (type != null) return transactionRepository.findByIsArchivedFalseAndType(type, pr);
        return transactionRepository.findByIsArchivedFalse(pr);
    }

    private Page<Transaction> queryByCustomer(String customerId, TransactionStatus status, TransactionType type, PageRequest pr) {
        if (status != null && type != null) return transactionRepository.findByIsArchivedFalseAndCustomerIdAndStatusAndType(customerId, status, type, pr);
        if (status != null) return transactionRepository.findByIsArchivedFalseAndCustomerIdAndStatus(customerId, status, pr);
        if (type != null) return transactionRepository.findByIsArchivedFalseAndCustomerIdAndType(customerId, type, pr);
        return transactionRepository.findByIsArchivedFalseAndCustomerId(customerId, pr);
    }
}
