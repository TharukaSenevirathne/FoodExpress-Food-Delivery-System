package lk.ac.sab.foodexpress.payments.contract;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/**
 * Body of the GetPaymentStatus SOAP operation. Supply either the transaction id
 * returned by ProcessPayment, or the order reference it was made against.
 */
@XmlRootElement(name = "GetPaymentStatusRequest")
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "GetPaymentStatusRequest", propOrder = {"transactionId", "orderReference"})
public class GetPaymentStatusRequest {

    private String transactionId;
    private String orderReference;

    public GetPaymentStatusRequest() {
        // required by JAXB
    }

    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

    public String getOrderReference() { return orderReference; }
    public void setOrderReference(String orderReference) { this.orderReference = orderReference; }
}
