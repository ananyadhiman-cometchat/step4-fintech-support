package com.fin.support.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fin.support.entity.Transaction;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionDto {
    private String id;
    @JsonProperty("customer_id")
    private String customerId;
    private String amount;
    private String currency;
    private String type;
    private String status;
    private String description;
    @JsonProperty("reference_code")
    private String referenceCode;
    @JsonProperty("image_url")
    private String imageUrl;
    @JsonProperty("created_at")
    private Instant createdAt;
    @JsonProperty("updated_at")
    private Instant updatedAt;

    public static TransactionDto from(Transaction t) {
        return TransactionDto.builder()
                .id(t.getId())
                .customerId(t.getCustomerId())
                .amount(t.getAmount())
                .currency(t.getCurrency())
                .type(t.getType().name())
                .status(t.getStatus().name())
                .description(t.getDescription())
                .referenceCode(t.getReferenceCode())
                .imageUrl(t.getImageUrl())
                .createdAt(t.getCreatedAt())
                .updatedAt(t.getUpdatedAt())
                .build();
    }
}
