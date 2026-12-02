package lk.ac.sab.foodexpress.payments.contract;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/** Body of the GetPaymentStatus SOAP response. */
@XmlRootElement(name = "GetPaymentStatusResponse")
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "GetPaymentStatusResponse", propOrder = {
        "transactionId", "orderReference", "status", "amount", "currency", "method", "message", "processedAt"})
public class GetPaymentStatusResponse {

    @XmlElement(required = true)
    private String transactionId;

    @XmlElement(required = true)
    private String orderReference;

    @XmlElement(required = true)
    private PaymentStatus status;

    @XmlElement(required = true)
    private BigDecimal amount;

    @XmlElement(required = true)
    private String currency;

    @XmlElement(required = true)
    private PaymentMethod method;

    @XmlElement(required = true)
    private String message;

    @XmlElement(required = true)
    @XmlJavaTypeAdapter(OffsetDateTimeAdapter.class)
    private OffsetDateTime processedAt;

    public GetPaymentStatusResponse() {
        // required by JAXB
    }

    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

    public String getOrderReference() { return orderReference; }
    public void setOrderReference(String orderReference) { this.orderReference = orderReference; }

    public PaymentStatus getStatus() { return status; }
    public void setStatus(PaymentStatus status) { this.status = status; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public PaymentMethod getMethod() { return method; }
    public void setMethod(PaymentMethod method) { this.method = method; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public OffsetDateTime getProcessedAt() { return processedAt; }
    public void setProcessedAt(OffsetDateTime processedAt) { this.processedAt = processedAt; }
}
