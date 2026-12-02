package lk.ac.sab.foodexpress.payments.contract;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

import java.math.BigDecimal;

/**
 * Body of the ProcessPayment SOAP operation.
 *
 * Marshalled by JAXB into the SOAP body as, for example:
 *
 * <pre>
 * &lt;pay:ProcessPaymentRequest xmlns:pay="http://foodexpress.sab.ac.lk/payments"&gt;
 *     &lt;pay:orderReference&gt;FX-20261201-0007&lt;/pay:orderReference&gt;
 *     &lt;pay:customerId&gt;2&lt;/pay:customerId&gt;
 *     &lt;pay:amount&gt;3850.00&lt;/pay:amount&gt;
 *     &lt;pay:currency&gt;LKR&lt;/pay:currency&gt;
 *     &lt;pay:method&gt;CARD&lt;/pay:method&gt;
 *     &lt;pay:cardHolderName&gt;Kasun Perera&lt;/pay:cardHolderName&gt;
 *     &lt;pay:cardNumber&gt;4539578763621486&lt;/pay:cardNumber&gt;
 *     &lt;pay:expiryMonth&gt;8&lt;/pay:expiryMonth&gt;
 *     &lt;pay:expiryYear&gt;2029&lt;/pay:expiryYear&gt;
 *     &lt;pay:cvv&gt;123&lt;/pay:cvv&gt;
 * &lt;/pay:ProcessPaymentRequest&gt;
 * </pre>
 *
 * propOrder repeats the xs:sequence of the schema: with xs:sequence the order of the
 * child elements is part of the contract, not a detail.
 */
@XmlRootElement(name = "ProcessPaymentRequest")
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "ProcessPaymentRequest", propOrder = {
        "orderReference", "customerId", "amount", "currency", "method",
        "cardHolderName", "cardNumber", "expiryMonth", "expiryYear", "cvv"})
public class ProcessPaymentRequest {

    @XmlElement(required = true)
    private String orderReference;

    @XmlElement(required = true)
    private long customerId;

    @XmlElement(required = true)
    private BigDecimal amount;

    @XmlElement(required = true)
    private String currency;

    @XmlElement(required = true)
    private PaymentMethod method;

    private String cardHolderName;
    private String cardNumber;
    private Integer expiryMonth;
    private Integer expiryYear;
    private String cvv;

    public ProcessPaymentRequest() {
        // required by JAXB
    }

    public String getOrderReference() { return orderReference; }
    public void setOrderReference(String orderReference) { this.orderReference = orderReference; }

    public long getCustomerId() { return customerId; }
    public void setCustomerId(long customerId) { this.customerId = customerId; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public PaymentMethod getMethod() { return method; }
    public void setMethod(PaymentMethod method) { this.method = method; }

    public String getCardHolderName() { return cardHolderName; }
    public void setCardHolderName(String cardHolderName) { this.cardHolderName = cardHolderName; }

    public String getCardNumber() { return cardNumber; }
    public void setCardNumber(String cardNumber) { this.cardNumber = cardNumber; }

    public Integer getExpiryMonth() { return expiryMonth; }
    public void setExpiryMonth(Integer expiryMonth) { this.expiryMonth = expiryMonth; }

    public Integer getExpiryYear() { return expiryYear; }
    public void setExpiryYear(Integer expiryYear) { this.expiryYear = expiryYear; }

    public String getCvv() { return cvv; }
    public void setCvv(String cvv) { this.cvv = cvv; }
}
