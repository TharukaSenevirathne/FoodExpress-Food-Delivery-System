package lk.ac.sab.foodexpress.order.web;

import lk.ac.sab.foodexpress.common.security.CallerContext;
import lk.ac.sab.foodexpress.common.web.ResourceNotFoundException;
import lk.ac.sab.foodexpress.order.domain.CustomerOrder;
import lk.ac.sab.foodexpress.order.dto.SoapTraceResponse;
import lk.ac.sab.foodexpress.order.service.OrderService;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Serves the Service Inspector page of the React client.
 *
 * This controller exists for the sake of the demonstration. It exposes, over plain
 * REST, the XML that order-service actually exchanged with the SOAP payment service
 * for a given order, so the request/response stage can be shown in the browser
 * instead of in a log file.
 */
@RestController
@RequestMapping("/api/payments")
public class PaymentTraceController {

    private final OrderService orderService;
    private final DiscoveryClient discoveryClient;

    public PaymentTraceController(OrderService orderService, DiscoveryClient discoveryClient) {
        this.orderService = orderService;
        this.discoveryClient = discoveryClient;
    }

    /**
     * The raw SOAP envelopes for one order.
     *
     * Produces text as JSON strings so the client can show them in a pre block with
     * no further processing.
     */
    @GetMapping(value = "/orders/{orderId}/soap-trace", produces = MediaType.APPLICATION_JSON_VALUE)
    public SoapTraceResponse soapTrace(@PathVariable Long orderId, CallerContext caller) {
        CustomerOrder order = orderService.requireForTrace(orderId, caller);

        if (order.getSoapRequestXml() == null) {
            throw new ResourceNotFoundException(
                    "No SOAP trace was recorded for order " + order.getOrderReference());
        }
        return SoapTraceResponse.from(order);
    }

    /**
     * Where the payment service currently lives, according to Eureka, and where its
     * WSDL can be read. Used by the Service Inspector page so the WSDL link always
     * points at the running instance.
     */
    @GetMapping(value = "/service-endpoint", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> paymentServiceEndpoint() {
        List<ServiceInstance> instances = discoveryClient.getInstances("PAYMENT-SERVICE");

        if (instances.isEmpty()) {
            return Map.of(
                    "registered", false,
                    "message", "PAYMENT-SERVICE is not registered in Eureka at the moment");
        }

        ServiceInstance instance = instances.get(0);
        String base = instance.getUri().toString();
        return Map.of(
                "registered", true,
                "instanceCount", instances.size(),
                "serviceId", instance.getServiceId(),
                "endpoint", base + "/ws",
                "wsdl", base + "/ws/payments.wsdl",
                "namespace", "http://foodexpress.sab.ac.lk/payments",
                "operations", List.of("ProcessPayment", "GetPaymentStatus", "RefundPayment"));
    }
}
