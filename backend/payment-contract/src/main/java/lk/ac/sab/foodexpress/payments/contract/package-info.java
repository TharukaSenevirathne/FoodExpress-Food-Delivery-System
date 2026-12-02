/**
 * JAXB bindings for the FoodExpress payment SOAP contract.
 *
 * The package level @XmlSchema below is what makes every element in these classes
 * land in the correct XML namespace and be namespace qualified, exactly as the
 * payments.xsd schema declares with elementFormDefault="qualified".
 *
 * In a cross-organisation project these classes would be produced by running xjc or
 * wsimport against the published WSDL. They are kept in source here so that the code
 * shown during the demonstration matches the schema line for line.
 */
@jakarta.xml.bind.annotation.XmlSchema(
        namespace = PaymentNamespace.URI,
        elementFormDefault = jakarta.xml.bind.annotation.XmlNsForm.QUALIFIED)
package lk.ac.sab.foodexpress.payments.contract;
