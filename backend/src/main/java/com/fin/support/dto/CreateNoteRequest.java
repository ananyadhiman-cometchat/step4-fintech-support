package com.fin.support.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CreateNoteRequest {
    @NotBlank
    private String content;

    @JsonProperty("is_internal")
    private boolean isInternal = false;
}
