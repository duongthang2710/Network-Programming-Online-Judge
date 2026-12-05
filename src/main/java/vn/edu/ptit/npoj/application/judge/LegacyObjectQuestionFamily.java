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
            case "JNP-917" -> laptop();
            case "JNP-918" -> customer();
            case "JNP-983" -> tcpProduct(983, "Network Laptop", 1234.50, 10);
            case "JNP-1449" -> address();
            case "JNP-937" -> legacyUdpProduct();
            case "JNP-1000" -> book();
            case "JNP-1001" -> normalizedUdpEmployee(
                    "E1001", "Nguyen Van An", 12000, "2020-10-15");
            case "JNP-1002" -> challenge("PRODUCT_X:P1002|SKU1002|SALE2026|0",
                    "P1002|SKU1002|SALE2026|10");
            case "JNP-1341" -> challenge("EMPLOYEE:E1341|Nguyen Van An|1000.00|12|0.00",
                    "E1341|Nguyen Van An|1000.00|12|1210.00");
            case "JNP-1342" -> challenge(
                    "BOOK:B1342|Pride and Prejudice|Jane Austen|1813|345|",
                    "B1342|Pride and Prejudice|Jane Austen|1813|345|JA1317345");
            case "JNP-1343" -> challenge(
                    "BOOK_X:B1343|Adventures of Tom Sawyer|Mark Twain|1884|Fiction|",
                    "B1343|Adventures of Tom Sawyer|Mark Twain|1884|Fiction|Mn8474");
            case "JNP-1344" -> challenge("RMI_STUDENT:S1344|nGUYEN vAN tUAN|2022|",
                    "S1344|Nguyen Van Tuan|2022|B22TUAN_NV");
            case "JNP-1345" -> challenge("EVENT:V1345|Charity Run|2024-05-12|1200|",
                    "V1345|Charity Run|2024-05-12|1200|LCN1205");
            case "JNP-1346" -> challenge("RMI_ORDER:O1346|C123456|2023-10-05|Express|",
                    "O1346|C123456|2023-10-05|Express|EX4560510");
            case "JNP-1347" -> challenge("RMI_TICKET:T1347|Charity Concert|15/06/2024|",
                    "T1347|Charity Concert|15/06/2024|CT061593");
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

    private static GeneratedChallenge laptop() {
        String common = "917|" + PhaseFourValues.encode("L917") + "|";
        return challenge(ObjectPayloads.LAPTOP + common + PhaseFourValues.encode("T520 thinkpad lenovo")
                        + "|1899",
                common + PhaseFourValues.encode("lenovo thinkpad T520") + "|9981");
    }

    private static GeneratedChallenge customer() {
        String common = "918|" + PhaseFourValues.encode("C918") + "|";
        return challenge(ObjectPayloads.CUSTOMER + common
                        + PhaseFourValues.encode("nguyen van hai duong") + "|"
                        + PhaseFourValues.encode("10-11-2012") + "|" + PhaseFourValues.encode(""),
                common + PhaseFourValues.encode("DUONG, Nguyen Van Hai") + "|"
                        + PhaseFourValues.encode("11/10/2012") + "|"
                        + PhaseFourValues.encode("nvhduong"));
    }

    private static GeneratedChallenge address() {
        String common = "1449|" + PhaseFourValues.encode("A1449") + "|";
        return challenge(ObjectPayloads.ADDRESS + common
                        + PhaseFourValues.encode("125 NGUYEN van cu#48   tran THI MINH") + "|"
                        + PhaseFourValues.encode("Ha Noi") + "|" + PhaseFourValues.encode("0931?-5"),
                common + PhaseFourValues.encode("125 Nguyen Van Cu48 Tran Thi Minh") + "|"
                        + PhaseFourValues.encode("Ha Noi") + "|" + PhaseFourValues.encode("0931-5"));
    }

    private static GeneratedChallenge legacyUdpProduct() {
        String common = "P937|" + PhaseFourValues.encode("U937") + "|";
        return challenge(ObjectPayloads.UDP_PRODUCT + common
                        + PhaseFourValues.encode("T520 thinkpad lenovo") + "|1899",
                common + PhaseFourValues.encode("lenovo thinkpad T520") + "|9981");
    }

    private static GeneratedChallenge book() {
        String common = "B1000|";
        return challenge(ObjectPayloads.BOOK + common
                        + PhaseFourValues.encode("network programming fundamentals") + "|"
                        + PhaseFourValues.encode("nguyen van an") + "|"
                        + PhaseFourValues.encode("9783161484100") + "|"
                        + PhaseFourValues.encode("2025-11-07"),
                common + PhaseFourValues.encode("Network Programming Fundamentals") + "|"
                        + PhaseFourValues.encode("AN, Nguyen Van") + "|"
                        + PhaseFourValues.encode("978-3-16-148410-0") + "|"
                        + PhaseFourValues.encode("11/2025"));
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

    private static GeneratedChallenge normalizedUdpEmployee(
            String id, String name, double salary, String date
    ) {
        String payload = id + "|" + PhaseFourValues.encode(name) + "|"
                + ModernSocketAlgorithms.decimal(salary) + "|" + date;
        return challenge(payload, ModernSocketAlgorithms.normalizeEmployee(id, name, salary, date));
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
