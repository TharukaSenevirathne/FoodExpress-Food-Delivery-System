package lk.ac.sab.foodexpress.payments.contract;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/** Body of the RefundPayment SOAP operation. */
@XmlRootElement(name = "RefundPaymentRequest")
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "RefundPaymentRequest", propOrder = {"transactionId", "reason"})
public class RefundPaymentRequest {

    @XmlElement(required = true)
    private String transactionId;

    @XmlElement(required = true)
    private String reason;

    public RefundPaymentRequest() {
        // required by JAXB
    }

    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
