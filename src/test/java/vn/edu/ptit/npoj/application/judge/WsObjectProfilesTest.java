package vn.edu.ptit.npoj.application.judge;

import static org.assertj.core.api.Assertions.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.ptit.npoj.domain.attempt.Verdict;

class WsObjectProfilesTest {
    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void typedObjectSolutionsMatchThePublishedRulesForManyInputs() {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        for (int seed = 1; seed <= 20; seed++) for (int code = 1431; code <= 1440; code++) {
            var generated = WsObjectProfiles.generate("JNP-" + code, new SplittableRandom(seed));
            var input = json.readTree(generated.payload());
            var answer = json.readTree(generated.expectedAnswer());
            if (code == 1431) {
                double expected = input.get("price").asDouble() * (1 + input.get("taxRate").asDouble() / 100)
                        * (1 - input.get("discount").asDouble() / 100);
                assertThat(answer.get("finalPrice").asDouble()).isCloseTo(expected, org.assertj.core.data.Offset.offset(0.001));
            } else if (code == 1432) {
                int expected = 0;
                for (LocalDate day = date(input, "startDate"); !day.isAfter(date(input, "endDate")); day = day.plusDays(1))
                    if (day.getDayOfWeek().getValue() < 6) expected++;
                assertThat(answer.get("workingDays").asInt()).isEqualTo(expected);
            } else {
                var rows = new ArrayList<JsonNode>(); input.forEach(rows::add);
                List<JsonNode> expected;
                if (code == 1433) expected = rows.stream().sorted(Comparator.comparing(row -> date(row, "startDate"))).toList();
                else {
                    final int exercise = code;
                    expected = rows.stream().filter(row -> switch (exercise) {
                        case 1434 -> row.get("score").asDouble() >= 8 || row.get("score").asDouble() < 5;
                        case 1435 -> {
                            double total = rows.stream().filter(other -> other.get("customerId").equals(row.get("customerId")))
                                    .mapToDouble(other -> other.get("amount").asDouble()).sum();
                            yield rows.stream().allMatch(other -> rows.stream().filter(same -> same.get("customerId").equals(other.get("customerId")))
                                    .mapToDouble(same -> same.get("amount").asDouble()).sum() <= total);
                        }
                        case 1436 -> Set.of("pending", "processing").contains(row.get("status").asString())
                                && java.time.temporal.ChronoUnit.DAYS.between(date(row, "orderDate"), today) > 30;
                        case 1437 -> rows.stream().filter(other -> other.get("subject").equals(row.get("subject")))
                                .noneMatch(other -> other.get("score").asDouble() > row.get("score").asDouble());
                        case 1438 -> row.get("completionPercentage").asDouble() >= 80
                                && java.time.temporal.ChronoUnit.DAYS.between(today, date(row, "dueDate")) >= 0
                                && java.time.temporal.ChronoUnit.DAYS.between(today, date(row, "dueDate")) <= 15;
                        case 1439 -> row.get("totalSpent").asDouble() > 5000 && row.get("purchaseCount").asInt() >= 5;
                        case 1440 -> date(row, "lastTransactionDate").isBefore(today.minusMonths(6));
                        default -> false;
                    }).toList();
                }
                var actual = new ArrayList<JsonNode>(); answer.forEach(actual::add);
                assertThat(actual).as("JNP-%s seed %s", code, seed).containsExactlyElementsOf(expected);
            }
        }
    }

    @Test
    void comparatorAllowsFloatAndEquivalentXmlDateRepresentationsButChecksFieldsAndOrder() {
        assertThat(WsObjectProfiles.compare("{\"finalPrice\":104.5}", "{\"finalPrice\":104.50001}")).isEqualTo(Verdict.ACCEPTED);
        assertThat(WsObjectProfiles.compare("{\"startDate\":\"2026-12-14T00:00:00Z\"}",
                "{\"startDate\":\"2026-12-14T07:00:00+07:00\"}")).isEqualTo(Verdict.ACCEPTED);
        assertThat(WsObjectProfiles.compare("[{\"score\":1},{\"score\":2}]", "[{\"score\":2},{\"score\":1}]")).isEqualTo(Verdict.WRONG_ANSWER);
        assertThat(WsObjectProfiles.compare("{\"score\":1}", "{}")).isEqualTo(Verdict.WRONG_ANSWER);
        assertThat(WsObjectProfiles.compare("[]", "not json")).isEqualTo(Verdict.FORMAT_ERROR);
    }
    private static LocalDate date(JsonNode row, String field) { return OffsetDateTime.parse(row.get(field).asString()).toLocalDate(); }
}
