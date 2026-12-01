package vn.edu.ptit.npoj.transport.rmi;

import java.io.Serializable;
import java.util.Locale;

import RMI.OrderTotal;
import RMI.TicketSla;

final class RmiObjectPayloads {
    static final String TICKET_SLA = "TICKET_SLA:";
    static final String ORDER_TOTAL = "ORDER_TOTAL:";
    private RmiObjectPayloads() { }

    static Serializable decode(String payload) {
        if (payload.startsWith(TICKET_SLA)) {
            String[] fields = fields(payload.substring(TICKET_SLA.length()), 5);
            var value = new TicketSla(fields[0], fields[1], Integer.parseInt(fields[2]));
            value.setBreached(Boolean.parseBoolean(fields[3])); value.setAction(fields[4]);
            return value;
        }
        if (payload.startsWith(ORDER_TOTAL)) {
            String[] fields = fields(payload.substring(ORDER_TOTAL.length()), 6);
            var value = new OrderTotal(fields[0], Double.parseDouble(fields[1]),
                    Double.parseDouble(fields[2]), Double.parseDouble(fields[3]));
            value.setTotal(Double.parseDouble(fields[4])); value.setStatus(fields[5]);
            return value;
        }
        throw new IllegalArgumentException("Unsupported RMI object challenge profile");
    }

    static String encode(Serializable object) {
        if (object instanceof TicketSla value) {
            return String.join("|", value.getTicketId(), value.getPriority(),
                    Integer.toString(value.getOpenedHoursAgo()), Boolean.toString(value.isBreached()),
                    value.getAction());
        }
        if (object instanceof OrderTotal value) {
            return String.join("|", value.getOrderId(), decimal(value.getItemsSubtotal()),
                    decimal(value.getShippingFee()), decimal(value.getDiscountRate()),
                    decimal(value.getTotal()), value.getStatus());
        }
        throw new IllegalArgumentException("Unsupported RMI object submission type: "
                + (object == null ? "null" : object.getClass().getName()));
    }

    private static String[] fields(String value, int count) {
        String[] fields = value.split("\\|", -1);
        if (fields.length != count) throw new IllegalArgumentException("Invalid RMI object payload");
        return fields;
    }

    private static String decimal(double value) { return String.format(Locale.ROOT, "%.2f", value); }
}
