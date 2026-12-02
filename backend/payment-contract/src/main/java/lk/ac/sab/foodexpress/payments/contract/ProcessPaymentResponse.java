package lk.ac.sab.foodexpress.payments.contract;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Body of the ProcessPayment SOAP response.
 *
 * The card number is never echoed back in full: only the masked form, for example
 * "**** **** **** 1486", ever leaves the payment service.
 */
@XmlRootElement(name = "ProcessPaymentResponse")
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "ProcessPaymentResponse", propOrder = {
        "transactionId", "orderReference", "status", "amount", "currency", "method",
        "authorizationCode", "maskedCardNumber", "message", "processedAt"})
public class ProcessPaymentResponse {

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

    private String authorizationCode;

    private String maskedCardNumber;

    @XmlElement(required = true)
    private String message;

    @XmlElement(required = true)
    @XmlJavaTypeAdapter(OffsetDateTimeAdapter.class)
    private OffsetDateTime processedAt;

    public ProcessPaymentResponse() {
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

    public String getAuthorizationCode() { return authorizationCode; }
    public void setAuthorizationCode(String authorizationCode) { this.authorizationCode = authorizationCode; }

    public String getMaskedCardNumber() { return maskedCardNumber; }
    public void setMaskedCardNumber(String maskedCardNumber) { this.maskedCardNumber = maskedCardNumber; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public OffsetDateTime getProcessedAt() { return processedAt; }
    public void setProcessedAt(OffsetDateTime processedAt) { this.processedAt = processedAt; }
}
