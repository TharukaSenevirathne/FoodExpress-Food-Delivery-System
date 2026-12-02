package lk.ac.sab.foodexpress.payments.contract;

import jakarta.xml.bind.annotation.XmlEnum;
import jakarta.xml.bind.annotation.XmlType;

/** Mirrors the tns:PaymentMethod simple type in payments.xsd. */
@XmlType(name = "PaymentMethod")
@XmlEnum
public enum PaymentMethod {
    CARD,
    CASH_ON_DELIVERY,
    WALLET
}
