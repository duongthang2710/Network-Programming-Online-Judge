package vn.edu.ptit.npoj.transport.rmi;

import java.io.Serializable;
import java.util.Locale;

import RMI.Book;
import RMI.BookX;
import RMI.Employee;
import RMI.Event;
import RMI.OrderTotal;
import RMI.ProductX;
import RMI.Student;
import RMI.TicketSla;

final class RmiObjectPayloads {
    static final String TICKET_SLA = "TICKET_SLA:";
    static final String ORDER_TOTAL = "ORDER_TOTAL:";
    static final String PRODUCT_X = "PRODUCT_X:";
    static final String EMPLOYEE = "EMPLOYEE:";
    static final String BOOK = "BOOK:";
    static final String BOOK_X = "BOOK_X:";
    static final String STUDENT = "RMI_STUDENT:";
    static final String EVENT = "EVENT:";
    static final String ORDER = "RMI_ORDER:";
    static final String TICKET = "RMI_TICKET:";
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
        if (payload.startsWith(PRODUCT_X)) {
            String[] fields = fields(payload.substring(PRODUCT_X.length()), 4);
            return new ProductX(fields[0], fields[1], fields[2], Integer.parseInt(fields[3]));
        }
        if (payload.startsWith(EMPLOYEE)) {
            String[] fields = fields(payload.substring(EMPLOYEE.length()), 5);
            var value = new Employee(fields[0], fields[1], Double.parseDouble(fields[2]),
                    Integer.parseInt(fields[3]));
            value.setFinalSalary(Double.parseDouble(fields[4]));
            return value;
        }
        if (payload.startsWith(BOOK_X)) {
            String[] fields = fields(payload.substring(BOOK_X.length()), 6);
            var value = new BookX(fields[0], fields[1], fields[2], Integer.parseInt(fields[3]), fields[4]);
            value.setCode(fields[5]);
            return value;
        }
        if (payload.startsWith(BOOK)) {
            String[] fields = fields(payload.substring(BOOK.length()), 6);
            var value = new Book(fields[0], fields[1], fields[2], Integer.parseInt(fields[3]),
                    Integer.parseInt(fields[4]));
            value.setCode(fields[5]);
            return value;
        }
        if (payload.startsWith(STUDENT)) {
            String[] fields = fields(payload.substring(STUDENT.length()), 4);
            var value = new Student(fields[0], fields[1], Integer.parseInt(fields[2]));
            value.setCode(fields[3]);
            return value;
        }
        if (payload.startsWith(EVENT)) {
            String[] fields = fields(payload.substring(EVENT.length()), 5);
            var value = new Event(fields[0], fields[1], fields[2], Integer.parseInt(fields[3]));
            value.setEventCode(fields[4]);
            return value;
        }
        if (payload.startsWith(ORDER)) {
            String[] fields = fields(payload.substring(ORDER.length()), 5);
            var value = new RMI.Order(fields[0], fields[1], fields[2], fields[3]);
            value.setOrderCode(fields[4]);
            return value;
        }
        if (payload.startsWith(TICKET)) {
            String[] fields = fields(payload.substring(TICKET.length()), 4);
            var value = new RMI.Ticket(fields[0], fields[1], fields[2]);
            value.setTicketCode(fields[3]);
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
        if (object instanceof ProductX value) {
            return String.join("|", value.getId(), value.getCode(), value.getDiscountCode(),
                    Integer.toString(value.getDiscount()));
        }
        if (object instanceof Employee value) {
            return String.join("|", value.getId(), value.getName(), decimal(value.getBaseSalary()),
                    Integer.toString(value.getExperienceYears()), decimal(value.getFinalSalary()));
        }
        if (object instanceof Book value) {
            return String.join("|", value.getId(), value.getTitle(), value.getAuthor(),
                    Integer.toString(value.getYearPublished()), Integer.toString(value.getPageCount()),
                    value.getCode());
        }
        if (object instanceof BookX value) {
            return String.join("|", value.getId(), value.getTitle(), value.getAuthor(),
                    Integer.toString(value.getYearPublished()), value.getGenre(), value.getCode());
        }
        if (object instanceof Student value) {
            return String.join("|", value.getId(), value.getName(),
                    Integer.toString(value.getEnrollmentYear()), value.getCode());
        }
        if (object instanceof Event value) {
            return String.join("|", value.getId(), value.getEventName(), value.getEventDate(),
                    Integer.toString(value.getExpectedAttendance()), value.getEventCode());
        }
        if (object instanceof RMI.Order value) {
            return String.join("|", value.getId(), value.getCustomerCode(), value.getOrderDate(),
                    value.getShippingType(), value.getOrderCode());
        }
        if (object instanceof RMI.Ticket value) {
            return String.join("|", value.getId(), value.getEventName(), value.getSaleDate(),
                    value.getTicketCode());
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
