package vn.edu.ptit.npoj.application.judge;

import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.function.LongFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.judge.algorithm.CryptoAlgorithms;
import vn.edu.ptit.npoj.application.judge.algorithm.GraphAlgorithms;
import vn.edu.ptit.npoj.application.judge.algorithm.NumericAlgorithms;
import vn.edu.ptit.npoj.application.judge.algorithm.TextAlgorithms;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.AnswerComparators;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class ModernRestAdvancedQuestionFamily implements QuestionHandlerFamily {
    @Override public String name() { return "modern-rest-advanced"; }

    @Override
    public Collection<QuestionHandler> handlers() {
        return List.of(
                handler("Q2141", ProtocolType.REST_DATA, ModernRestAdvancedQuestionFamily::q2141),
                handler("Q2142", ProtocolType.REST_DATA, ModernRestAdvancedQuestionFamily::q2142),
                handler("Q2143", ProtocolType.REST_DATA, ModernRestAdvancedQuestionFamily::q2143),
                handler("Q2144", ProtocolType.REST_DATA, ModernRestAdvancedQuestionFamily::q2144),
                handler("Q2151", ProtocolType.REST_CHARACTER, ModernRestAdvancedQuestionFamily::q2151),
                handler("Q2152", ProtocolType.REST_CHARACTER, ModernRestAdvancedQuestionFamily::q2152),
                handler("Q2153", ProtocolType.REST_CHARACTER, ModernRestAdvancedQuestionFamily::q2153),
                handler("Q2154", ProtocolType.REST_CHARACTER, ModernRestAdvancedQuestionFamily::q2154),
                handler("Q2161", ProtocolType.REST_OBJECT, ModernRestAdvancedQuestionFamily::q2161),
                handler("Q2162", ProtocolType.REST_OBJECT, ModernRestAdvancedQuestionFamily::q2162),
                handler("Q2163", ProtocolType.REST_OBJECT, ModernRestAdvancedQuestionFamily::q2163),
                handler("Q2164", ProtocolType.REST_OBJECT, ModernRestAdvancedQuestionFamily::q2164),
                handler("Q2171", ProtocolType.REST_METHOD, ModernRestAdvancedQuestionFamily::q2171),
                handler("Q2172", ProtocolType.REST_METHOD, ModernRestAdvancedQuestionFamily::q2172),
                handler("Q2173", ProtocolType.REST_METHOD, ModernRestAdvancedQuestionFamily::q2173),
                handler("Q2174", ProtocolType.REST_METHOD, ModernRestAdvancedQuestionFamily::q2174),
                handler("Q2181", ProtocolType.REST_HEADER, ModernRestAdvancedQuestionFamily::q2181),
                studentHmacHandler(),
                handler("Q2183", ProtocolType.REST_HEADER, ModernRestAdvancedQuestionFamily::q2183),
                handler("Q2184", ProtocolType.REST_HEADER, ModernRestAdvancedQuestionFamily::q2184),
                handler("Q2191", ProtocolType.REST_PATH, ModernRestAdvancedQuestionFamily::q2191),
                handler("Q2192", ProtocolType.REST_PATH, ModernRestAdvancedQuestionFamily::q2192),
                handler("Q2193", ProtocolType.REST_PATH, ModernRestAdvancedQuestionFamily::q2193),
                handler("Q2194", ProtocolType.REST_PATH, ModernRestAdvancedQuestionFamily::q2194)
        );
    }

    private static QuestionHandler handler(
            String alias, ProtocolType protocol, LongFunction<GeneratedChallenge> generator
    ) {
        return new DeclarativeQuestionHandler(alias, protocol, generator, AnswerComparators.exactText());
    }

    private static GeneratedChallenge q2141(long seed) {
        var random = new SplittableRandom(seed);
        int[] values = ints(random, random.nextInt(8, 15), 0, 100);
        int window = random.nextInt(2, Math.min(5, values.length) + 1);
        String answer = NumericAlgorithms.slidingMedians(values, window).stream()
                .map(value -> value.setScale(2, RoundingMode.UNNECESSARY).toPlainString())
                .collect(Collectors.joining(","));
        return jsonChallenge("{\"values\":" + intArray(values) + ",\"windowSize\":" + window + "}", answer);
    }

    private static GeneratedChallenge q2142(long seed) {
        var random = new SplittableRandom(seed);
        List<String> pool = IntStream.range(0, 7).mapToObj(index -> "TX-" + random.nextInt(1000, 9999)).toList();
        List<String> codes = IntStream.range(0, 18).mapToObj(index -> pool.get(random.nextInt(pool.size()))).toList();
        int limit = random.nextInt(2, 5);
        Map<String, Long> frequencies = codes.stream().collect(Collectors.groupingBy(value -> value, Collectors.counting()));
        String answer = frequencies.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(limit).map(entry -> entry.getKey() + "=" + entry.getValue()).collect(Collectors.joining("|"));
        return jsonChallenge("{\"codes\":" + strings(codes) + ",\"k\":" + limit + "}", answer);
    }

    private static GeneratedChallenge q2143(long seed) {
        var random = new SplittableRandom(seed);
        int[] values = ints(random, random.nextInt(9, 16), -20, 41);
        int limit = random.nextInt(2, 7);
        long best = Long.MIN_VALUE;
        for (int start = 0; start < values.length; start++) {
            long sum = 0;
            for (int end = start; end < Math.min(values.length, start + limit); end++) {
                sum += values[end];
                best = Math.max(best, sum);
            }
        }
        return jsonChallenge("{\"values\":" + intArray(values) + ",\"k\":" + limit + "}", Long.toString(best));
    }

    private static GeneratedChallenge q2144(long seed) {
        var random = new SplittableRandom(seed);
        int[] values = ints(random, random.nextInt(8, 16), 0, 100);
        return jsonChallenge("{\"values\":" + intArray(values) + "}",
                Integer.toString(NumericAlgorithms.longestIncreasingSubsequenceLength(values)));
    }

    private static GeneratedChallenge q2151(long seed) {
        var random = new SplittableRandom(seed);
        List<String> words = randomWords(random, 9);
        String pattern = words.get(random.nextInt(words.size()));
        String text = String.join(" ", words);
        return jsonChallenge("{\"text\":\"" + text + "\",\"pattern\":\"" + pattern + "\"}",
                Integer.toString(TextAlgorithms.kmpOccurrences(text, pattern).getFirst()));
    }

    private static GeneratedChallenge q2152(long seed) {
        var random = new SplittableRandom(seed);
        List<String> roots = List.of("ate", "tab", "arc", "evil");
        List<String> words = new ArrayList<>();
        for (int index = 0; index < 10; index++) words.add(shuffle(roots.get(random.nextInt(roots.size())), random));
        String answer = TextAlgorithms.groupAnagrams(words).stream()
                .map(group -> String.join(",", group)).collect(Collectors.joining("|"));
        return jsonChallenge("{\"words\":" + strings(words) + "}", answer);
    }

    private static GeneratedChallenge q2153(long seed) {
        var random = new SplittableRandom(seed);
        String source = token(random, random.nextInt(5, 10)).toLowerCase(Locale.ROOT);
        String target = token(random, random.nextInt(5, 10)).toLowerCase(Locale.ROOT);
        return jsonChallenge("{\"source\":\"" + source + "\",\"target\":\"" + target + "\"}",
                Integer.toString(TextAlgorithms.editDistance(source, target)));
    }

    private static GeneratedChallenge q2154(long seed) {
        var random = new SplittableRandom(seed);
        List<String> words = randomWords(random, 14);
        String text = String.join(" ", words);
        List<String> patterns = List.of(words.get(1), "missing", words.get(5), words.get(1));
        String answer = patterns.stream().map(pattern -> pattern + "="
                + TextAlgorithms.kmpOccurrences(text, pattern).size()).collect(Collectors.joining("|"));
        return jsonChallenge("{\"text\":\"" + text + "\",\"patterns\":" + strings(patterns) + "}", answer);
    }

    private static GeneratedChallenge q2161(long seed) {
        var random = new SplittableRandom(seed);
        double weight = PhaseFourValues.round2(random.nextDouble(1, 20));
        int maxEta = random.nextInt(2, 7);
        List<Quote> quotes = IntStream.rangeClosed(1, 4).mapToObj(index -> new Quote("C" + index,
                PhaseFourValues.round2(random.nextDouble(5, 30)), PhaseFourValues.round2(random.nextDouble(1, 8)),
                random.nextInt(1, maxEta + 1), PhaseFourValues.round2(random.nextDouble(80, 100)))).toList();
        Quote selected = quotes.stream().min(Comparator.comparingDouble((Quote value) -> value.total(weight))
                .thenComparing(Quote::reliability, Comparator.reverseOrder())).orElseThrow();
        String payload = "{\"orderId\":\"ORD-" + random.nextInt(1000, 9999) + "\",\"weightKg\":"
                + plain(weight) + ",\"maxEtaDays\":" + maxEta + ",\"quotes\":"
                + quotes.stream().map(Quote::json).collect(Collectors.joining(",", "[", "]")) + "}";
        return challenge(payload, selected.carrier() + "|" + plain(selected.total(weight)) + "|" + selected.eta());
    }

    private static GeneratedChallenge q2162(long seed) {
        var random = new SplittableRandom(seed);
        List<Job> jobs = IntStream.rangeClosed(1, 9).mapToObj(index -> {
            int start = random.nextInt(0, 20);
            return new Job("J" + index, start, start + random.nextInt(1, 7));
        }).toList();
        List<Job> selected = new ArrayList<>();
        int lastEnd = Integer.MIN_VALUE;
        for (Job job : jobs.stream().sorted(Comparator.comparingInt(Job::end).thenComparing(Job::id)).toList()) {
            if (job.start() >= lastEnd) { selected.add(job); lastEnd = job.end(); }
        }
        return challenge("{\"jobs\":" + jobs.stream().map(Job::json).collect(Collectors.joining(",", "[", "]")) + "}",
                selected.stream().map(Job::id).collect(Collectors.joining(",")));
    }

    private static GeneratedChallenge q2163(long seed) {
        var random = new SplittableRandom(seed);
        int capacity = random.nextInt(10, 21);
        List<GraphAlgorithms.Item> items = IntStream.rangeClosed(1, 7)
                .mapToObj(index -> new GraphAlgorithms.Item("I" + index, random.nextInt(1, 9), random.nextInt(10, 61)))
                .toList();
        var result = GraphAlgorithms.maximizeValue(items, capacity);
        String payload = "{\"capacity\":" + capacity + ",\"items\":" + items.stream()
                .map(item -> "{\"id\":\"" + item.id() + "\",\"weight\":" + item.weight()
                        + ",\"value\":" + item.value() + "}")
                .collect(Collectors.joining(",", "[", "]")) + "}";
        return challenge(payload, String.join(",", result.itemIds()) + "|" + result.value());
    }

    private static GeneratedChallenge q2164(long seed) { return graphChallenge(seed, "N", false); }

    private static GeneratedChallenge q2171(long seed) {
        List<Transition> transitions = List.of(new Transition("NEW", "submit", "VALIDATED"),
                new Transition("VALIDATED", "activate", "ACTIVE"), new Transition("ACTIVE", "pause", "PAUSED"),
                new Transition("PAUSED", "resume", "ACTIVE"), new Transition("ACTIVE", "close", "CLOSED"));
        List<String> events = List.of("submit", "activate", "pause", "resume", "close");
        String state = "NEW";
        for (String event : events) {
            String current = state;
            state = transitions.stream().filter(value -> value.from().equals(current) && value.event().equals(event))
                    .map(Transition::to).findFirst().orElse(state);
        }
        String payload = "{\"initialState\":\"NEW\",\"events\":" + strings(events) + ",\"transitions\":"
                + transitions.stream().map(Transition::json).collect(Collectors.joining(",", "[", "]")) + "}";
        return challenge(payload, state);
    }

    private static GeneratedChallenge q2172(long seed) {
        var random = new SplittableRandom(seed);
        int capacity = random.nextInt(2, 5);
        List<Request> requests = IntStream.range(0, 12)
                .mapToObj(index -> new Request("REQ-" + random.nextInt(100, 1000), "K" + random.nextInt(1, 7))).toList();
        Map<String, Boolean> cache = new LinkedHashMap<>(16, .75f, true);
        List<String> accepted = new ArrayList<>();
        for (Request request : requests) {
            if (cache.get(request.key()) != null) continue;
            accepted.add(request.id());
            cache.put(request.key(), Boolean.TRUE);
            if (cache.size() > capacity) cache.remove(cache.keySet().iterator().next());
        }
        String payload = "{\"capacity\":" + capacity + ",\"requests\":" + requests.stream()
                .map(Request::json).collect(Collectors.joining(",", "[", "]")) + "}";
        return challenge(payload, String.join(",", accepted));
    }

    private static GeneratedChallenge q2173(long seed) {
        int count = new SplittableRandom(seed).nextInt(5, 9);
        List<String> tasks = IntStream.rangeClosed(1, count).mapToObj(index -> "T" + index).toList();
        List<GraphAlgorithms.Edge> deps = IntStream.range(0, count - 1)
                .mapToObj(index -> new GraphAlgorithms.Edge(index, index + 1, 1)).toList();
        String payload = "{\"tasks\":" + strings(tasks) + ",\"deps\":" + deps.stream()
                .map(edge -> "{\"before\":\"T" + (edge.from() + 1) + "\",\"after\":\"T" + (edge.to() + 1) + "\"}")
                .collect(Collectors.joining(",", "[", "]")) + "}";
        String answer = GraphAlgorithms.topologicalOrder(count, deps).stream()
                .map(index -> "T" + (index + 1)).collect(Collectors.joining(","));
        return challenge(payload, answer);
    }

    private static GeneratedChallenge q2174(long seed) {
        var random = new SplittableRandom(seed);
        List<Module> modules = IntStream.rangeClosed(1, 7)
                .mapToObj(index -> new Module("M" + index, random.nextInt(1, 10))).toList();
        List<Dependency> deps = List.of(new Dependency("M1", "M4"), new Dependency("M2", "M4"),
                new Dependency("M3", "M5"), new Dependency("M4", "M6"), new Dependency("M5", "M6"));
        String payload = "{\"modules\":" + modules.stream().map(Module::json)
                .collect(Collectors.joining(",", "[", "]")) + ",\"deps\":" + deps.stream()
                .map(Dependency::json).collect(Collectors.joining(",", "[", "]")) + "}";
        return challenge(payload, priorityTopological(modules, deps));
    }

    private static GeneratedChallenge q2181(long seed) {
        String payload = "audit-" + token(new SplittableRandom(seed), 18);
        String checksum = CryptoAlgorithms.crc32Hex(payload.getBytes(StandardCharsets.UTF_8));
        return jsonChallenge("{\"payload\":\"" + payload + "\",\"checksum\":\"" + checksum + "\"}", checksum);
    }

    private static QuestionHandler studentHmacHandler() {
        return new DeclarativeQuestionHandler("Q2182", ProtocolType.REST_HEADER,
                ModernRestAdvancedQuestionFamily::q2182, (expected, submitted) -> {
                    if (submitted == null || !submitted.matches("[0-9a-f]{64}\\|[A-Z0-9]{6,32}")) {
                        return Verdict.FORMAT_ERROR;
                    }
                    String[] fields = expected.split("\\|", 3);
                    int split = submitted.indexOf('|');
                    String student = submitted.substring(split + 1);
                    String signature = CryptoAlgorithms.hmacSha256Hex(fields[0], fields[1] + ":" + fields[2] + ":" + student);
                    return signature.equals(submitted.substring(0, split)) ? Verdict.ACCEPTED : Verdict.WRONG_ANSWER;
                });
    }

    private static GeneratedChallenge q2182(long seed) {
        var random = new SplittableRandom(seed);
        String nonce = token(random, 10);
        String key = token(random, 14);
        List<String> events = randomWords(random, 5);
        return jsonChallenge("{\"nonce\":\"" + nonce + "\",\"signingKey\":\"" + key
                + "\",\"events\":" + strings(events) + "}", key + "|" + nonce + "|" + String.join("|", events));
    }

    private static GeneratedChallenge q2183(long seed) {
        var random = new SplittableRandom(seed);
        int window = random.nextInt(3, 7);
        String repeated = token(random, window).toLowerCase(Locale.ROOT);
        String text = token(random, 10).toLowerCase(Locale.ROOT) + repeated
                + token(random, 7).toLowerCase(Locale.ROOT) + repeated;
        return jsonChallenge("{\"text\":\"" + text + "\",\"windowSize\":" + window + "}",
                firstRepeatedWindow(text, window));
    }

    private static GeneratedChallenge q2184(long seed) {
        var random = new SplittableRandom(seed);
        List<String> leaves = IntStream.range(0, random.nextInt(3, 8))
                .mapToObj(index -> token(random, 10).toLowerCase(Locale.ROOT)).toList();
        return jsonChallenge("{\"leaves\":" + strings(leaves) + "}", CryptoAlgorithms.merkleRootHex(leaves));
    }

    private static GeneratedChallenge q2191(long seed) {
        var random = new SplittableRandom(seed);
        List<RecordValue> records = IntStream.rangeClosed(1, 8)
                .mapToObj(index -> new RecordValue("R" + index, random.nextInt(5, 100))).sorted(Comparator.comparingInt(RecordValue::value))
                .toList();
        int target = random.nextInt(records.getFirst().value(), records.getLast().value() + 1);
        RecordValue selected = records.stream().filter(value -> value.value() >= target).findFirst().orElseThrow();
        return challenge("{\"records\":" + records.stream().map(RecordValue::json)
                .collect(Collectors.joining(",", "[", "]")) + ",\"target\":" + target + "}", selected.id());
    }

    private static GeneratedChallenge q2192(long seed) {
        var random = new SplittableRandom(seed);
        String type = random.nextBoolean() ? "A" : "B";
        List<RankedRecord> records = IntStream.rangeClosed(1, 10).mapToObj(index -> new RankedRecord(
                "K" + index, random.nextInt(10, 100), index <= 5 ? type : (type.equals("A") ? "B" : "A"))).toList();
        int rank = random.nextInt(1, 6);
        RankedRecord selected = records.stream().filter(value -> value.type().equals(type))
                .sorted(Comparator.comparingInt(RankedRecord::value).reversed().thenComparing(RankedRecord::id))
                .skip(rank - 1L).findFirst().orElseThrow();
        String payload = "{\"records\":" + records.stream().map(RankedRecord::json)
                .collect(Collectors.joining(",", "[", "]")) + ",\"k\":" + rank + ",\"type\":\"" + type + "\"}";
        return challenge(payload, selected.id() + "|" + selected.value());
    }

    private static GeneratedChallenge q2193(long seed) { return graphChallenge(seed, "N", true); }

    private static GeneratedChallenge q2194(long seed) {
        var random = new SplittableRandom(seed);
        int a = random.nextInt(1, 8), b = random.nextInt(1, 8), c = random.nextInt(1, 8), d = random.nextInt(1, 8);
        List<NamedEdge> edges = List.of(new NamedEdge("P1", "P2", a), new NamedEdge("P2", "P3", b),
                new NamedEdge("P3", "P4", c), new NamedEdge("P4", "P5", d),
                new NamedEdge("P1", "P5", a + b + c + d + 10));
        String payload = graphJson(List.of("P1", "P2", "P3", "P4", "P5"), edges, "P1", "P5")
                .replaceFirst("}$", ",\"mandatory\":[\"P3\"]}");
        return challenge(payload, (a + b + c + d) + "|P1->P2->P3->P4->P5");
    }

    private static GeneratedChallenge graphChallenge(long seed, String prefix, boolean pathProfile) {
        var random = new SplittableRandom(seed);
        List<String> nodes = IntStream.rangeClosed(1, 6).mapToObj(index -> prefix + index).toList();
        List<NamedEdge> edges = new ArrayList<>();
        for (int index = 0; index < nodes.size() - 1; index++) {
            edges.add(new NamedEdge(nodes.get(index), nodes.get(index + 1), random.nextInt(1, 10)));
        }
        edges.add(new NamedEdge(nodes.getFirst(), nodes.get(3), random.nextInt(12, 24)));
        edges.add(new NamedEdge(nodes.get(1), nodes.getLast(), random.nextInt(12, 24)));
        PathResult result = shortestPath(nodes, edges, nodes.getFirst(), nodes.getLast());
        String payload = graphJson(nodes, edges, nodes.getFirst(), nodes.getLast());
        return challenge(payload, result.cost() + "|" + String.join("->", result.path()));
    }

    private static PathResult shortestPath(List<String> nodes, List<NamedEdge> edges, String start, String end) {
        Map<String, List<NamedEdge>> adjacent = new HashMap<>();
        nodes.forEach(node -> adjacent.put(node, new ArrayList<>()));
        edges.forEach(edge -> adjacent.get(edge.from()).add(edge));
        record State(String node, long cost, List<String> path) { }
        var queue = new PriorityQueue<State>(Comparator.comparingLong(State::cost)
                .thenComparing(value -> String.join("->", value.path())));
        Map<String, Long> best = new HashMap<>();
        queue.add(new State(start, 0, List.of(start)));
        best.put(start, 0L);
        while (!queue.isEmpty()) {
            State state = queue.remove();
            if (state.cost() != best.get(state.node())) continue;
            if (state.node().equals(end)) return new PathResult(state.cost(), state.path());
            for (NamedEdge edge : adjacent.get(state.node())) {
                long candidate = state.cost() + edge.weight();
                if (candidate < best.getOrDefault(edge.to(), Long.MAX_VALUE)) {
                    best.put(edge.to(), candidate);
                    List<String> path = new ArrayList<>(state.path()); path.add(edge.to());
                    queue.add(new State(edge.to(), candidate, List.copyOf(path)));
                }
            }
        }
        throw new IllegalStateException("Generated graph must be connected");
    }

    private static String priorityTopological(List<Module> modules, List<Dependency> deps) {
        Map<String, Module> byId = modules.stream().collect(Collectors.toMap(Module::id, value -> value));
        Map<String, Integer> indegree = modules.stream().collect(Collectors.toMap(Module::id, ignored -> 0));
        Map<String, List<String>> adjacent = new HashMap<>();
        modules.forEach(value -> adjacent.put(value.id(), new ArrayList<>()));
        deps.forEach(value -> { adjacent.get(value.before()).add(value.after()); indegree.merge(value.after(), 1, Integer::sum); });
        var ready = new PriorityQueue<Module>(Comparator.comparingInt(Module::version).reversed().thenComparing(Module::id));
        modules.stream().filter(value -> indegree.get(value.id()) == 0).forEach(ready::add);
        List<String> order = new ArrayList<>();
        while (!ready.isEmpty()) {
            Module module = ready.remove(); order.add(module.id());
            for (String next : adjacent.get(module.id())) if (indegree.merge(next, -1, Integer::sum) == 0) ready.add(byId.get(next));
        }
        return String.join(",", order);
    }

    private static String firstRepeatedWindow(String text, int window) {
        Set<String> seen = new java.util.LinkedHashSet<>();
        for (int index = 0; index + window <= text.length(); index++) {
            String value = text.substring(index, index + window);
            if (!seen.add(value)) return value;
        }
        return "NONE";
    }

    private static int[] ints(SplittableRandom random, int size, int origin, int bound) {
        return IntStream.range(0, size).map(ignored -> random.nextInt(origin, bound)).toArray();
    }
    private static String intArray(int[] values) { return IntStream.of(values).mapToObj(Integer::toString).collect(Collectors.joining(",", "[", "]")); }
    private static String strings(List<String> values) { return values.stream().map(value -> "\"" + value + "\"").collect(Collectors.joining(",", "[", "]")); }
    private static List<String> randomWords(SplittableRandom random, int size) {
        List<String> pool = List.of("alpha", "beta", "gamma", "delta", "sigma", "audit", "close", "payment");
        return IntStream.range(0, size).mapToObj(index -> pool.get(random.nextInt(pool.size()))).toList();
    }
    private static String shuffle(String value, SplittableRandom random) {
        List<Character> chars = value.chars().mapToObj(code -> (char) code).collect(Collectors.toCollection(ArrayList::new));
        for (int index = chars.size() - 1; index > 0; index--) { int other = random.nextInt(index + 1); Character tmp = chars.get(index); chars.set(index, chars.get(other)); chars.set(other, tmp); }
        return chars.stream().map(String::valueOf).collect(Collectors.joining());
    }
    private static String token(SplittableRandom random, int length) {
        String alphabet = "abcdefghijklmnopqrstuvwxyz0123456789";
        return IntStream.range(0, length).mapToObj(index -> Character.toString(alphabet.charAt(random.nextInt(alphabet.length())))).collect(Collectors.joining());
    }
    private static String plain(double value) { return java.math.BigDecimal.valueOf(PhaseFourValues.round2(value)).stripTrailingZeros().toPlainString(); }
    private static GeneratedChallenge jsonChallenge(String json, String answer) { return challenge("JSON:" + json, answer); }
    private static GeneratedChallenge challenge(String payload, String answer) { return new GeneratedChallenge(payload, answer); }
    private static String graphJson(List<String> nodes, List<NamedEdge> edges, String start, String end) {
        return "{\"nodes\":" + strings(nodes) + ",\"edges\":" + edges.stream().map(NamedEdge::json)
                .collect(Collectors.joining(",", "[", "]")) + ",\"start\":\"" + start + "\",\"end\":\"" + end + "\"}";
    }

    private record Quote(String carrier, double base, double perKg, int eta, double reliability) {
        double total(double weight) { return PhaseFourValues.round2(base + perKg * weight); }
        String json() { return "{\"carrier\":\"" + carrier + "\",\"baseFee\":" + plain(base)
                + ",\"perKgFee\":" + plain(perKg) + ",\"etaDays\":" + eta + ",\"reliability\":" + plain(reliability) + "}"; }
    }
    private record Job(String id, int start, int end) { String json() { return "{\"id\":\"" + id + "\",\"start\":" + start + ",\"end\":" + end + "}"; } }
    private record Transition(String from, String event, String to) { String json() { return "{\"from\":\"" + from + "\",\"event\":\"" + event + "\",\"to\":\"" + to + "\"}"; } }
    private record Request(String id, String key) { String json() { return "{\"id\":\"" + id + "\",\"key\":\"" + key + "\"}"; } }
    private record Module(String id, int version) { String json() { return "{\"id\":\"" + id + "\",\"version\":" + version + "}"; } }
    private record Dependency(String before, String after) { String json() { return "{\"before\":\"" + before + "\",\"after\":\"" + after + "\"}"; } }
    private record RecordValue(String id, int value) { String json() { return "{\"id\":\"" + id + "\",\"threshold\":" + value + "}"; } }
    private record RankedRecord(String id, int value, String type) { String json() { return "{\"id\":\"" + id + "\",\"value\":" + value + ",\"type\":\"" + type + "\"}"; } }
    private record NamedEdge(String from, String to, int weight) { String json() { return "{\"from\":\"" + from + "\",\"to\":\"" + to + "\",\"weight\":" + weight + "}"; } }
    private record PathResult(long cost, List<String> path) { }
}
