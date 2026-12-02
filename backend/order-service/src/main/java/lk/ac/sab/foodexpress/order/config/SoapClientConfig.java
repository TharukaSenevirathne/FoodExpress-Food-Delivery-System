package lk.ac.sab.foodexpress.order.config;

import lk.ac.sab.foodexpress.order.soap.SoapTraceInterceptor;
import lk.ac.sab.foodexpress.payments.contract.GetPaymentStatusRequest;
import lk.ac.sab.foodexpress.payments.contract.GetPaymentStatusResponse;
import lk.ac.sab.foodexpress.payments.contract.ProcessPaymentRequest;
import lk.ac.sab.foodexpress.payments.contract.ProcessPaymentResponse;
import lk.ac.sab.foodexpress.payments.contract.RefundPaymentRequest;
import lk.ac.sab.foodexpress.payments.contract.RefundPaymentResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.oxm.jaxb.Jaxb2Marshaller;
import org.springframework.ws.client.support.interceptor.ClientInterceptor;
import org.springframework.ws.client.core.WebServiceTemplate;

/**
 * The SOAP client side.
 *
 * Jaxb2Marshaller is the object/XML mapper: it turns a ProcessPaymentRequest object
 * into the XML that goes inside the SOAP body, and turns the XML that comes back
 * into a ProcessPaymentResponse object. The classes it is told to bind are the ones
 * from the payment-contract module, which were written to match payments.xsd.
 *
 * WebServiceTemplate is the SOAP equivalent of RestTemplate: it builds the SOAP
 * envelope, POSTs it over HTTP, reads the reply and raises a
 * SoapFaultClientException if the reply is a SOAP Fault.
 */
@Configuration
public class SoapClientConfig {

    @Bean
    public Jaxb2Marshaller paymentMarshaller() {
        Jaxb2Marshaller marshaller = new Jaxb2Marshaller();

        // Listing the classes explicitly, rather than scanning a package, keeps the
        // binding visible: these six types are the whole payment contract.
        marshaller.setClassesToBeBound(
                ProcessPaymentRequest.class,
                ProcessPaymentResponse.class,
                GetPaymentStatusRequest.class,
                GetPaymentStatusResponse.class,
                RefundPaymentRequest.class,
                RefundPaymentResponse.class);

        return marshaller;
    }

    @Bean
    public WebServiceTemplate paymentWebServiceTemplate(Jaxb2Marshaller paymentMarshaller,
                                                        SoapTraceInterceptor traceInterceptor) {
        WebServiceTemplate template = new WebServiceTemplate(paymentMarshaller);
        template.setUnmarshaller(paymentMarshaller);
        template.setInterceptors(new ClientInterceptor[]{traceInterceptor});
        return template;
    }
}
