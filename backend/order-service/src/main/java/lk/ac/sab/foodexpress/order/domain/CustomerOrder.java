package lk.ac.sab.foodexpress.order.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Lob;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * An order placed by a customer.
 *
 * Named CustomerOrder rather than Order because ORDER is a reserved word in SQL and
 * would need quoting in every generated statement.
 *
 * The two soap* columns are unusual for a production system but deliberate here:
 * they keep the exact XML that was exchanged with the payment web service for this
 * order, so the live demonstration can show a real request and response rather than
 * a screenshot.
 */
@Entity
@Table(name = "customer_order", indexes = {
        @Index(name = "idx_order_reference", columnList = "orderReference", unique = true),
        @Index(name = "idx_order_customer", columnList = "customerId")
})
public class CustomerOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Human readable handle, for example FX-20261201-0007. Also sent to the SOAP service. */
    @Column(nullable = false, unique = true, length = 40)
    private String orderReference;

    @Column(nullable = false)
    private Long customerId;

    @Column(nullable = false, length = 120)
    private String customerName;

    @Column(length = 160)
    private String customerEmail;

    @Column(length = 20)
    private String customerPhone;

    @Column(nullable = false)
    private Long restaurantId;

    @Column(nullable = false, length = 120)
    private String restaurantName;

    @Column(nullable = false, length = 255)
    private String deliveryAddress;

    @Column(length = 255)
    private String deliveryNote;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private OrderStatus status = OrderStatus.PENDING_PAYMENT;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal itemsTotal = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal deliveryFee = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal serviceCharge = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    // ---- filled in from the SOAP payment response ---------------------------

    @Column(length = 25)
    private String paymentMethod;

    @Column(length = 25)
    private String paymentStatus;

    @Column(length = 40)
    private String paymentTransactionId;

    @Column(length = 255)
    private String paymentMessage;

    @Lob
    @Column(name = "soap_request_xml")
    private String soapRequestXml;

    @Lob
    @Column(name = "soap_response_xml")
    private String soapResponseXml;

    @Column(nullable = false)
    private int estimatedMinutes = 45;

    @Column(nullable = false, updatable = false)
    private Instant placedAt = Instant.now();

    private Instant updatedAt = Instant.now();

    @Column(length = 255)
    private String cancellationReason;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    protected CustomerOrder() {
        // required by JPA
    }

    public CustomerOrder(String orderReference, Long customerId, String customerName,
                         String customerEmail, String customerPhone,
                         Long restaurantId, String restaurantName,
                         String deliveryAddress, String deliveryNote) {
        this.orderReference = orderReference;
        this.customerId = customerId;
        this.customerName = customerName;
        this.customerEmail = customerEmail;
        this.customerPhone = customerPhone;
        this.restaurantId = restaurantId;
        this.restaurantName = restaurantName;
        this.deliveryAddress = deliveryAddress;
        this.deliveryNote = deliveryNote;
    }

    public void addItem(OrderItem item) {
        item.setOrder(this);
        this.items.add(item);
    }

    public void applyTotals(BigDecimal itemsTotal, BigDecimal deliveryFee, BigDecimal serviceCharge) {
        this.itemsTotal = itemsTotal;
        this.deliveryFee = deliveryFee;
        this.serviceCharge = serviceCharge;
        this.totalAmount = itemsTotal.add(deliveryFee).add(serviceCharge);
        touch();
    }

    public void applyPayment(String method, String status, String transactionId, String message) {
        this.paymentMethod = method;
        this.paymentStatus = status;
        this.paymentTransactionId = transactionId;
        this.paymentMessage = message;
        touch();
    }

    public void applySoapTrace(String requestXml, String responseXml) {
        this.soapRequestXml = requestXml;
        this.soapResponseXml = responseXml;
    }

    public void changeStatus(OrderStatus newStatus) {
        this.status = newStatus;
        touch();
    }

    public void cancel(String reason) {
        this.status = OrderStatus.CANCELLED;
        this.cancellationReason = reason;
        touch();
    }

    private void touch() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getOrderReference() { return orderReference; }
    public Long getCustomerId() { return customerId; }
    public String getCustomerName() { return customerName; }
    public String getCustomerEmail() { return customerEmail; }
    public String getCustomerPhone() { return customerPhone; }
    public Long getRestaurantId() { return restaurantId; }
    public String getRestaurantName() { return restaurantName; }
    public String getDeliveryAddress() { return deliveryAddress; }
    public String getDeliveryNote() { return deliveryNote; }
    public OrderStatus getStatus() { return status; }
    public BigDecimal getItemsTotal() { return itemsTotal; }
    public BigDecimal getDeliveryFee() { return deliveryFee; }
    public BigDecimal getServiceCharge() { return serviceCharge; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public String getPaymentMethod() { return paymentMethod; }
    public String getPaymentStatus() { return paymentStatus; }
    public String getPaymentTransactionId() { return paymentTransactionId; }
    public String getPaymentMessage() { return paymentMessage; }
    public String getSoapRequestXml() { return soapRequestXml; }
    public String getSoapResponseXml() { return soapResponseXml; }
    public int getEstimatedMinutes() { return estimatedMinutes; }
    public Instant getPlacedAt() { return placedAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public String getCancellationReason() { return cancellationReason; }
    public List<OrderItem> getItems() { return items; }

    public void setEstimatedMinutes(int estimatedMinutes) { this.estimatedMinutes = estimatedMinutes; }
}
