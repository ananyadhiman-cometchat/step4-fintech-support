package com.fin.support.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fin.support.entity.TicketNote;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NoteDto {
    private String id;
    @JsonProperty("ticket_id")
    private String ticketId;
    @JsonProperty("author_id")
    private String authorId;
    private String content;
    @JsonProperty("is_internal")
    private boolean isInternal;
    @JsonProperty("created_at")
    private Instant createdAt;

    public static NoteDto from(TicketNote note) {
        return NoteDto.builder()
                .id(note.getId())
                .ticketId(note.getTicketId())
                .authorId(note.getAuthorId())
                .content(note.getContent())
                .isInternal(note.isInternal())
                .createdAt(note.getCreatedAt())
                .build();
    }
}
