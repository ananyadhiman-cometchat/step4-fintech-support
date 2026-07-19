package com.fin.support.controller;

import com.fin.support.dto.*;
import com.fin.support.service.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionDto createTransaction(@Valid @RequestBody CreateTransactionRequest request) {
        return transactionService.createTransaction(request);
    }

    @GetMapping
    public PagedResponse<TransactionDto> listTransactions(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String type,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit) {
        return transactionService.listTransactions(status, type, page, limit);
    }

    @GetMapping("/{id}")
    public TransactionDto getTransaction(@PathVariable String id) {
        return transactionService.getTransaction(id);
    }

    @PatchMapping("/{id}")
    public TransactionDto updateTransaction(@PathVariable String id,
                                            @RequestBody UpdateTransactionRequest request) {
        return transactionService.updateTransaction(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archiveTransaction(@PathVariable String id) {
        transactionService.archiveTransaction(id);
    }

    @PatchMapping("/{id}/status")
    public TransactionDto advanceStatus(@PathVariable String id,
                                        @Valid @RequestBody AdvanceTransactionStatusRequest request) {
        return transactionService.advanceStatus(id, request);
    }
}
