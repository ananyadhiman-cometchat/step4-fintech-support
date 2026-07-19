package com.fin.support.repository;

import com.fin.support.entity.TicketNote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TicketNoteRepository extends JpaRepository<TicketNote, String> {

    List<TicketNote> findByTicketIdOrderByCreatedAtAsc(String ticketId);

    boolean existsByTicketIdAndContent(String ticketId, String content);
}
