package lk.ac.sab.foodexpress.payments.contract;

import jakarta.xml.bind.annotation.XmlEnum;
import jakarta.xml.bind.annotation.XmlType;

/** Mirrors the tns:PaymentStatus simple type in payments.xsd. */
@XmlType(name = "PaymentStatus")
@XmlEnum
public enum PaymentStatus {
    AUTHORIZED,
    PENDING,
    DECLINED,
    REFUNDED
}
