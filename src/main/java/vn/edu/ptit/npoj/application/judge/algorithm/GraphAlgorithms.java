package vn.edu.ptit.npoj.application.judge.algorithm;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.OptionalLong;
import java.util.PriorityQueue;
import java.util.Set;

public final class GraphAlgorithms {
    private static final long INFINITY = Long.MAX_VALUE / 4;

    private GraphAlgorithms() {
    }

    public record Edge(int from, int to, long weight) {
    }

    public record Item(String id, int weight, long value) {
        public Item {
            if (id == null || id.isBlank() || weight < 0 || value < 0) {
                throw new IllegalArgumentException("Invalid knapsack item");
            }
        }
    }

    public record KnapsackResult(long value, int weight, List<String> itemIds) {
        public KnapsackResult {
            itemIds = List.copyOf(itemIds);
        }
    }

    public static long[] dijkstra(int nodeCount, List<Edge> edges, int source) {
        validateGraph(nodeCount, edges);
        validateNode(source, nodeCount);
        List<List<Edge>> adjacency = adjacency(nodeCount, edges);
        long[] distances = new long[nodeCount];
        Arrays.fill(distances, INFINITY);
        distances[source] = 0;
        record State(int node, long distance) {
        }
        var queue = new PriorityQueue<>(Comparator.comparingLong(State::distance).thenComparingInt(State::node));
        queue.add(new State(source, 0));
        while (!queue.isEmpty()) {
            State state = queue.remove();
            if (state.distance() != distances[state.node()]) continue;
            for (Edge edge : adjacency.get(state.node())) {
                long candidate = state.distance() + edge.weight();
                if (candidate < distances[edge.to()]) {
                    distances[edge.to()] = candidate;
                    queue.add(new State(edge.to(), candidate));
                }
            }
        }
        return distances;
    }

    public static List<Integer> topologicalOrder(int nodeCount, List<Edge> edges) {
        validateGraph(nodeCount, edges);
        List<List<Edge>> adjacency = adjacency(nodeCount, edges);
        int[] indegree = new int[nodeCount];
        for (Edge edge : edges) indegree[edge.to()]++;
        var ready = new PriorityQueue<Integer>();
        for (int node = 0; node < nodeCount; node++) if (indegree[node] == 0) ready.add(node);
        List<Integer> order = new ArrayList<>(nodeCount);
        while (!ready.isEmpty()) {
            int node = ready.remove();
            order.add(node);
            for (Edge edge : adjacency.get(node)) if (--indegree[edge.to()] == 0) ready.add(edge.to());
        }
        if (order.size() != nodeCount) throw new IllegalArgumentException("Graph contains a cycle");
        return List.copyOf(order);
    }

    public static OptionalLong minimumMandatoryRoute(
            int nodeCount,
            List<Edge> edges,
            int source,
            int target,
            List<Integer> mandatoryNodes
    ) {
        validateGraph(nodeCount, edges);
        validateNode(source, nodeCount);
        validateNode(target, nodeCount);
        if (mandatoryNodes == null || mandatoryNodes.size() > 18) {
            throw new IllegalArgumentException("At most 18 mandatory nodes are supported");
        }
        Set<Integer> unique = new HashSet<>(mandatoryNodes);
        if (unique.size() != mandatoryNodes.size() || unique.contains(source) || unique.contains(target)) {
            throw new IllegalArgumentException("Mandatory nodes must be unique and exclude endpoints");
        }
        mandatoryNodes.forEach(node -> validateNode(node, nodeCount));
        long[][] shortest = allPairs(nodeCount, edges);
        if (mandatoryNodes.isEmpty()) return optional(shortest[source][target]);

        int count = mandatoryNodes.size();
        long[][] dp = new long[1 << count][count];
        for (long[] row : dp) Arrays.fill(row, INFINITY);
        for (int index = 0; index < count; index++) dp[1 << index][index] = shortest[source][mandatoryNodes.get(index)];
        for (int mask = 1; mask < 1 << count; mask++) {
            for (int last = 0; last < count; last++) {
                if ((mask & 1 << last) == 0 || dp[mask][last] >= INFINITY) continue;
                for (int next = 0; next < count; next++) {
                    if ((mask & 1 << next) != 0) continue;
                    long segment = shortest[mandatoryNodes.get(last)][mandatoryNodes.get(next)];
                    if (segment >= INFINITY) continue;
                    int nextMask = mask | 1 << next;
                    dp[nextMask][next] = Math.min(dp[nextMask][next], dp[mask][last] + segment);
                }
            }
        }
        long best = INFINITY;
        int full = (1 << count) - 1;
        for (int last = 0; last < count; last++) {
            long tail = shortest[mandatoryNodes.get(last)][target];
            if (dp[full][last] < INFINITY && tail < INFINITY) best = Math.min(best, dp[full][last] + tail);
        }
        return optional(best);
    }

    public static KnapsackResult maximizeValue(List<Item> items, int capacity) {
        if (items == null || capacity < 0) throw new IllegalArgumentException("Invalid knapsack input");
        Set<String> itemIds = new HashSet<>();
        for (Item item : items) {
            if (!itemIds.add(item.id())) throw new IllegalArgumentException("Duplicate knapsack item id: " + item.id());
        }
        KnapsackResult[] best = new KnapsackResult[capacity + 1];
        Arrays.fill(best, new KnapsackResult(0, 0, List.of()));
        for (Item item : items) {
            for (int limit = capacity; limit >= item.weight(); limit--) {
                KnapsackResult previous = best[limit - item.weight()];
                List<String> ids = new ArrayList<>(previous.itemIds());
                ids.add(item.id());
                ids.sort(String::compareTo);
                KnapsackResult candidate = new KnapsackResult(
                        Math.addExact(previous.value(), item.value()), previous.weight() + item.weight(), ids);
                if (better(candidate, best[limit])) best[limit] = candidate;
            }
        }
        return best[capacity];
    }

    private static boolean better(KnapsackResult candidate, KnapsackResult current) {
        if (candidate.value() != current.value()) return candidate.value() > current.value();
        if (candidate.weight() != current.weight()) return candidate.weight() < current.weight();
        for (int index = 0; index < Math.min(candidate.itemIds().size(), current.itemIds().size()); index++) {
            int comparison = candidate.itemIds().get(index).compareTo(current.itemIds().get(index));
            if (comparison != 0) return comparison < 0;
        }
        return candidate.itemIds().size() < current.itemIds().size();
    }

    private static long[][] allPairs(int nodeCount, List<Edge> edges) {
        long[][] distances = new long[nodeCount][nodeCount];
        for (long[] row : distances) Arrays.fill(row, INFINITY);
        for (int node = 0; node < nodeCount; node++) distances[node][node] = 0;
        for (Edge edge : edges) distances[edge.from()][edge.to()] = Math.min(distances[edge.from()][edge.to()], edge.weight());
        for (int middle = 0; middle < nodeCount; middle++) {
            for (int from = 0; from < nodeCount; from++) {
                if (distances[from][middle] >= INFINITY) continue;
                for (int to = 0; to < nodeCount; to++) {
                    if (distances[middle][to] < INFINITY) {
                        distances[from][to] = Math.min(distances[from][to],
                                distances[from][middle] + distances[middle][to]);
                    }
                }
            }
        }
        return distances;
    }

    private static List<List<Edge>> adjacency(int nodeCount, List<Edge> edges) {
        List<List<Edge>> adjacency = new ArrayList<>(nodeCount);
        for (int node = 0; node < nodeCount; node++) adjacency.add(new ArrayList<>());
        for (Edge edge : edges) adjacency.get(edge.from()).add(edge);
        return adjacency;
    }

    private static void validateGraph(int nodeCount, List<Edge> edges) {
        if (nodeCount < 1 || edges == null) throw new IllegalArgumentException("Invalid graph");
        for (Edge edge : edges) {
            validateNode(edge.from(), nodeCount);
            validateNode(edge.to(), nodeCount);
            if (edge.weight() < 0 || edge.weight() >= INFINITY) {
                throw new IllegalArgumentException("Edge weight is outside the supported range");
            }
        }
    }

    private static void validateNode(int node, int nodeCount) {
        if (node < 0 || node >= nodeCount) throw new IllegalArgumentException("Node is outside graph");
    }

    private static OptionalLong optional(long value) {
        return value >= INFINITY ? OptionalLong.empty() : OptionalLong.of(value);
    }
}
