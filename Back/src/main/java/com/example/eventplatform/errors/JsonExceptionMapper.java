package com.example.eventplatform.errors;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import java.util.Map;
import java.util.Objects;

/** Replaces the mapper of the server, which answers with plain text. Names the field when its text was refused. */
@Provider
public class JsonExceptionMapper implements ExceptionMapper<JsonProcessingException> {
    @Override
    public Response toResponse(JsonProcessingException exception) {
        if (exception instanceof InvalidFormatException invalid && invalid.getTargetType() == String.class) {
            String field = invalid.getPath().stream().map(JsonMappingException.Reference::getFieldName)
                    .filter(Objects::nonNull).reduce("", (outer, inner) -> inner);
            return new ApiException(ErrorCode.VALIDATION_FAILED, Map.of(field, invalid.getOriginalMessage())).toResponse();
        }
        return new ApiException(ErrorCode.MALFORMED_REQUEST).toResponse();
    }
}
