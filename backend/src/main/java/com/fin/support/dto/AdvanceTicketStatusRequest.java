package com.fin.support.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AdvanceTicketStatusRequest {
    @NotBlank
    private String status;
    private String note;
}
