package com.synapsegraph.common.dto;

import java.util.List;

public record ErrorResponse(
    String type,
    String title,
    int status,
    String detail,
    String instance,
    String timestamp,
    String correlationId,
    List<FieldError> errors
) {
    public record FieldError(String field, String message) {}
}
