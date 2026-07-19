package com.fin.support.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CreateTransactionRequest {
    @NotBlank
    @JsonProperty("customer_id")
    private String customerId;

    @NotBlank
    private String amount;

    @NotBlank
    private String currency;

    @NotBlank
    private String type;

    private String description;

    @JsonProperty("reference_code")
    private String referenceCode;

    @JsonProperty("image_url")
    private String imageUrl;

    private String status;
}
