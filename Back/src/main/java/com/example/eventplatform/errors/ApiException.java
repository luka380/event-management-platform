package com.example.eventplatform.errors;

import com.example.eventplatform.model.dto.ErrorDTO;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.Map;

/** An error the caller should hear about. */
public class ApiException extends RuntimeException {
    private final ErrorCode code;
    private final Map<String, String> fields;
    private final Long retryAfterSeconds;

    public ApiException(ErrorCode code) {
        this(code, Map.of(), null);
    }

    public ApiException(ErrorCode code, Map<String, String> fields) {
        this(code, fields, null);
    }

    private ApiException(ErrorCode code, Map<String, String> fields, Long retryAfterSeconds) {
        super(code.message());
        this.code = code;
        this.fields = fields;
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public static ApiException tooManyAttempts(long retryAfterSeconds) {
        return new ApiException(ErrorCode.TOO_MANY_ATTEMPTS, Map.of(), retryAfterSeconds);
    }

    public ErrorCode getCode() {
        return code;
    }

    public Response toResponse() {
        return toResponse(code.status());
    }

    Response toResponse(int status) {
        var response = Response.status(status)
                .type(MediaType.APPLICATION_JSON_TYPE)
                .entity(new ErrorDTO(status, code.name(), code.message(), fields));
        if (retryAfterSeconds != null) {
            response.header(HttpHeaders.RETRY_AFTER, retryAfterSeconds);
        }
        return response.build();
    }
}
