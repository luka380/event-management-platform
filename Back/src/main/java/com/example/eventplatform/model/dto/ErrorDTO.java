package com.example.eventplatform.model.dto;

import java.util.Map;

/** Every error answer has this shape. The frontend picks its text by code, and marks the listed fields. */
public record ErrorDTO(int status, String code, String message, Map<String, String> fields) {
}
