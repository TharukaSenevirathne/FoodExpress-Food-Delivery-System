package lk.ac.sab.foodexpress.payment.endpoint;

import lk.ac.sab.foodexpress.payment.config.WebServiceConfig;
import lk.ac.sab.foodexpress.payment.service.PaymentProcessingService;
import lk.ac.sab.foodexpress.payments.contract.GetPaymentStatusRequest;
import lk.ac.sab.foodexpress.payments.contract.GetPaymentStatusResponse;
import lk.ac.sab.foodexpress.payments.contract.ProcessPaymentRequest;
import lk.ac.sab.foodexpress.payments.contract.ProcessPaymentResponse;
import lk.ac.sab.foodexpress.payments.contract.RefundPaymentRequest;
import lk.ac.sab.foodexpress.payments.contract.RefundPaymentResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;

/**
 * The SOAP endpoint. This class is the server side counterpart of the WSDL.
 *
 * How a SOAP call reaches a method here:
 *
 *   1. order-service POSTs a SOAP envelope to http://localhost:8084/ws
 *   2. MessageDispatcherServlet (registered in {@link WebServiceConfig}) receives it
 *   3. Spring WS reads the name of the FIRST CHILD ELEMENT of the SOAP body, for
 *      example {http://foodexpress.sab.ac.lk/payments}ProcessPaymentRequest
 *   4. that qualified name is matched against the @PayloadRoot annotations below
 *   5. JAXB unmarshals the XML into the @RequestPayload parameter
 *   6. the returned object is marshalled back into the SOAP body by @ResponsePayload
 *
 * Note what is NOT here: no URL per operation and no HTTP verbs. Every SOAP call is
 * an HTTP POST to the same single endpoint, and the operation is chosen by the
 * contents of the message. That is the fundamental difference from the REST services
 * in this project, where the URL and the HTTP method identify the operation.
 */
@Endpoint
public class PaymentEndpoint {

    private static final Logger log = LoggerFactory.getLogger(PaymentEndpoint.class);

    private final PaymentProcessingService paymentService;

    public PaymentEndpoint(PaymentProcessingService paymentService) {
        this.paymentService = paymentService;
    }

    /** WSDL operation: ProcessPayment. */
    @PayloadRoot(namespace = WebServiceConfig.NAMESPACE_URI, localPart = "ProcessPaymentRequest")
    @ResponsePayload
    public ProcessPaymentResponse processPayment(@RequestPayload ProcessPaymentRequest request) {
        log.info("SOAP ProcessPayment received for order {} amount {} {} via {}",
                request.getOrderReference(), request.getAmount(), request.getCurrency(), request.getMethod());
        return paymentService.process(request);
    }

    /** WSDL operation: GetPaymentStatus. */
    @PayloadRoot(namespace = WebServiceConfig.NAMESPACE_URI, localPart = "GetPaymentStatusRequest")
    @ResponsePayload
    public GetPaymentStatusResponse getPaymentStatus(@RequestPayload GetPaymentStatusRequest request) {
        log.info("SOAP GetPaymentStatus received for transactionId={} orderReference={}",
                request.getTransactionId(), request.getOrderReference());
        return paymentService.status(request);
    }

    /** WSDL operation: RefundPayment. */
    @PayloadRoot(namespace = WebServiceConfig.NAMESPACE_URI, localPart = "RefundPaymentRequest")
    @ResponsePayload
    public RefundPaymentResponse refundPayment(@RequestPayload RefundPaymentRequest request) {
        log.info("SOAP RefundPayment received for transaction {} reason: {}",
                request.getTransactionId(), request.getReason());
        return paymentService.refund(request);
    }
}
