package vn.edu.ptit.npoj.application.judge;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import vn.edu.ptit.npoj.application.judge.algorithm.NumericAlgorithms;
import vn.edu.ptit.npoj.application.judge.algorithm.TextAlgorithms;

final class ModernSocketAlgorithms {
    private ModernSocketAlgorithms() { }

    static String primePositionChecksum(int[] values) {
        int sum = 0;
        int xor = 0;
        for (int index = 0; index < values.length; index++) {
            if (NumericAlgorithms.isPrime(index + 1)) sum = (sum + values[index]) & 0xffff;
            xor ^= values[index];
        }
        return "primeSum=" + sum + ";xor=" + xor;
    }

    static String validHexPackets(String payload) {
        int valid = 0;
        int payloadBytes = 0;
        for (String packet : payload.split("\\|", -1)) {
            int[] bytes = Arrays.stream(packet.split("-", -1))
                    .mapToInt(value -> Integer.parseInt(value, 16)).toArray();
            if (bytes.length < 2) throw new IllegalArgumentException("Packet is too short");
            int checksum = Arrays.stream(bytes, 0, bytes.length - 1).sum() & 0xff;
            if (checksum == bytes[bytes.length - 1]) {
                valid++;
                payloadBytes += bytes.length - 1;
            }
        }
        return "valid=" + valid + ";payloadBytes=" + payloadBytes;
    }

    static String revenue(List<RevenueRecord> records) {
        Map<String, BigDecimal> byCategory = new TreeMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (RevenueRecord record : records) {
            BigDecimal value = BigDecimal.valueOf(record.amount())
                    .multiply(BigDecimal.valueOf(record.quantity()));
            total = total.add(value);
            byCategory.merge(record.category(), value, BigDecimal::add);
        }
        String category = byCategory.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .map(Map.Entry::getKey).findFirst().orElseThrow();
        return "category=" + category + ";total=" + decimal(total.doubleValue())
                + ";records=" + records.size();
    }

    static String latency(double[] values) {
        if (values.length < 3) throw new IllegalArgumentException("At least three values are required");
        double sum = Arrays.stream(values).sum();
        double trimmedAverage = (sum - Arrays.stream(values).min().orElseThrow()
                - Arrays.stream(values).max().orElseThrow()) / (values.length - 2);
        double average = sum / values.length;
        double stddev = Math.sqrt(Arrays.stream(values)
                .map(value -> (value - average) * (value - average)).sum() / values.length);
        long outliers = Arrays.stream(values).filter(value -> value > trimmedAverage + stddev).count();
        return "trimmedAvg=" + decimal(trimmedAverage) + ";stddev=" + decimal(stddev)
                + ";outliers=" + outliers;
    }

    static String riskyTransactions(String payload) {
        List<String> ids = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (String row : payload.split("\\|\\|", -1)) {
            String[] fields = row.split(" ");
            int risk = Integer.parseInt(fields[2].substring("risk=".length()));
            BigDecimal amount = new BigDecimal(fields[3].substring("amount=".length()));
            if (risk >= 70 || amount.compareTo(BigDecimal.valueOf(5_000)) >= 0) {
                ids.add(fields[0]);
                total = total.add(amount);
            }
        }
        return "count=" + ids.size() + ";ids=" + String.join(",", ids)
                + ";amount=" + decimal(total.doubleValue());
    }

    static String topBigrams(String value) {
        return TextAlgorithms.bigramCounts(value).entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(3)
                .map(entry -> entry.getKey().replace(' ', '_') + "=" + entry.getValue())
                .collect(Collectors.joining("|"));
    }

    static String paidRevenue(String payload) {
        Map<String, BigDecimal> totals = new TreeMap<>();
        for (String row : payload.split("\\|", -1)) {
            String[] fields = row.split(",", -1);
            if (fields.length != 3) throw new IllegalArgumentException("Invalid revenue record");
            if ("PAID".equals(fields[1])) {
                totals.merge(fields[0], new BigDecimal(fields[2]), BigDecimal::add);
            }
        }
        return totals.entrySet().stream()
                .map(entry -> entry.getKey() + "=" + decimal(entry.getValue().doubleValue()))
                .collect(Collectors.joining("|"));
    }

    static String maskAndSortLogs(String payload) {
        Map<String, Integer> severity = Map.of("ERROR", 0, "WARN", 1, "INFO", 2);
        return Arrays.stream(payload.split("\\|\\|", -1))
                .map(TextAlgorithms::maskNetworkLabSensitive)
                .sorted(Comparator.comparingInt(row -> severity.getOrDefault(
                        row.substring(0, row.indexOf(' ')), 3)))
                .collect(Collectors.joining("||"));
    }

    static String invoices(String payload) {
        BigDecimal total = BigDecimal.ZERO;
        int large = 0;
        for (String row : payload.split("\\|", -1)) {
            String[] fields = row.split(":", -1);
            BigDecimal value = new BigDecimal(fields[2])
                    .multiply(BigDecimal.valueOf(Integer.parseInt(fields[1])));
            total = total.add(value);
            if (value.compareTo(BigDecimal.valueOf(500)) >= 0) large++;
        }
        return "total=" + decimal(total.doubleValue()) + ";large=" + large;
    }

    static String classifyScores(String payload) {
        Map<String, List<String>> groups = new LinkedHashMap<>();
        groups.put("PASS", new ArrayList<>());
        groups.put("REVIEW", new ArrayList<>());
        groups.put("FAIL", new ArrayList<>());
        for (String row : payload.split("\\|", -1)) {
            String[] fields = row.split(",", -1);
            int score = Integer.parseInt(fields[2]);
            groups.get(score >= 80 ? "PASS" : score >= 50 ? "REVIEW" : "FAIL").add(fields[0]);
        }
        return groups.entrySet().stream().map(entry -> entry.getKey() + "="
                + String.join(",", entry.getValue())).collect(Collectors.joining(";"));
    }

    static String percentileAndAboveAverage(int[] values) {
        int p90 = NumericAlgorithms.nearestRankPercentile(values, 90);
        double average = Arrays.stream(values).average().orElseThrow();
        long above = Arrays.stream(values).filter(value -> value > average).count();
        return "p90=" + p90 + ";aboveAvg=" + above;
    }

    static String longestIncreasingSegment(int[] values) {
        int bestStart = 0;
        int bestLength = values.length == 0 ? 0 : 1;
        int start = 0;
        for (int index = 1; index < values.length; index++) {
            if (values[index] <= values[index - 1]) start = index;
            int length = index - start + 1;
            if (length > bestLength) {
                bestStart = start;
                bestLength = length;
            }
        }
        int[] segment = Arrays.copyOfRange(values, bestStart, bestStart + bestLength);
        return "segment=" + Arrays.stream(segment).mapToObj(Integer::toString)
                .collect(Collectors.joining(",")) + ";length=" + bestLength
                + ";sum=" + Arrays.stream(segment).sum();
    }

    static String normalizeQuery(String payload) {
        Map<String, String> values = new TreeMap<>();
        for (String item : payload.split("&", -1)) {
            String[] pair = item.split("=", 2);
            values.put(decodeUrl(pair[0]), decodeUrl(pair.length == 2 ? pair[1] : ""));
        }
        return values.entrySet().stream().map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(Collectors.joining(";"));
    }

    static String maskedLogStats(String payload) {
        int errors = 0;
        int infos = 0;
        int warns = 0;
        List<String> masked = new ArrayList<>();
        for (String row : payload.split("\\|\\|", -1)) {
            masked.add(TextAlgorithms.maskNetworkLabSensitive(row));
            if (row.startsWith("ERROR")) errors++;
            else if (row.startsWith("INFO")) infos++;
            else if (row.startsWith("WARN")) warns++;
        }
        return String.join("||", masked) + "##ERROR=" + errors + ";INFO=" + infos + ";WARN=" + warns;
    }

    static String normalizeEmployee(String id, String name, double salary, String hireDate) {
        String normalizedName = Arrays.stream(name.trim().toLowerCase(Locale.ROOT).split(" +"))
                .map(word -> Character.toUpperCase(word.charAt(0)) + word.substring(1))
                .collect(Collectors.joining(" "));
        int year = LocalDate.parse(hireDate).getYear();
        int percent = Integer.toString(year).chars().map(value -> value - '0').sum();
        String date = LocalDate.parse(hireDate).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        return id + "|" + PhaseFourValues.encode(normalizedName) + "|"
                + decimal(salary * (1 + percent / 100.0)) + "|" + date;
    }

    static String decimal(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static String decodeUrl(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    record RevenueRecord(String category, double amount, int quantity) { }
}
