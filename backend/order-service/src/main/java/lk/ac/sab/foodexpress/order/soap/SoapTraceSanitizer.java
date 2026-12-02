package lk.ac.sab.foodexpress.order.soap;

import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Removes the card number and security code from a SOAP envelope before it is
 * stored against an order.
 *
 * The envelope that went over the wire has to carry the real card details, but
 * keeping them in the order database afterwards would be a serious mistake: full
 * card numbers must never be stored, and the Service Inspector page would otherwise
 * put one on screen during the demonstration.
 *
 * Only the element VALUES are replaced. The structure, namespaces and element order
 * are untouched, so the trace still shows exactly what a ProcessPaymentRequest
 * looks like.
 */
@Component
public class SoapTraceSanitizer {

    /** Matches the text inside a cardNumber element, with or without a namespace prefix. */
    private static final Pattern CARD_NUMBER =
            Pattern.compile("(<(?:\\w+:)?cardNumber>)([^<]*)(</(?:\\w+:)?cardNumber>)");

    private static final Pattern CVV =
            Pattern.compile("(<(?:\\w+:)?cvv>)([^<]*)(</(?:\\w+:)?cvv>)");

    public String sanitize(String xml) {
        if (xml == null) {
            return null;
        }

        String result = maskCardNumber(xml);
        return CVV.matcher(result).replaceAll("$1***$3");
    }

    /** Leaves the last four digits readable, which is what a receipt would show. */
    private String maskCardNumber(String xml) {
        Matcher matcher = CARD_NUMBER.matcher(xml);
        StringBuilder out = new StringBuilder();

        while (matcher.find()) {
            String digits = matcher.group(2).replaceAll("[^0-9]", "");
            String masked = digits.length() >= 4
                    ? "**** **** **** " + digits.substring(digits.length() - 4)
                    : "****";
            matcher.appendReplacement(out, Matcher.quoteReplacement(matcher.group(1) + masked + matcher.group(3)));
        }
        matcher.appendTail(out);

        return out.toString();
    }
}
