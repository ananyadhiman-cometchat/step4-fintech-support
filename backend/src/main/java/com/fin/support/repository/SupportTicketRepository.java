package com.fin.support.repository;

import com.fin.support.entity.SupportTicket;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SupportTicketRepository extends JpaRepository<SupportTicket, String> {

    // All non-archived tickets
    Page<SupportTicket> findByIsArchivedFalse(Pageable pageable);

    // Filtered by status
    Page<SupportTicket> findByIsArchivedFalseAndStatus(SupportTicket.TicketStatus status, Pageable pageable);

    // Filtered by priority
    Page<SupportTicket> findByIsArchivedFalseAndPriority(SupportTicket.TicketPriority priority, Pageable pageable);

    // Filtered by status and priority
    Page<SupportTicket> findByIsArchivedFalseAndStatusAndPriority(
            SupportTicket.TicketStatus status,
            SupportTicket.TicketPriority priority,
            Pageable pageable);

    // Customer-owned
    Page<SupportTicket> findByIsArchivedFalseAndCustomerId(String customerId, Pageable pageable);

    Page<SupportTicket> findByIsArchivedFalseAndCustomerIdAndStatus(
            String customerId, SupportTicket.TicketStatus status, Pageable pageable);

    Page<SupportTicket> findByIsArchivedFalseAndCustomerIdAndPriority(
            String customerId, SupportTicket.TicketPriority priority, Pageable pageable);

    Page<SupportTicket> findByIsArchivedFalseAndCustomerIdAndStatusAndPriority(
            String customerId, SupportTicket.TicketStatus status, SupportTicket.TicketPriority priority, Pageable pageable);

    // Agent-assigned
    Page<SupportTicket> findByIsArchivedFalseAndAssignedAgentId(String agentId, Pageable pageable);

    Page<SupportTicket> findByIsArchivedFalseAndAssignedAgentIdAndStatus(
            String agentId, SupportTicket.TicketStatus status, Pageable pageable);

    Page<SupportTicket> findByIsArchivedFalseAndAssignedAgentIdAndPriority(
            String agentId, SupportTicket.TicketPriority priority, Pageable pageable);

    Page<SupportTicket> findByIsArchivedFalseAndAssignedAgentIdAndStatusAndPriority(
            String agentId, SupportTicket.TicketStatus status, SupportTicket.TicketPriority priority, Pageable pageable);

    @Query("SELECT t FROM SupportTicket t WHERE t.id = :id AND t.isArchived = false")
    java.util.Optional<SupportTicket> findByIdAndIsArchivedFalse(@Param("id") String id);
}
