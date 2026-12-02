package lk.ac.sab.foodexpress.order.soap;

import lk.ac.sab.foodexpress.common.web.ServiceUnavailableException;
import lk.ac.sab.foodexpress.payments.contract.GetPaymentStatusRequest;
import lk.ac.sab.foodexpress.payments.contract.GetPaymentStatusResponse;
import lk.ac.sab.foodexpress.payments.contract.ProcessPaymentRequest;
import lk.ac.sab.foodexpress.payments.contract.ProcessPaymentResponse;
import lk.ac.sab.foodexpress.payments.contract.RefundPaymentRequest;
import lk.ac.sab.foodexpress.payments.contract.RefundPaymentResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.stereotype.Component;
import org.springframework.ws.client.WebServiceIOException;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.soap.client.SoapFaultClientException;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The SOAP consumer: everything order-service knows about talking to the payment
 * web service lives here.
 *
 * Two details worth pointing out during the code walkthrough:
 *
 *   1. Service discovery applies to SOAP too. The endpoint URL is not configured;
 *      it is looked up in Eureka under the name PAYMENT-SERVICE and "/ws" is
 *      appended. Nothing in this file knows that the service listens on port 8084.
 *
 *   2. Every call returns the unmarshalled response AND the raw XML of both
 *      envelopes, collected by {@link SoapTraceInterceptor}, so the order can keep a
 *      copy of the real conversation.
 */
@Component
public class PaymentSoapClient {

    private static final Logger log = LoggerFactory.getLogger(PaymentSoapClient.class);
    private static final String PAYMENT_SERVICE_ID = "PAYMENT-SERVICE";

    private final WebServiceTemplate webServiceTemplate;
    private final DiscoveryClient discoveryClient;
    private final String fallbackEndpoint;

    public PaymentSoapClient(WebServiceTemplate paymentWebServiceTemplate,
                             DiscoveryClient discoveryClient,
                             @Value("${foodexpress.payment.fallback-endpoint:http://localhost:8084/ws}")
                             String fallbackEndpoint) {
        this.webServiceTemplate = paymentWebServiceTemplate;
        this.discoveryClient = discoveryClient;
        this.fallbackEndpoint = fallbackEndpoint;
    }

    /** The result of one SOAP call: the typed response plus the XML that produced it. */
    public record Call<T>(T response, SoapTrace trace) {}

    public Call<ProcessPaymentResponse> processPayment(ProcessPaymentRequest request) {
        return invoke("ProcessPayment", request, ProcessPaymentResponse.class);
    }

    public Call<GetPaymentStatusResponse> getPaymentStatus(GetPaymentStatusRequest request) {
        return invoke("GetPaymentStatus", request, GetPaymentStatusResponse.class);
    }

    public Call<RefundPaymentResponse> refundPayment(RefundPaymentRequest request) {
        return invoke("RefundPayment", request, RefundPaymentResponse.class);
    }

    /**
     * Sends one SOAP request and returns the response together with its trace.
     *
     * marshalSendAndReceive does the whole exchange: marshal the object into the
     * SOAP body, POST the envelope to the endpoint, read the reply and unmarshal it.
     */
    private <T> Call<T> invoke(String operation, Object request, Class<T> responseType) {
        String endpoint = resolveEndpoint();
        SoapTrace.Holder.begin();

        try {
            log.info("Calling SOAP operation {} at {}", operation, endpoint);
            Object response = webServiceTemplate.marshalSendAndReceive(endpoint, request);
            return new Call<>(responseType.cast(response), SoapTrace.Holder.current());

        } catch (SoapFaultClientException ex) {
            // The service answered, but with a SOAP Fault: the message broke the contract.
            String faultString = ex.getFaultStringOrReason();
            log.warn("SOAP operation {} returned a fault: {}", operation, faultString);
            throw new PaymentSoapFaultException(faultString, SoapTrace.Holder.current());

        } catch (WebServiceIOException ex) {
            // The service could not be reached at all: a transport failure, not a fault.
            log.error("SOAP operation {} could not reach {}: {}", operation, endpoint, ex.getMessage());
            throw new ServiceUnavailableException(
                    "The payment service could not be reached. Please make sure payment-service is running.", ex);

        } finally {
            SoapTrace.Holder.clear();
        }
    }

    /**
     * Asks Eureka where PAYMENT-SERVICE currently is.
     *
     * The fallback is only there so a developer can run order-service on its own,
     * without the registry, while working on something unrelated.
     */
    private String resolveEndpoint() {
        List<ServiceInstance> instances = discoveryClient.getInstances(PAYMENT_SERVICE_ID);

        if (instances.isEmpty()) {
            log.warn("{} is not registered in Eureka, falling back to {}", PAYMENT_SERVICE_ID, fallbackEndpoint);
            return fallbackEndpoint;
        }

        // More than one instance can be registered; pick one at random to spread load.
        ServiceInstance instance = instances.get(ThreadLocalRandom.current().nextInt(instances.size()));
        return instance.getUri() + "/ws";
    }
}
