package vn.edu.ptit.npoj.application.judge;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;

/** Typed WS objects matching the PTIT SOAP contract, independent of generated Java packages. */
public final class WsObjectProfiles {
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private WsObjectProfiles() { }

    public static GeneratedChallenge generate(String alias, SplittableRandom random) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        if (alias.equals("JNP-1431")) {
            var data = JSON.createObjectNode().put("price", random.nextInt(10, 1000))
                    .put("taxRate", random.nextInt(1, 16)).put("discount", random.nextInt(1, 31)).put("finalPrice", 0);
            var answer = data.deepCopy();
            float price = (float) data.get("price").asDouble();
            answer.put("finalPrice", price * (1 + (float) data.get("taxRate").asDouble() / 100)
                    * (1 - (float) data.get("discount").asDouble() / 100));
            return challenge(data, answer);
        }
        if (alias.equals("JNP-1432")) {
            LocalDate start = today.minusDays(random.nextInt(20, 90));
            LocalDate end = start.plusDays(random.nextInt(5, 20));
            int days = (int) start.datesUntil(end.plusDays(1)).filter(date ->
                    date.getDayOfWeek() != DayOfWeek.SATURDAY && date.getDayOfWeek() != DayOfWeek.SUNDAY).count();
            var data = JSON.createObjectNode().put("startDate", date(start)).put("endDate", date(end)).put("workingDays", 0);
            return challenge(data, data.deepCopy().put("workingDays", days));
        }
        var data = JSON.createArrayNode();
        for (int i = 0; i < 8; i++) {
            ObjectNode row = JSON.createObjectNode();
            String id = "ID" + random.nextInt(1000, 9999) + "-" + i;
            switch (alias) {
                case "JNP-1433" -> row.put("name", "Employee " + id)
                        .put("startDate", date(today.minusDays(random.nextInt(1, 5) * 365L)));
                case "JNP-1434" -> row.put("name", "Student " + id).put("score", random.nextInt(0, 101) / 10.0);
                case "JNP-1435" -> row.put("customerId", "C" + (i % 3)).put("amount", random.nextInt(10, 3000))
                        .put("status", new String[]{"completed", "pending", "canceled"}[random.nextInt(3)]);
                case "JNP-1436" -> row.put("orderId", id).put("customerId", "C" + i)
                        .put("orderDate", date(today.minusDays(new int[]{5, 12, 25, 35, 45, 60, 79}[random.nextInt(7)])))
                        .put("status", new String[]{"pending", "processing", "completed"}[random.nextInt(3)]);
                case "JNP-1437" -> row.put("studentId", id).put("name", "Student " + id)
                        .put("subject", "Subject " + (i % 3)).put("score", random.nextInt(0, 101) / 10.0);
                case "JNP-1438" -> row.put("projectId", id).put("projectName", "Project " + id)
                        .put("completionPercentage", random.nextInt(60, 101))
                        .put("dueDate", date(today.plusDays(new int[]{-10, -3, 2, 7, 14, 18, 25, 30}[random.nextInt(8)])));
                case "JNP-1439" -> row.put("customerId", id).put("location", "Location " + i)
                        .put("purchaseCount", random.nextInt(1, 12)).put("totalSpent", random.nextInt(1000, 10001));
                case "JNP-1440" -> row.put("customerId", id)
                        .put("lastTransactionDate", date(today.minusMonths(random.nextInt(2, 12)).minusDays(2)));
                default -> throw new IllegalArgumentException("Unknown WS object alias " + alias);
            }
            data.add(row);
        }
        List<JsonNode> rows = new ArrayList<>(); data.forEach(rows::add);
        Map<String, Double> best = new LinkedHashMap<>();
        if (alias.equals("JNP-1435")) rows.forEach(row -> best.merge(row.get("customerId").asString(),
                row.get("amount").asDouble(), Double::sum));
        if (alias.equals("JNP-1437")) rows.forEach(row -> best.merge(row.get("subject").asString(),
                row.get("score").asDouble(), Math::max));
        if (alias.equals("JNP-1433")) rows.sort(Comparator.comparing(row -> row.get("startDate").asString()));
        ArrayNode answer = JSON.createArrayNode();
        for (var row : rows) {
            boolean keep = switch (alias) {
                case "JNP-1433" -> true;
                case "JNP-1434" -> row.get("score").asDouble() >= 8 || row.get("score").asDouble() < 5;
                case "JNP-1435" -> best.get(row.get("customerId").asString()).equals(Collections.max(best.values()));
                case "JNP-1436" -> !row.get("status").asString().equals("completed")
                        && day(row, "orderDate").isBefore(today.minusDays(30));
                case "JNP-1437" -> row.get("score").asDouble() == best.get(row.get("subject").asString());
                case "JNP-1438" -> row.get("completionPercentage").asDouble() >= 80
                        && !day(row, "dueDate").isBefore(today) && !day(row, "dueDate").isAfter(today.plusDays(15));
                case "JNP-1439" -> row.get("totalSpent").asDouble() > 5000 && row.get("purchaseCount").asInt() >= 5;
                case "JNP-1440" -> day(row, "lastTransactionDate").isBefore(today.minusMonths(6));
                default -> false;
            };
            if (keep) answer.add(row);
        }
        return challenge(data, answer);
    }

    private static GeneratedChallenge challenge(JsonNode data, JsonNode answer) {
        return new GeneratedChallenge(JSON.writeValueAsString(data), JSON.writeValueAsString(answer));
    }
    private static String date(LocalDate date) { return date + "T00:00:00Z"; }
    private static LocalDate day(JsonNode row, String field) { return LocalDate.parse(row.get(field).asString().substring(0, 10)); }

    public static Verdict compare(String expected, String submitted) {
        try {
            JsonNode value = JSON.readTree(submitted);
            if (value == null || (!value.isArray() && !value.isObject())) return Verdict.FORMAT_ERROR;
            return equal(JSON.readTree(expected), value) ? Verdict.ACCEPTED : Verdict.WRONG_ANSWER;
        } catch (RuntimeException exception) { return Verdict.FORMAT_ERROR; }
    }

    private static boolean equal(JsonNode left, JsonNode right) {
        if (right == null) return false;
        if (left.isNumber() && right.isNumber()) {
            double value = right.asDouble();
            return Double.isFinite(value) && Math.abs(left.asDouble() - value) <= Math.max(0.0001, Math.abs(left.asDouble()) * 0.000001);
        }
        if (left.isObject()) {
            if (!right.isObject() || left.size() != right.size()) return false;
            for (var property : left.properties()) if (!equal(property.getValue(), right.get(property.getKey()))) return false;
            return true;
        }
        if (left.isArray()) {
            if (!right.isArray() || left.size() != right.size()) return false;
            for (int i = 0; i < left.size(); i++) if (!equal(left.get(i), right.get(i))) return false;
            return true;
        }
        if (left.isTextual() && left.asString().matches("\\d{4}-\\d{2}-\\d{2}T.*")) {
            try { return java.time.OffsetDateTime.parse(left.asString()).toInstant()
                    .equals(java.time.OffsetDateTime.parse(right.asString()).toInstant()); }
            catch (RuntimeException exception) { return false; }
        }
        return left.equals(right);
    }
}
