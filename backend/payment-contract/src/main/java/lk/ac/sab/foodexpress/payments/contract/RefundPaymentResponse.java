package lk.ac.sab.foodexpress.payments.contract;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/** Body of the RefundPayment SOAP response. */
@XmlRootElement(name = "RefundPaymentResponse")
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "RefundPaymentResponse", propOrder = {
        "transactionId", "orderReference", "status", "refundedAmount", "currency", "message", "refundedAt"})
public class RefundPaymentResponse {

    @XmlElement(required = true)
    private String transactionId;

    @XmlElement(required = true)
    private String orderReference;

    @XmlElement(required = true)
    private PaymentStatus status;

    @XmlElement(required = true)
    private BigDecimal refundedAmount;

    @XmlElement(required = true)
    private String currency;

    @XmlElement(required = true)
    private String message;

    @XmlElement(required = true)
    @XmlJavaTypeAdapter(OffsetDateTimeAdapter.class)
    private OffsetDateTime refundedAt;

    public RefundPaymentResponse() {
        // required by JAXB
    }

    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

    public String getOrderReference() { return orderReference; }
    public void setOrderReference(String orderReference) { this.orderReference = orderReference; }

    public PaymentStatus getStatus() { return status; }
    public void setStatus(PaymentStatus status) { this.status = status; }

    public BigDecimal getRefundedAmount() { return refundedAmount; }
    public void setRefundedAmount(BigDecimal refundedAmount) { this.refundedAmount = refundedAmount; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public OffsetDateTime getRefundedAt() { return refundedAt; }
    public void setRefundedAt(OffsetDateTime refundedAt) { this.refundedAt = refundedAt; }
}
