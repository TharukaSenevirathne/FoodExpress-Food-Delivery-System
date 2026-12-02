package lk.ac.sab.foodexpress.payment.service;

import org.springframework.stereotype.Component;

import java.time.YearMonth;

/**
 * Card checks that a real payment gateway performs before it even contacts the
 * issuing bank. No external network call is made: this project simulates the bank,
 * but the validation itself is genuine.
 */
@Component
public class CardValidator {

    /** Strips spaces and dashes so "4539 5787 6362 1486" is accepted. */
    public String normalise(String cardNumber) {
        return cardNumber == null ? "" : cardNumber.replaceAll("[^0-9]", "");
    }

    public boolean hasPlausibleLength(String digits) {
        return digits.length() >= 13 && digits.length() <= 19;
    }

    /**
     * The Luhn algorithm, the checksum every real card number satisfies.
     *
     * Walking from the rightmost digit leftwards, every second digit is doubled and
     * a result above 9 has 9 subtracted from it. A valid number has a total that is
     * divisible by 10. It catches single mistyped digits and most transpositions.
     */
    public boolean passesLuhn(String digits) {
        if (digits.isEmpty()) {
            return false;
        }

        int sum = 0;
        boolean doubleThisDigit = false;

        for (int i = digits.length() - 1; i >= 0; i--) {
            int digit = digits.charAt(i) - '0';

            if (doubleThisDigit) {
                digit = digit * 2;
                if (digit > 9) {
                    digit = digit - 9;
                }
            }

            sum = sum + digit;
            doubleThisDigit = !doubleThisDigit;
        }

        return sum % 10 == 0;
    }

    public boolean isExpired(Integer expiryMonth, Integer expiryYear) {
        if (expiryMonth == null || expiryYear == null) {
            return true;
        }
        if (expiryMonth < 1 || expiryMonth > 12) {
            return true;
        }
        return YearMonth.of(expiryYear, expiryMonth).isBefore(YearMonth.now());
    }

    public boolean isValidCvv(String cvv) {
        return cvv != null && cvv.matches("[0-9]{3,4}");
    }

    /** "4539578763621486" becomes "**** **** **** 1486". */
    public String mask(String digits) {
        if (digits.length() < 4) {
            return "****";
        }
        return "**** **** **** " + digits.substring(digits.length() - 4);
    }
}
