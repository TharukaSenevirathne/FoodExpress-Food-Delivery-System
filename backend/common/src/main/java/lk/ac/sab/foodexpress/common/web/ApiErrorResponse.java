package lk.ac.sab.foodexpress.common.web;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

/**
 * One error shape for the whole platform, so the React client can handle a failure
 * from any of the seven REST services with the same code path.
 *
 * Serialised as JSON by default; restaurant-service can also render it as XML.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldViolation> violations) {

    public static ApiErrorResponse of(int status, String error, String message, String path) {
        return new ApiErrorResponse(Instant.now(), status, error, message, path, null);
    }

    public static ApiErrorResponse validation(String message, String path, List<FieldViolation> violations) {
        return new ApiErrorResponse(Instant.now(), 400, "Bad Request", message, path, violations);
    }

    /** A single failed validation rule, for example "quantity must be at least 1". */
    public record FieldViolation(String field, String message, Object rejectedValue) {}
}
