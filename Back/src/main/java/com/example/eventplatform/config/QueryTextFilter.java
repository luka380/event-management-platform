package com.example.eventplatform.config;

import com.example.eventplatform.errors.ApiException;
import com.example.eventplatform.errors.ErrorCode;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.ext.Provider;

import java.util.Map;

/** Checks the text in addresses. {@link JacksonConfig} does the same for request bodies. */
@Provider
public class QueryTextFilter implements ContainerRequestFilter {
    @Override
    public void filter(ContainerRequestContext request) {
        request.getUriInfo().getQueryParameters().forEach((name, values) -> {
            if (!values.stream().allMatch(Text::isStorable)) {
                throw new ApiException(ErrorCode.VALIDATION_FAILED, Map.of(name, Text.RULE));
            }
        });
    }
}
