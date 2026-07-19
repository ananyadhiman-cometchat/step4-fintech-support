package com.fin.support.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class UpdateTicketRequest {
    private String title;
    private String description;
    private String priority;
    @JsonProperty("assigned_agent_id")
    private String assignedAgentId;
    @JsonProperty("attachment_url")
    private String attachmentUrl;
    @JsonProperty("linked_transaction_id")
    private String linkedTransactionId;
}
