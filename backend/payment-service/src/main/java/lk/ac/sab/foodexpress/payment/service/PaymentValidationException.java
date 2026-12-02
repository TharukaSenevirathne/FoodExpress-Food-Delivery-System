package lk.ac.sab.foodexpress.payment.service;

import org.springframework.ws.soap.server.endpoint.annotation.FaultCode;
import org.springframework.ws.soap.server.endpoint.annotation.SoapFault;

/**
 * Thrown when a SOAP request breaks the contract itself, for example a CARD payment
 * that carries no card number, or an amount of zero.
 *
 * The @SoapFault annotation makes Spring WS answer with a real SOAP Fault envelope
 * instead of a normal response:
 *
 *   &lt;SOAP-ENV:Fault&gt;
 *       &lt;faultcode&gt;SOAP-ENV:Client&lt;/faultcode&gt;
 *       &lt;faultstring&gt;Card number is required for a CARD payment&lt;/faultstring&gt;
 *   &lt;/SOAP-ENV:Fault&gt;
 *
 * FaultCode.CLIENT means "the caller sent something wrong, do not retry unchanged",
 * which is the SOAP equivalent of an HTTP 400.
 *
 * A declined card is NOT a fault: it is a perfectly valid business answer and comes
 * back as a normal ProcessPaymentResponse with status DECLINED.
 */
@SoapFault(faultCode = FaultCode.CLIENT)
public class PaymentValidationException extends RuntimeException {

    public PaymentValidationException(String message) {
        super(message);
    }
}
