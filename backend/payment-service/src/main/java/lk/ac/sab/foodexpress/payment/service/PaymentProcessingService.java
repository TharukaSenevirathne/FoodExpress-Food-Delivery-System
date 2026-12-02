package lk.ac.sab.foodexpress.payment.service;

import lk.ac.sab.foodexpress.payment.domain.Payment;
import lk.ac.sab.foodexpress.payment.domain.PaymentRepository;
import lk.ac.sab.foodexpress.payments.contract.GetPaymentStatusRequest;
import lk.ac.sab.foodexpress.payments.contract.GetPaymentStatusResponse;
import lk.ac.sab.foodexpress.payments.contract.PaymentMethod;
import lk.ac.sab.foodexpress.payments.contract.PaymentStatus;
import lk.ac.sab.foodexpress.payments.contract.ProcessPaymentRequest;
import lk.ac.sab.foodexpress.payments.contract.ProcessPaymentResponse;
import lk.ac.sab.foodexpress.payments.contract.RefundPaymentRequest;
import lk.ac.sab.foodexpress.payments.contract.RefundPaymentResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.Locale;
import java.util.Optional;

/**
 * The behaviour behind the three SOAP operations.
 *
 * There is no real acquiring bank, so authorisation is simulated. The simulation is
 * deliberately rule-based rather than random, so the live demonstration is
 * repeatable:
 *
 *   CASH_ON_DELIVERY  -> PENDING,  money is collected by the rider
 *   WALLET            -> AUTHORIZED
 *   CARD              -> validated (length, Luhn checksum, expiry, CVV) and then
 *                        AUTHORIZED, except that any card number ending in 0000 is
 *                        DECLINED so a failure path can be shown on demand.
 *
 * Two different kinds of failure are modelled, and the difference is worth stating
 * during the demonstration:
 *
 *   a broken CONTRACT (no card number on a CARD payment) raises a SOAP Fault;
 *   a refused PAYMENT (wrong checksum, expired card) is a normal SOAP response
 *   carrying status DECLINED, because the service did its job correctly.
 */
@Service
public class PaymentProcessingService {

    private static final Logger log = LoggerFactory.getLogger(PaymentProcessingService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String AUTH_CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final PaymentRepository payments;
    private final CardValidator cardValidator;

    public PaymentProcessingService(PaymentRepository payments, CardValidator cardValidator) {
        this.payments = payments;
        this.cardValidator = cardValidator;
    }

    // =================================================== operation 1: process

    @Transactional
    public ProcessPaymentResponse process(ProcessPaymentRequest request) {
        validateContract(request);

        // Idempotency: if this order was already paid for, return the original
        // transaction instead of charging the customer a second time.
        Optional<Payment> existing = payments.findFirstByOrderReferenceOrderByIdDesc(request.getOrderReference());
        if (existing.isPresent() && isSettled(existing.get().getStatus())) {
            Payment payment = existing.get();
            log.info("Order {} already has payment {} with status {} - returning it unchanged",
                    payment.getOrderReference(), payment.getTransactionId(), payment.getStatus());
            return toProcessResponse(payment, "Existing payment returned, the order was already paid for");
        }

        Payment payment = switch (request.getMethod()) {
            case CASH_ON_DELIVERY -> cashOnDelivery(request);
            case WALLET -> wallet(request);
            case CARD -> card(request);
        };

        payments.save(payment);
        log.info("Processed {} payment {} for order {}: {} ({})",
                payment.getMethod(), payment.getTransactionId(), payment.getOrderReference(),
                payment.getStatus(), payment.getMessage());

        return toProcessResponse(payment, payment.getMessage());
    }

    private Payment cashOnDelivery(ProcessPaymentRequest request) {
        return new Payment(newTransactionId(), request.getOrderReference(), request.getCustomerId(),
                request.getAmount(), request.getCurrency(), PaymentMethod.CASH_ON_DELIVERY,
                PaymentStatus.PENDING, null, null,
                "Cash on delivery, LKR " + request.getAmount() + " to be collected by the rider");
    }

    private Payment wallet(ProcessPaymentRequest request) {
        return new Payment(newTransactionId(), request.getOrderReference(), request.getCustomerId(),
                request.getAmount(), request.getCurrency(), PaymentMethod.WALLET,
                PaymentStatus.AUTHORIZED, newAuthorizationCode(), null,
                "Paid from the FoodExpress wallet");
    }

    private Payment card(ProcessPaymentRequest request) {
        String digits = cardValidator.normalise(request.getCardNumber());
        String masked = cardValidator.mask(digits);

        String declineReason = declineReasonFor(request, digits);
        if (declineReason != null) {
            return new Payment(newTransactionId(), request.getOrderReference(), request.getCustomerId(),
                    request.getAmount(), request.getCurrency(), PaymentMethod.CARD,
                    PaymentStatus.DECLINED, null, masked, declineReason);
        }

        return new Payment(newTransactionId(), request.getOrderReference(), request.getCustomerId(),
                request.getAmount(), request.getCurrency(), PaymentMethod.CARD,
                PaymentStatus.AUTHORIZED, newAuthorizationCode(), masked,
                "Card payment authorised");
    }

    /** Returns null when the card is acceptable, otherwise the reason to decline. */
    private String declineReasonFor(ProcessPaymentRequest request, String digits) {
        if (!cardValidator.hasPlausibleLength(digits)) {
            return "Declined: a card number must contain between 13 and 19 digits";
        }
        if (!cardValidator.passesLuhn(digits)) {
            return "Declined: the card number failed the Luhn checksum";
        }
        if (cardValidator.isExpired(request.getExpiryMonth(), request.getExpiryYear())) {
            return "Declined: the card has expired";
        }
        if (!cardValidator.isValidCvv(request.getCvv())) {
            return "Declined: the security code must be 3 or 4 digits";
        }
        if (digits.endsWith("0000")) {
            // Reserved test range, so a declined payment can be demonstrated on demand.
            return "Declined by the issuing bank: insufficient funds";
        }
        return null;
    }

    // ================================================ operation 2: get status

    @Transactional(readOnly = true)
    public GetPaymentStatusResponse status(GetPaymentStatusRequest request) {
        boolean hasTransactionId = StringUtils.hasText(request.getTransactionId());
        boolean hasOrderReference = StringUtils.hasText(request.getOrderReference());

        if (hasTransactionId == hasOrderReference) {
            throw new PaymentValidationException(
                    "Supply exactly one of transactionId or orderReference");
        }

        Payment payment = hasTransactionId
                ? payments.findByTransactionId(request.getTransactionId())
                        .orElseThrow(() -> new PaymentNotFoundException(
                                "No payment found with transaction id " + request.getTransactionId()))
                : payments.findFirstByOrderReferenceOrderByIdDesc(request.getOrderReference())
                        .orElseThrow(() -> new PaymentNotFoundException(
                                "No payment found for order " + request.getOrderReference()));

        GetPaymentStatusResponse response = new GetPaymentStatusResponse();
        response.setTransactionId(payment.getTransactionId());
        response.setOrderReference(payment.getOrderReference());
        response.setStatus(payment.getStatus());
        response.setAmount(payment.getAmount());
        response.setCurrency(payment.getCurrency());
        response.setMethod(payment.getMethod());
        response.setMessage(payment.getMessage());
        response.setProcessedAt(payment.getProcessedAt());
        return response;
    }

    // ==================================================== operation 3: refund

    @Transactional
    public RefundPaymentResponse refund(RefundPaymentRequest request) {
        if (!StringUtils.hasText(request.getTransactionId())) {
            throw new PaymentValidationException("transactionId is required to refund a payment");
        }
        if (!StringUtils.hasText(request.getReason())) {
            throw new PaymentValidationException("A refund reason is required");
        }

        Payment payment = payments.findByTransactionId(request.getTransactionId())
                .orElseThrow(() -> new PaymentNotFoundException(
                        "No payment found with transaction id " + request.getTransactionId()));

        if (payment.getStatus() == PaymentStatus.REFUNDED) {
            throw new PaymentValidationException(
                    "Payment " + payment.getTransactionId() + " has already been refunded");
        }
        if (payment.getStatus() == PaymentStatus.DECLINED) {
            throw new PaymentValidationException(
                    "Payment " + payment.getTransactionId() + " was declined, so there is nothing to refund");
        }

        payment.markRefunded(request.getReason());
        payments.save(payment);
        log.info("Refunded payment {} for order {}: {}",
                payment.getTransactionId(), payment.getOrderReference(), request.getReason());

        RefundPaymentResponse response = new RefundPaymentResponse();
        response.setTransactionId(payment.getTransactionId());
        response.setOrderReference(payment.getOrderReference());
        response.setStatus(payment.getStatus());
        response.setRefundedAmount(payment.getAmount());
        response.setCurrency(payment.getCurrency());
        response.setMessage(payment.getMessage());
        response.setRefundedAt(payment.getRefundedAt());
        return response;
    }

    // ================================================================ helpers

    /**
     * Contract level checks. Anything rejected here comes back as a SOAP Fault,
     * because the message itself was not usable.
     */
    private void validateContract(ProcessPaymentRequest request) {
        if (!StringUtils.hasText(request.getOrderReference())) {
            throw new PaymentValidationException("orderReference is required");
        }
        if (request.getCustomerId() <= 0) {
            throw new PaymentValidationException("customerId must be a positive number");
        }
        if (request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new PaymentValidationException("amount must be greater than zero");
        }
        if (request.getCurrency() == null || !request.getCurrency().matches("[A-Z]{3}")) {
            throw new PaymentValidationException(
                    "currency must be a three letter ISO code such as LKR");
        }
        if (request.getMethod() == null) {
            throw new PaymentValidationException(
                    "method must be one of CARD, CASH_ON_DELIVERY or WALLET");
        }
        if (request.getMethod() == PaymentMethod.CARD) {
            if (!StringUtils.hasText(request.getCardHolderName())) {
                throw new PaymentValidationException("cardHolderName is required for a CARD payment");
            }
            if (!StringUtils.hasText(request.getCardNumber())) {
                throw new PaymentValidationException("cardNumber is required for a CARD payment");
            }
        }
    }

    private boolean isSettled(PaymentStatus status) {
        return status == PaymentStatus.AUTHORIZED || status == PaymentStatus.PENDING;
    }

    private ProcessPaymentResponse toProcessResponse(Payment payment, String message) {
        ProcessPaymentResponse response = new ProcessPaymentResponse();
        response.setTransactionId(payment.getTransactionId());
        response.setOrderReference(payment.getOrderReference());
        response.setStatus(payment.getStatus());
        response.setAmount(payment.getAmount());
        response.setCurrency(payment.getCurrency());
        response.setMethod(payment.getMethod());
        response.setAuthorizationCode(payment.getAuthorizationCode());
        response.setMaskedCardNumber(payment.getMaskedCardNumber());
        response.setMessage(message);
        response.setProcessedAt(payment.getProcessedAt());
        return response;
    }

    private String newTransactionId() {
        StringBuilder sb = new StringBuilder("FXPAY-");
        for (int i = 0; i < 12; i++) {
            sb.append(AUTH_CODE_ALPHABET.charAt(RANDOM.nextInt(AUTH_CODE_ALPHABET.length())));
        }
        return sb.toString();
    }

    private String newAuthorizationCode() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            sb.append(AUTH_CODE_ALPHABET.charAt(RANDOM.nextInt(AUTH_CODE_ALPHABET.length())));
        }
        return sb.toString().toUpperCase(Locale.ROOT);
    }
}
