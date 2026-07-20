package com.fin.support.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fin.support.entity.SupportTicket;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TicketDto {
    private String id;
    private String title;
    private String description;
    private String category;
    private String priority;
    private String status;
    @JsonProperty("customer_id")
    private String customerId;
    @JsonProperty("assigned_agent_id")
    private String assignedAgentId;
    @JsonProperty("linked_transaction_id")
    private String linkedTransactionId;
    @JsonProperty("attachment_url")
    private String attachmentUrl;
    @JsonProperty("created_at")
    private Instant createdAt;
    @JsonProperty("updated_at")
    private Instant updatedAt;

    public static TicketDto from(SupportTicket t) {
        return TicketDto.builder()
                .id(t.getId())
                .title(t.getTitle())
                // NEVER emit null for a spec-required string. `description` is non-nullable in the
                // shared contract (spec §3.1), and clients model it that way: a null crashed the
                // Android client (non-null Kotlin field -> NPE) and failed iOS decoding outright
                // ("Couldn't load tickets"). Coerce at the contract boundary so a ticket created
                // without a description can never break a client again.
                .description(t.getDescription() != null ? t.getDescription() : "")
                .category(t.getCategory().name())
                .priority(t.getPriority().name())
                .status(t.getStatus().name())
                .customerId(t.getCustomerId())
                .assignedAgentId(t.getAssignedAgentId())
                .linkedTransactionId(t.getLinkedTransactionId())
                .attachmentUrl(t.getAttachmentUrl())
                .createdAt(t.getCreatedAt())
                .updatedAt(t.getUpdatedAt())
                .build();
    }
}
