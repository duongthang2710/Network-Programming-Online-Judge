package vn.edu.ptit.npoj.application.judge;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.function.LongFunction;
import java.util.stream.Collectors;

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
        return seed -> randomChallenge(alias, new SplittableRandom(seed));
    }

    private static GeneratedChallenge randomChallenge(String alias, SplittableRandom random) {
        return switch (alias) {
            case "JNP-917" -> laptop(random, false);
            case "JNP-918" -> customer(random);
            case "JNP-983" -> tcpProduct(random);
            case "JNP-1449" -> address(random);
            case "JNP-937" -> laptop(random, true);
            case "JNP-1000" -> book(random);
            case "JNP-1001" -> employee(random);
            case "JNP-1002" -> productX(random);
            case "JNP-1341" -> rmiEmployee(random);
            case "JNP-1342" -> rmiBook(random);
            case "JNP-1343" -> rmiBookX(random);
            case "JNP-1344" -> rmiStudent(random);
            case "JNP-1345" -> rmiEvent(random);
            case "JNP-1346" -> rmiOrder(random);
            case "JNP-1347" -> rmiTicket(random);
            case "JNP-1431" -> wsProduct(random);
            case "JNP-1432" -> varyIdentity(wsProduct("Employee working days", 7, 0, 0, 5), random);
            case "JNP-1433" -> varyIdentity(wsCustomers("E01|8|7000", "E01|8|7000"), random);
            case "JNP-1434" -> varyIdentity(wsCustomers("S01|9|8.5\u001eS02|3|4.0", "S01|9|8.5\u001eS02|3|4"), random);
            case "JNP-1435" -> varyIdentity(wsCustomers("C01|5|9000\u001eC02|2|1200", "C01|5|9000"), random);
            case "JNP-1436" -> varyIdentity(wsCustomers("O01|40|1\u001eO02|10|1", "O01|40|1"), random);
            case "JNP-1437" -> varyIdentity(wsCustomers("S01|9|9.5\u001eS02|7|8.0", "S01|9|9.5"), random);
            case "JNP-1438" -> varyIdentity(wsCustomers("P01|90|10\u001eP02|60|8", "P01|90|10"), random);
            case "JNP-1439" -> varyIdentity(wsCustomers("C01|7|6500\u001eC02|3|8000", "C01|7|6500"), random);
            case "JNP-1440" -> varyIdentity(
                    wsCustomers("C01|8|190\u001eC02|4|20", "C01|8|190"), random);
            default -> throw new IllegalArgumentException("Unsupported legacy object alias " + alias);
        };
    }

    private static GeneratedChallenge varyIdentity(
            GeneratedChallenge challenge, SplittableRandom random
    ) {
        String payload = challenge.payload();
        int firstPipe = payload.indexOf('|');
        if (firstPipe < 0) return challenge;
        int colon = payload.indexOf(':');
        int start = colon >= 0 && colon < firstPipe ? colon + 1 : 0;
        String original = payload.substring(start, firstPipe);
        String replacement;
        if (original.matches("\\d+")) {
            replacement = Integer.toString(Integer.parseInt(original) + random.nextInt(1, 10_000));
        } else {
            replacement = original + "_" + Integer.toString(random.nextInt(1_000, 10_000), 36);
        }
        String variedPayload = payload.substring(0, start) + replacement + payload.substring(firstPipe);
        String variedAnswer = challenge.expectedAnswer().replace(original, replacement);
        return challenge(variedPayload, variedAnswer);
    }

    private static GeneratedChallenge tcpStudent(int id, String code, float gpa, String letter) {
        String common = id + "|" + PhaseFourValues.encode(code) + "|"
                + ModernSocketAlgorithms.decimal(gpa) + "|";
        return challenge(ObjectPayloads.STUDENT + common, common + letter);
    }

    private static GeneratedChallenge laptop(SplittableRandom random, boolean udp) {
        String[] names = {"lenovo thinkpad t520", "asus vivobook s14", "dell latitude e7450",
                "acer travelmate p2", "hp elitebook 840"};
        String correctName = names[random.nextInt(names.length)];
        String[] parts = correctName.split(" ");
        String first = parts[0]; parts[0] = parts[parts.length - 1]; parts[parts.length - 1] = first;
        String damagedName = String.join(" ", parts);
        int quantity = random.nextInt(100, 1_000) * 10 + random.nextInt(1, 10);
        int damagedQuantity = Integer.parseInt(new StringBuilder(Integer.toString(quantity)).reverse().toString());
        String id = udp ? "P" + random.nextInt(1_000, 10_000) : Integer.toString(random.nextInt(1_000, 10_000));
        String code = (udp ? "U" : "L") + random.nextInt(1_000, 10_000);
        String common = id + "|" + PhaseFourValues.encode(code) + "|";
        String prefix = udp ? ObjectPayloads.UDP_PRODUCT : ObjectPayloads.LAPTOP;
        return challenge(prefix + common + PhaseFourValues.encode(damagedName) + "|" + damagedQuantity,
                common + PhaseFourValues.encode(correctName) + "|" + quantity);
    }

    private static GeneratedChallenge customer(SplittableRandom random) {
        String[] families = {"nguyen", "tran", "le", "pham", "hoang"};
        String[] middles = {"van", "thi", "minh", "quang", "gia"};
        String[] given = {"an", "binh", "duong", "ha", "linh"};
        String family = families[random.nextInt(families.length)];
        String middle = middles[random.nextInt(middles.length)];
        String firstName = given[random.nextInt(given.length)];
        String name = family + " " + middle + " " + firstName;
        int month = random.nextInt(1, 13), day = random.nextInt(1, 29), year = random.nextInt(1985, 2010);
        String sourceDate = String.format(Locale.ROOT, "%02d-%02d-%04d", month, day, year);
        String targetDate = String.format(Locale.ROOT, "%02d/%02d/%04d", day, month, year);
        String formattedName = firstName.toUpperCase(Locale.ROOT) + ", "
                + capitalize(family) + " " + capitalize(middle);
        String userName = "" + family.charAt(0) + middle.charAt(0) + firstName;
        String common = random.nextInt(1_000, 10_000) + "|"
                + PhaseFourValues.encode("C" + random.nextInt(1_000, 10_000)) + "|";
        return challenge(ObjectPayloads.CUSTOMER + common + PhaseFourValues.encode(name) + "|"
                        + PhaseFourValues.encode(sourceDate) + "|" + PhaseFourValues.encode(""),
                common + PhaseFourValues.encode(formattedName) + "|"
                        + PhaseFourValues.encode(targetDate) + "|" + PhaseFourValues.encode(userName));
    }

    private static GeneratedChallenge address(SplittableRandom random) {
        int number = random.nextInt(1, 500);
        String street = new String[] {"NGUYEN van cu", "tran   THI MINH", "LE loi", "pham VAN dong"}
                [random.nextInt(4)];
        String rawAddress = number + " " + street + "#" + random.nextInt(1, 100) + "   ngo NHO";
        String cleanAddress = titleCase(rawAddress.replaceAll("[^\\p{L}\\p{N} ]", "")
                .replaceAll(" +", " ").trim());
        String postal = String.format(Locale.ROOT, "%04d?-%d", random.nextInt(10_000), random.nextInt(10));
        String common = random.nextInt(1_000, 10_000) + "|"
                + PhaseFourValues.encode("A" + random.nextInt(1_000, 10_000)) + "|";
        return challenge(ObjectPayloads.ADDRESS + common
                        + PhaseFourValues.encode(rawAddress) + "|" + PhaseFourValues.encode("Ha Noi") + "|"
                        + PhaseFourValues.encode(postal),
                common + PhaseFourValues.encode(cleanAddress) + "|" + PhaseFourValues.encode("Ha Noi") + "|"
                        + PhaseFourValues.encode(postal.replace("?", "")));
    }

    private static GeneratedChallenge book(SplittableRandom random) {
        String[] titleWords = {"network", "programming", "distributed", "systems", "fundamentals"};
        String title = titleWords[random.nextInt(titleWords.length)] + " "
                + titleWords[random.nextInt(titleWords.length)] + " "
                + titleWords[random.nextInt(titleWords.length)];
        String[] authors = {"nguyen van an", "tran minh binh", "le quang huy", "pham gia linh"};
        String author = authors[random.nextInt(authors.length)];
        String[] authorParts = author.split(" ");
        String normalizedAuthor = authorParts[authorParts.length - 1].toUpperCase(Locale.ROOT) + ", "
                + Arrays.stream(authorParts, 0, authorParts.length - 1)
                .map(LegacyObjectQuestionFamily::capitalize).collect(Collectors.joining(" "));
        String isbn = String.format(Locale.ROOT, "%013d", random.nextLong(1_000_000_000_000L, 10_000_000_000_000L));
        String formattedIsbn = isbn.substring(0, 3) + "-" + isbn.substring(3, 4) + "-"
                + isbn.substring(4, 6) + "-" + isbn.substring(6, 12) + "-" + isbn.substring(12);
        int year = random.nextInt(1995, 2027), month = random.nextInt(1, 13), day = random.nextInt(1, 29);
        String sourceDate = String.format(Locale.ROOT, "%04d-%02d-%02d", year, month, day);
        String common = "B" + random.nextInt(1_000, 10_000) + "|";
        return challenge(ObjectPayloads.BOOK + common
                        + PhaseFourValues.encode(title) + "|" + PhaseFourValues.encode(author) + "|"
                        + PhaseFourValues.encode(isbn) + "|" + PhaseFourValues.encode(sourceDate),
                common + PhaseFourValues.encode(titleCase(title)) + "|"
                        + PhaseFourValues.encode(normalizedAuthor) + "|"
                        + PhaseFourValues.encode(formattedIsbn) + "|"
                        + PhaseFourValues.encode(String.format(Locale.ROOT, "%02d/%04d", month, year)));
    }

    private static GeneratedChallenge tcpProduct(SplittableRandom random) {
        double price = random.nextLong(10_000, 1_000_000) / 100.0;
        int discount = Long.toString((long) price).chars().map(value -> value - '0').sum();
        String common = random.nextInt(1_000, 10_000) + "|"
                + PhaseFourValues.encode("Product " + random.nextInt(100, 1_000)) + "|"
                + ModernSocketAlgorithms.decimal(price) + "|";
        return challenge(common + "0", common + discount);
    }

    private static GeneratedChallenge employee(SplittableRandom random) {
        String[] names = {"nguyen van an", "tran thi binh", "le quang huy", "pham gia linh"};
        String name = names[random.nextInt(names.length)];
        double salary = random.nextLong(500_000, 5_000_000) / 100.0;
        String date = String.format(Locale.ROOT, "%04d-%02d-%02d", random.nextInt(2010, 2026),
                random.nextInt(1, 13), random.nextInt(1, 29));
        return normalizedUdpEmployee("E" + random.nextInt(1_000, 10_000), name, salary, date);
    }

    private static GeneratedChallenge productX(SplittableRandom random) {
        String discountCode = "SALE" + random.nextInt(100_000, 1_000_000);
        int discount = discountCode.chars().filter(Character::isDigit).map(value -> value - '0').sum();
        String common = "P" + random.nextInt(1_000, 10_000) + "|SKU"
                + random.nextInt(100, 1_000) + "|" + discountCode + "|";
        return challenge("PRODUCT_X:" + common + "0", common + discount);
    }

    private static GeneratedChallenge rmiEmployee(SplittableRandom random) {
        double salary = random.nextLong(50_000, 500_000) / 100.0;
        int years = random.nextInt(1, 40);
        int digitSum = Integer.toString(years).chars().map(value -> value - '0').sum();
        int divisors = 0;
        for (int candidate = 1; candidate <= years; candidate++) if (years % candidate == 0) divisors++;
        double result = salary * (1 + (years + digitSum + divisors) / 100.0);
        String common = "E" + random.nextInt(1_000, 10_000) + "|" + randomPerson(random) + "|"
                + ModernSocketAlgorithms.decimal(salary) + "|" + years + "|";
        return challenge("EMPLOYEE:" + common + "0.00", common + ModernSocketAlgorithms.decimal(result));
    }

    private static GeneratedChallenge rmiBook(SplittableRandom random) {
        String title = randomTitle(random);
        String author = randomAuthor(random);
        int year = random.nextInt(1750, 2026), pages = random.nextInt(50, 1_000);
        String initials = Arrays.stream(author.split(" ")).map(value -> value.substring(0, 1))
                .collect(Collectors.joining());
        long letters = title.chars().filter(Character::isLetter).count();
        String code = initials + String.format(Locale.ROOT, "%02d", year % 100) + letters
                + String.format(Locale.ROOT, "%03d", pages);
        String common = "B" + random.nextInt(1_000, 10_000) + "|" + title + "|" + author + "|"
                + year + "|" + pages + "|";
        return challenge("BOOK:" + common, common + code);
    }

    private static GeneratedChallenge rmiBookX(SplittableRandom random) {
        String title = randomTitle(random), author = randomPerson(random);
        String[] genres = {"Fiction", "History", "Science", "Technology", "Mystery"};
        String genre = genres[random.nextInt(genres.length)];
        int year = random.nextInt(1750, 2026);
        String compactAuthor = author.replace(" ", "");
        String code = "" + compactAuthor.charAt(0) + compactAuthor.charAt(compactAuthor.length() - 1)
                + String.format(Locale.ROOT, "%02d", year % 100)
                + genre.chars().filter(Character::isLetter).count() + title.length() % 10;
        String common = "BX" + random.nextInt(1_000, 10_000) + "|" + title + "|" + author + "|"
                + year + "|" + genre + "|";
        return challenge("BOOK_X:" + common, common + code);
    }

    private static GeneratedChallenge rmiStudent(SplittableRandom random) {
        String normalized = randomPerson(random);
        String source = random.nextBoolean() ? normalized.toUpperCase(Locale.ROOT)
                : normalized.toLowerCase(Locale.ROOT);
        String[] parts = normalized.split(" ");
        int year = random.nextInt(2015, 2027);
        String prefixes = Arrays.stream(parts, 0, parts.length - 1).map(value -> value.substring(0, 1))
                .collect(Collectors.joining());
        String code = "B" + String.format(Locale.ROOT, "%02d", year % 100)
                + parts[parts.length - 1].toUpperCase(Locale.ROOT) + "_" + prefixes.toUpperCase(Locale.ROOT);
        String id = "S" + random.nextInt(1_000, 10_000);
        return challenge("RMI_STUDENT:" + id + "|" + source + "|" + year + "|",
                id + "|" + normalized + "|" + year + "|" + code);
    }

    private static GeneratedChallenge rmiEvent(SplittableRandom random) {
        String[] names = {"Charity Run", "Music Festival", "Science Fair", "Book Exhibition"};
        String name = names[random.nextInt(names.length)];
        int year = random.nextInt(2020, 2027), month = random.nextInt(1, 13), day = random.nextInt(1, 29);
        int attendance = random.nextInt(100, 1_500);
        char size = attendance >= 1_000 ? 'L' : attendance >= 500 ? 'M' : 'S';
        String compact = name.replace(" ", "");
        String code = "" + size + Character.toUpperCase(compact.charAt(0))
                + Character.toUpperCase(compact.charAt(compact.length() - 1))
                + String.format(Locale.ROOT, "%02d%02d", day, month);
        String date = String.format(Locale.ROOT, "%04d-%02d-%02d", year, month, day);
        String common = "V" + random.nextInt(1_000, 10_000) + "|" + name + "|" + date + "|"
                + attendance + "|";
        return challenge("EVENT:" + common, common + code);
    }

    private static GeneratedChallenge rmiOrder(SplittableRandom random) {
        String[] shippingTypes = {"Express", "Standard", "Priority", "Economy"};
        String shipping = shippingTypes[random.nextInt(shippingTypes.length)];
        String customerCode = "C" + random.nextInt(100_000, 1_000_000);
        int year = random.nextInt(2020, 2027), month = random.nextInt(1, 13), day = random.nextInt(1, 29);
        String date = String.format(Locale.ROOT, "%04d-%02d-%02d", year, month, day);
        String code = shipping.substring(0, 2).toUpperCase(Locale.ROOT)
                + customerCode.substring(customerCode.length() - 3)
                + String.format(Locale.ROOT, "%02d%02d", day, month);
        String common = "O" + random.nextInt(1_000, 10_000) + "|" + customerCode + "|" + date + "|"
                + shipping + "|";
        return challenge("RMI_ORDER:" + common, common + code);
    }

    private static GeneratedChallenge rmiTicket(SplittableRandom random) {
        String[] names = {"Charity Concert", "Technology Summit", "Summer Festival", "Art Exhibition"};
        String name = names[random.nextInt(names.length)];
        int year = random.nextInt(2020, 2027), month = random.nextInt(1, 13), day = random.nextInt(1, 29);
        String date = String.format(Locale.ROOT, "%02d/%02d/%04d", day, month, year);
        boolean[] used = new boolean[10];
        date.chars().filter(Character::isDigit).forEach(value -> used[value - '0'] = true);
        int smallest = 0, largest = 9;
        while (smallest < 10 && used[smallest]) smallest++;
        while (largest >= 0 && used[largest]) largest--;
        String compact = name.replace(" ", "");
        String code = "" + Character.toUpperCase(compact.charAt(0))
                + Character.toUpperCase(compact.charAt(compact.length() - 1))
                + String.format(Locale.ROOT, "%02d%02d", month, day) + largest + smallest;
        String common = "T" + random.nextInt(1_000, 10_000) + "|" + name + "|" + date + "|";
        return challenge("RMI_TICKET:" + common, common + code);
    }

    private static GeneratedChallenge wsProduct(SplittableRandom random) {
        double price = random.nextLong(1_000, 100_000) / 100.0;
        double tax = random.nextInt(1, 21), discount = random.nextInt(1, 31);
        double result = price * (1 + tax / 100.0) * (1 - discount / 100.0);
        return wsProduct("Product " + random.nextInt(100, 1_000), price, tax, discount, result);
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
        String common = name + "|" + soapDecimal(price) + "|" + soapDecimal(tax) + "|"
                + soapDecimal(discount) + "|";
        return challenge("PRODUCT_Y:" + common + "0", common + soapDecimal(result));
    }

    private static GeneratedChallenge wsCustomers(String payload, String answer) {
        return challenge("CUSTOMERS:" + payload, answer);
    }

    private static String randomPerson(SplittableRandom random) {
        String[] families = {"Nguyen", "Tran", "Le", "Pham", "Hoang"};
        String[] middles = {"Van", "Thi", "Minh", "Quang", "Gia"};
        String[] names = {"An", "Binh", "Duong", "Ha", "Linh"};
        return families[random.nextInt(families.length)] + " "
                + middles[random.nextInt(middles.length)] + " "
                + names[random.nextInt(names.length)];
    }

    private static String randomAuthor(SplittableRandom random) {
        String[] firstNames = {"Jane", "Mark", "George", "Virginia", "Charles"};
        String[] lastNames = {"Austen", "Twain", "Orwell", "Woolf", "Dickens"};
        return firstNames[random.nextInt(firstNames.length)] + " "
                + lastNames[random.nextInt(lastNames.length)];
    }

    private static String randomTitle(SplittableRandom random) {
        String[] values = {"Network Programming", "Distributed Systems", "Data Structures",
                "Modern Java", "Computer Networks", "Applied Algorithms"};
        return values[random.nextInt(values.length)];
    }

    private static String titleCase(String value) {
        return Arrays.stream(value.trim().toLowerCase(Locale.ROOT).split(" +"))
                .map(LegacyObjectQuestionFamily::capitalize).collect(Collectors.joining(" "));
    }

    private static String capitalize(String value) {
        return Character.toUpperCase(value.charAt(0)) + value.substring(1).toLowerCase(Locale.ROOT);
    }

    private static String soapDecimal(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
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
