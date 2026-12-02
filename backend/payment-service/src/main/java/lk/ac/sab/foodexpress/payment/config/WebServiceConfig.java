package lk.ac.sab.foodexpress.payment.config;

import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.ws.config.annotation.EnableWs;
import org.springframework.ws.config.annotation.WsConfigurer;
import org.springframework.ws.server.EndpointInterceptor;
import org.springframework.ws.server.endpoint.interceptor.PayloadLoggingInterceptor;
import org.springframework.ws.transport.http.MessageDispatcherServlet;
import org.springframework.ws.wsdl.wsdl11.DefaultWsdl11Definition;
import org.springframework.xml.xsd.SimpleXsdSchema;
import org.springframework.xml.xsd.XsdSchema;

import java.util.List;

/**
 * Publishes the SOAP web service. This is the contract-first half of the project.
 *
 * What the three beans below give us:
 *
 *   messageDispatcherServlet - a second servlet, mapped at /ws/*, that understands
 *       SOAP envelopes. The normal Spring MVC DispatcherServlet is untouched, which
 *       is why this one service can speak SOAP while every other service speaks REST.
 *
 *   paymentsSchema - loads payments.xsd from the payment-contract module.
 *
 *   payments (DefaultWsdl11Definition) - generates the WSDL *from that schema* at
 *       start-up, so the description can never drift from the implementation.
 *       The bean name decides the URL:
 *
 *           http://localhost:8084/ws/payments.wsdl
 *
 *       Request and response elements are paired by the Spring WS naming convention:
 *       an element whose name ends in "Request" is the input of an operation and the
 *       matching "Response" element is its output. So ProcessPaymentRequest and
 *       ProcessPaymentResponse become the WSDL operation named "ProcessPayment".
 */
@EnableWs
@Configuration
public class WebServiceConfig implements WsConfigurer {

    /** The SOAP namespace, which must match targetNamespace in payments.xsd. */
    public static final String NAMESPACE_URI = "http://foodexpress.sab.ac.lk/payments";

    @Bean
    public ServletRegistrationBean<MessageDispatcherServlet> messageDispatcherServlet(ApplicationContext context) {
        MessageDispatcherServlet servlet = new MessageDispatcherServlet();
        servlet.setApplicationContext(context);

        // Rewrites the soap:address in the published WSDL to the host and port the
        // WSDL was actually fetched from. Without it the WSDL would always advertise
        // localhost:8084, even when it is read through the gateway on port 8080.
        servlet.setTransformWsdlLocations(true);

        return new ServletRegistrationBean<>(servlet, "/ws/*");
    }

    @Bean
    public XsdSchema paymentsSchema() {
        return new SimpleXsdSchema(new ClassPathResource("payments.xsd"));
    }

    @Bean(name = "payments")
    public DefaultWsdl11Definition paymentsWsdl11Definition(XsdSchema paymentsSchema) {
        DefaultWsdl11Definition wsdl = new DefaultWsdl11Definition();
        wsdl.setPortTypeName("PaymentPort");
        wsdl.setServiceName("PaymentService");
        wsdl.setLocationUri("/ws");
        wsdl.setTargetNamespace(NAMESPACE_URI);
        wsdl.setSchema(paymentsSchema);
        return wsdl;
    }

    /**
     * Logs the payload of every SOAP request and response at DEBUG level. Turning
     * this logger up is the quickest way to show the raw XML on the server side
     * during the demonstration.
     */
    @Override
    public void addInterceptors(List<EndpointInterceptor> interceptors) {
        interceptors.add(new PayloadLoggingInterceptor());
    }
}
