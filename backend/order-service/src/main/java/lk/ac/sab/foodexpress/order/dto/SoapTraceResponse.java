package lk.ac.sab.foodexpress.order.dto;

import lk.ac.sab.foodexpress.order.domain.CustomerOrder;

/**
 * The raw XML of the SOAP conversation that paid for one order, served to the
 * Service Inspector page of the React client.
 *
 * This is what makes the request/response stage of the demonstration concrete: the
 * marker says these are the exact bytes that travelled between order-service and
 * payment-service, not a reconstruction.
 */
public record SoapTraceResponse(
        String orderReference,
        String endpointHint,
        String soapAction,
        String requestXml,
        String responseXml,
        String paymentStatus,
        String paymentTransactionId) {

    public static SoapTraceResponse from(CustomerOrder order) {
        return new SoapTraceResponse(
                order.getOrderReference(),
                "lb://PAYMENT-SERVICE/ws (resolved through Eureka)",
                "ProcessPayment",
                order.getSoapRequestXml(),
                order.getSoapResponseXml(),
                order.getPaymentStatus(),
                order.getPaymentTransactionId());
    }
}
