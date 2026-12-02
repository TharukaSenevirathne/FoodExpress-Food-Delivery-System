package lk.ac.sab.foodexpress.payment.service;

import org.springframework.ws.soap.server.endpoint.annotation.FaultCode;
import org.springframework.ws.soap.server.endpoint.annotation.SoapFault;

/** No payment exists for the given transaction id or order reference. */
@SoapFault(faultCode = FaultCode.CLIENT)
public class PaymentNotFoundException extends RuntimeException {

    public PaymentNotFoundException(String message) {
        super(message);
    }
}
