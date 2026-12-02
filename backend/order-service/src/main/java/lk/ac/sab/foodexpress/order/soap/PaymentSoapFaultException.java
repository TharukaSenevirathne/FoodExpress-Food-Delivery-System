package lk.ac.sab.foodexpress.order.soap;

/**
 * Raised when the payment web service answers with a SOAP Fault.
 *
 * It carries the trace as well as the fault string, so order-service can still
 * store the XML of the failed conversation against the order. A failed payment is
 * one of the most useful things to be able to inspect afterwards.
 */
public class PaymentSoapFaultException extends RuntimeException {

    private final transient SoapTrace trace;

    public PaymentSoapFaultException(String faultString, SoapTrace trace) {
        super(faultString == null ? "The payment service rejected the request" : faultString);
        this.trace = trace;
    }

    public SoapTrace getTrace() {
        return trace == null ? SoapTrace.empty() : trace;
    }
}
