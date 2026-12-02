package lk.ac.sab.foodexpress.common.web;

/**
 * Thrown when the request is well-formed but breaks a rule of the domain, for
 * example cancelling an order that has already been delivered. Mapped to HTTP 409.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
