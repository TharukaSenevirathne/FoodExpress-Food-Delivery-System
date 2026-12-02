package lk.ac.sab.foodexpress.payments.contract;

import jakarta.xml.bind.annotation.adapters.XmlAdapter;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;

/**
 * JAXB has no built-in binding for java.time, so xs:dateTime is converted by hand.
 * ISO_OFFSET_DATE_TIME is exactly the lexical form xs:dateTime expects, for example
 * 2026-12-01T20:45:11.482+05:30.
 */
public class OffsetDateTimeAdapter extends XmlAdapter<String, OffsetDateTime> {

    @Override
    public OffsetDateTime unmarshal(String value) {
        return (value == null || value.isBlank())
                ? null
                : OffsetDateTime.parse(value, DateTimeFormatter.ISO_OFFSET_DATE_TIME);
    }

    @Override
    public String marshal(OffsetDateTime value) {
        return value == null ? null : value.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
    }
}
