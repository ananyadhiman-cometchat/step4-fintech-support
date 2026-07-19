package com.fin.support.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AdvanceTransactionStatusRequest {
    @NotBlank
    private String status;
}
