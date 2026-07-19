package com.fin.support.repository;

import com.fin.support.entity.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, String> {

    // All non-archived
    Page<Transaction> findByIsArchivedFalse(Pageable pageable);

    Page<Transaction> findByIsArchivedFalseAndStatus(Transaction.TransactionStatus status, Pageable pageable);

    Page<Transaction> findByIsArchivedFalseAndType(Transaction.TransactionType type, Pageable pageable);

    Page<Transaction> findByIsArchivedFalseAndStatusAndType(
            Transaction.TransactionStatus status, Transaction.TransactionType type, Pageable pageable);

    // Customer-owned
    Page<Transaction> findByIsArchivedFalseAndCustomerId(String customerId, Pageable pageable);

    Page<Transaction> findByIsArchivedFalseAndCustomerIdAndStatus(
            String customerId, Transaction.TransactionStatus status, Pageable pageable);

    Page<Transaction> findByIsArchivedFalseAndCustomerIdAndType(
            String customerId, Transaction.TransactionType type, Pageable pageable);

    Page<Transaction> findByIsArchivedFalseAndCustomerIdAndStatusAndType(
            String customerId, Transaction.TransactionStatus status, Transaction.TransactionType type, Pageable pageable);

    @Query("SELECT t FROM Transaction t WHERE t.id = :id AND t.isArchived = false")
    Optional<Transaction> findByIdAndIsArchivedFalse(@Param("id") String id);
}
