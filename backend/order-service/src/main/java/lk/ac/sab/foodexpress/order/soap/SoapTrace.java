package lk.ac.sab.foodexpress.order.soap;

/**
 * The raw XML of one SOAP exchange, captured so the user interface can display it.
 *
 * The brief asks us to "demonstrate an actual request/response or service
 * interaction during the presentation". Rather than reading it out of a log file,
 * order-service keeps the exact envelope it sent and the exact envelope it received
 * and stores both against the order, so the Service Inspector page can show them.
 */
public record SoapTrace(String requestXml, String responseXml, boolean fault) {

    public static SoapTrace empty() {
        return new SoapTrace(null, null, false);
    }

    /**
     * Carries the trace of the current call between the interceptor, which sees the
     * raw messages, and the client, which sees the unmarshalled objects.
     *
     * A ThreadLocal is the right tool because WebServiceTemplate performs the call on
     * the calling thread: the interceptor and the client are the same thread, and two
     * concurrent checkouts cannot overwrite each other.
     */
    public static final class Holder {

        private static final ThreadLocal<String> REQUEST = new ThreadLocal<>();
        private static final ThreadLocal<String> RESPONSE = new ThreadLocal<>();
        private static final ThreadLocal<Boolean> FAULT = new ThreadLocal<>();

        private Holder() {
        }

        public static void begin() {
            clear();
        }

        public static void recordRequest(String xml) {
            REQUEST.set(xml);
        }

        public static void recordResponse(String xml, boolean fault) {
            RESPONSE.set(xml);
            FAULT.set(fault);
        }

        public static SoapTrace current() {
            return new SoapTrace(REQUEST.get(), RESPONSE.get(), Boolean.TRUE.equals(FAULT.get()));
        }

        /** Must always run in a finally block, or the thread would leak the last call. */
        public static void clear() {
            REQUEST.remove();
            RESPONSE.remove();
            FAULT.remove();
        }
    }
}
