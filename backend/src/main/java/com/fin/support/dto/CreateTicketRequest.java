package com.fin.support.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateTicketRequest {
    @NotBlank
    @Size(max = 120)
    private String title;

    private String description;

    @NotBlank
    private String category;

    @NotBlank
    private String priority;

    @JsonProperty("linked_transaction_id")
    private String linkedTransactionId;

    @JsonProperty("attachment_url")
    private String attachmentUrl;
}
