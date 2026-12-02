package lk.ac.sab.foodexpress.common.web;

/**
 * Thrown when the caller is authenticated but is not allowed to perform the action,
 * for example a customer trying to read someone else's order. Mapped to HTTP 403.
 */
public class AccessDeniedException extends RuntimeException {

    public AccessDeniedException(String message) {
        super(message);
    }
}
