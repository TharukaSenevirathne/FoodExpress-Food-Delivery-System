package lk.ac.sab.foodexpress.common.web;

/**
 * Thrown when a downstream web service (REST or SOAP) could not be reached or
 * returned an unusable response. Mapped to HTTP 503 so the client can tell a
 * genuine business failure apart from an integration failure.
 */
public class ServiceUnavailableException extends RuntimeException {

    public ServiceUnavailableException(String message) {
        super(message);
    }

    public ServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
