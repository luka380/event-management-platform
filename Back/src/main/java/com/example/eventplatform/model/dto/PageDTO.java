package com.example.eventplatform.model.dto;

import java.util.List;

public record PageDTO<T>(List<T> items, long total, int page, int size) {
}
