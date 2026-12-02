package lk.ac.sab.foodexpress.order.soap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.ws.WebServiceMessage;
import org.springframework.ws.client.WebServiceClientException;
import org.springframework.ws.client.support.interceptor.ClientInterceptor;
import org.springframework.ws.context.MessageContext;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * A Spring Web Services client interceptor that sits on the wire of every SOAP call
 * order-service makes.
 *
 * It does not change the message. It writes a copy of the outgoing envelope and of
 * the incoming envelope into {@link SoapTrace.Holder}, which lets us persist the
 * real XML against the order and show it in the user interface later.
 *
 * The callbacks fire in this order:
 *   handleRequest  - just before the envelope goes out over HTTP
 *   handleResponse - a normal SOAP response came back
 *   handleFault    - a SOAP Fault came back instead
 *   afterCompletion - always, success or failure
 */
@Component
public class SoapTraceInterceptor implements ClientInterceptor {

    private static final Logger log = LoggerFactory.getLogger(SoapTraceInterceptor.class);

    @Override
    public boolean handleRequest(MessageContext messageContext) throws WebServiceClientException {
        String xml = asXml(messageContext.getRequest());
        SoapTrace.Holder.recordRequest(xml);
        log.debug("SOAP request out:\n{}", xml);
        return true; // true = carry on and send the message
    }

    @Override
    public boolean handleResponse(MessageContext messageContext) throws WebServiceClientException {
        String xml = asXml(messageContext.getResponse());
        SoapTrace.Holder.recordResponse(xml, false);
        log.debug("SOAP response in:\n{}", xml);
        return true;
    }

    @Override
    public boolean handleFault(MessageContext messageContext) throws WebServiceClientException {
        String xml = asXml(messageContext.getResponse());
        SoapTrace.Holder.recordResponse(xml, true);
        log.warn("SOAP fault in:\n{}", xml);
        return true;
    }

    @Override
    public void afterCompletion(MessageContext messageContext, Exception ex) throws WebServiceClientException {
        // Nothing to do. The holder is cleared by PaymentSoapClient in a finally block,
        // because the client still needs to read the trace after this point.
    }

    /** Serialises a SOAP message back into the XML text that travels over HTTP. */
    private String asXml(WebServiceMessage message) {
        if (message == null) {
            return null;
        }
        try (ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            message.writeTo(buffer);
            return buffer.toString(StandardCharsets.UTF_8);
        } catch (IOException ex) {
            // Tracing must never be the reason a payment fails.
            log.warn("Could not capture the SOAP message for tracing: {}", ex.getMessage());
            return null;
        }
    }
}
