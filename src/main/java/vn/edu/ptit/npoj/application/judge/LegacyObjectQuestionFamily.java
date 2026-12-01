package vn.edu.ptit.npoj.application.judge;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.LongFunction;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.judge.AnswerComparators;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.transport.common.ObjectPayloads;

/**
 * Object-question compatibility profiles. They deliberately reuse the public object artifacts
 * shipped by this server so the private source-bank models never become repository dependencies.
 */
@Component
public class LegacyObjectQuestionFamily implements QuestionHandlerFamily {
    private static final Map<ProtocolType, List<String>> ALIASES = Map.of(
            ProtocolType.TCP_OBJECT, List.of("JNP-917", "JNP-918", "JNP-983", "JNP-1449"),
            ProtocolType.UDP_OBJECT, List.of("JNP-937", "JNP-1000", "JNP-1001"),
            ProtocolType.RMI_OBJECT, List.of("JNP-1002", "JNP-1341", "JNP-1342", "JNP-1343",
                    "JNP-1344", "JNP-1345", "JNP-1346", "JNP-1347"),
            ProtocolType.WS_OBJECT, range(1431, 1440)
    );

    @Override public String name() { return "legacy-object"; }

    @Override
    public Collection<QuestionHandler> handlers() {
        List<QuestionHandler> handlers = new ArrayList<>();
        ALIASES.forEach((protocol, aliases) -> aliases.forEach(alias -> handlers.add(
                new DeclarativeQuestionHandler(alias, protocol, generator(alias),
                        AnswerComparators.exactText()))));
        return List.copyOf(handlers);
    }

    private static LongFunction<GeneratedChallenge> generator(String alias) {
        return ignored -> switch (alias) {
            case "JNP-917" -> tcpStudent(917, "lap-top-2015", 3.45f, "B+");
            case "JNP-918" -> tcpStudent(918, "customer-user", 3.10f, "B");
            case "JNP-983" -> tcpProduct(983, "Network Laptop", 1234.50, 15);
            case "JNP-1449" -> tcpStudent(1449, "address-hn-10000", 4.0f, "A");
            case "JNP-937" -> udpEmployee("P937", "Network Product", 9370, "2026-01-01");
            case "JNP-1000" -> udpProduct("B1000", "Network Programming", 1000, 0, 10, 900);
            case "JNP-1001" -> udpEmployee("E1001", "Nguyen Van An", 12000, "2020-10-15");
            case "JNP-1002" -> rmiOrder("P1002", 1002, 0, 12, 881.76, "READY");
            case "JNP-1341" -> rmiOrder("E1341", 1341, 0, 15, 1542.15, "READY");
            case "JNP-1342" -> rmiTicket("B1342", "MEDIUM", 1342, false, "JA1317345");
            case "JNP-1343" -> rmiTicket("B1343", "LOW", 1343, false, "Jn2457");
            case "JNP-1344" -> rmiTicket("S1344", "LOW", 1344, false, "B22TUAN_NV");
            case "JNP-1345" -> rmiTicket("V1345", "HIGH", 1345, false, "LCN1205");
            case "JNP-1346" -> rmiTicket("O1346", "HIGH", 1346, false, "EX4560510");
            case "JNP-1347" -> rmiTicket("T1347", "CRITICAL", 1347, false, "CT061593");
            case "JNP-1431" -> wsProduct("Laptop", 100, 10, 5, 104.5);
            case "JNP-1432" -> wsProduct("Employee working days", 7, 0, 0, 5);
            case "JNP-1433" -> wsCustomers("E01|8|7000", "E01|8|7000");
            case "JNP-1434" -> wsCustomers("S01|9|8.5\u001eS02|3|4.0", "S01|9|8.5\u001eS02|3|4");
            case "JNP-1435" -> wsCustomers("C01|5|9000\u001eC02|2|1200", "C01|5|9000");
            case "JNP-1436" -> wsCustomers("O01|40|1\u001eO02|10|1", "O01|40|1");
            case "JNP-1437" -> wsCustomers("S01|9|9.5\u001eS02|7|8.0", "S01|9|9.5");
            case "JNP-1438" -> wsCustomers("P01|90|10\u001eP02|60|8", "P01|90|10");
            case "JNP-1439" -> wsCustomers("C01|7|6500\u001eC02|3|8000", "C01|7|6500");
            case "JNP-1440" -> wsCustomers("C01|8|190\u001eC02|4|20", "C01|8|190");
            default -> throw new IllegalArgumentException("Unsupported legacy object alias " + alias);
        };
    }

    private static GeneratedChallenge tcpStudent(int id, String code, float gpa, String letter) {
        String common = id + "|" + PhaseFourValues.encode(code) + "|"
                + ModernSocketAlgorithms.decimal(gpa) + "|";
        return challenge(ObjectPayloads.STUDENT + common, common + letter);
    }

    private static GeneratedChallenge tcpProduct(int id, String name, double price, int discount) {
        String common = id + "|" + PhaseFourValues.encode(name) + "|"
                + ModernSocketAlgorithms.decimal(price) + "|";
        return challenge(common + "0", common + discount);
    }

    private static GeneratedChallenge udpEmployee(String id, String name, double salary, String date) {
        String common = id + "|" + PhaseFourValues.encode(name) + "|"
                + ModernSocketAlgorithms.decimal(salary) + "|";
        return challenge(common + date, common + date);
    }

    private static GeneratedChallenge udpProduct(
            String id, String name, double base, double tax, double discount, double result
    ) {
        String common = id + "|" + PhaseFourValues.encode(name) + "|"
                + ModernSocketAlgorithms.decimal(base) + "|" + ModernSocketAlgorithms.decimal(tax)
                + "|" + ModernSocketAlgorithms.decimal(discount) + "|";
        return challenge(ObjectPayloads.PRICED_PRODUCT + common + "0.00",
                common + ModernSocketAlgorithms.decimal(result));
    }

    private static GeneratedChallenge rmiTicket(
            String id, String priority, int hours, boolean breached, String action
    ) {
        String common = id + "|" + priority + "|" + hours + "|";
        return challenge("TICKET_SLA:" + common + "false|", common + breached + "|" + action);
    }

    private static GeneratedChallenge rmiOrder(
            String id, double subtotal, double shipping, double discount, double total, String status
    ) {
        String common = id + "|" + ModernSocketAlgorithms.decimal(subtotal) + "|"
                + ModernSocketAlgorithms.decimal(shipping) + "|"
                + ModernSocketAlgorithms.decimal(discount) + "|";
        return challenge("ORDER_TOTAL:" + common + "0.00|PENDING",
                common + ModernSocketAlgorithms.decimal(total) + "|" + status);
    }

    private static GeneratedChallenge wsProduct(
            String name, double price, double tax, double discount, double result
    ) {
        String common = name + "|" + ModernSocketAlgorithms.decimal(price) + "|"
                + ModernSocketAlgorithms.decimal(tax) + "|"
                + ModernSocketAlgorithms.decimal(discount) + "|";
        return challenge("PRODUCT_Y:" + common + "0", common + ModernSocketAlgorithms.decimal(result));
    }

    private static GeneratedChallenge wsCustomers(String payload, String answer) {
        return challenge("CUSTOMERS:" + payload, answer);
    }

    private static List<String> range(int first, int last) {
        List<String> aliases = new ArrayList<>();
        for (int code = first; code <= last; code++) aliases.add("JNP-" + code);
        return List.copyOf(aliases);
    }

    private static GeneratedChallenge challenge(String payload, String answer) {
        return new GeneratedChallenge(payload, answer);
    }
}
