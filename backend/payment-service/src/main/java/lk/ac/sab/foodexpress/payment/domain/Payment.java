package lk.ac.sab.foodexpress.payment.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lk.ac.sab.foodexpress.payments.contract.PaymentMethod;
import lk.ac.sab.foodexpress.payments.contract.PaymentStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * A payment attempt, stored so that GetPaymentStatus and RefundPayment can be
 * answered later. The card number is stored only in masked form.
 */
@Entity
@Table(name = "payment", indexes = {
        @Index(name = "idx_payment_txn", columnList = "transactionId", unique = true),
        @Index(name = "idx_payment_order", columnList = "orderReference")
})
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The public handle of this payment, returned to the caller. */
    @Column(nullable = false, unique = true, length = 40)
    private String transactionId;

    @Column(nullable = false, length = 40)
    private String orderReference;

    @Column(nullable = false)
    private Long customerId;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentMethod method;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status;

    @Column(length = 20)
    private String authorizationCode;

    @Column(length = 30)
    private String maskedCardNumber;

    @Column(nullable = false, length = 255)
    private String message;

    @Column(nullable = false)
    private OffsetDateTime processedAt;

    private OffsetDateTime refundedAt;

    @Column(length = 255)
    private String refundReason;

    protected Payment() {
        // required by JPA
    }

    public Payment(String transactionId, String orderReference, Long customerId, BigDecimal amount,
                   String currency, PaymentMethod method, PaymentStatus status,
                   String authorizationCode, String maskedCardNumber, String message) {
        this.transactionId = transactionId;
        this.orderReference = orderReference;
        this.customerId = customerId;
        this.amount = amount;
        this.currency = currency;
        this.method = method;
        this.status = status;
        this.authorizationCode = authorizationCode;
        this.maskedCardNumber = maskedCardNumber;
        this.message = message;
        this.processedAt = OffsetDateTime.now();
    }

    public void markRefunded(String reason) {
        this.status = PaymentStatus.REFUNDED;
        this.refundReason = reason;
        this.refundedAt = OffsetDateTime.now();
        this.message = "Payment refunded: " + reason;
    }

    public Long getId() { return id; }
    public String getTransactionId() { return transactionId; }
    public String getOrderReference() { return orderReference; }
    public Long getCustomerId() { return customerId; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public PaymentMethod getMethod() { return method; }
    public PaymentStatus getStatus() { return status; }
    public String getAuthorizationCode() { return authorizationCode; }
    public String getMaskedCardNumber() { return maskedCardNumber; }
    public String getMessage() { return message; }
    public OffsetDateTime getProcessedAt() { return processedAt; }
    public OffsetDateTime getRefundedAt() { return refundedAt; }
    public String getRefundReason() { return refundReason; }
}
