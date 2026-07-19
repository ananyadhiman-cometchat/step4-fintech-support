package com.fin.support.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class UpdateTransactionRequest {
    private String amount;
    private String currency;
    private String type;
    private String status;
    private String description;
    @JsonProperty("reference_code")
    private String referenceCode;
    @JsonProperty("image_url")
    private String imageUrl;
    @JsonProperty("customer_id")
    private String customerId;
}
