package vn.edu.ptit.npoj.application.judge.algorithm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.application.judge.algorithm.GraphAlgorithms.Edge;
import vn.edu.ptit.npoj.application.judge.algorithm.GraphAlgorithms.Item;

class GraphAlgorithmsTest {
    private static final List<Edge> EDGES = List.of(
            new Edge(0, 1, 4), new Edge(0, 2, 1), new Edge(2, 1, 2),
            new Edge(1, 3, 1), new Edge(2, 3, 8), new Edge(3, 4, 3),
            new Edge(1, 4, 10)
    );

    @Test
    void findsShortestPathsAndMandatoryRoutes() {
        assertThat(GraphAlgorithms.dijkstra(5, EDGES, 0)).containsExactly(0, 3, 1, 4, 7);
        assertThat(GraphAlgorithms.minimumMandatoryRoute(5, EDGES, 0, 4, List.of(2, 1)))
                .hasValue(7);
        assertThat(GraphAlgorithms.minimumMandatoryRoute(3, List.of(new Edge(0, 1, 1)), 0, 2, List.of()))
                .isEmpty();
    }

    @Test
    void topologicalSortUsesSmallestReadyNodeAndRejectsCycles() {
        assertThat(GraphAlgorithms.topologicalOrder(4,
                List.of(new Edge(0, 2, 0), new Edge(1, 2, 0), new Edge(2, 3, 0))))
                .containsExactly(0, 1, 2, 3);
        assertThatThrownBy(() -> GraphAlgorithms.topologicalOrder(2,
                List.of(new Edge(0, 1, 0), new Edge(1, 0, 0))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("cycle");
    }

    @Test
    void knapsackMaximizesValueThenMinimizesWeightAndIds() {
        var result = GraphAlgorithms.maximizeValue(List.of(
                new Item("B", 3, 5), new Item("A", 2, 5), new Item("C", 2, 4)), 4);

        assertThat(result.value()).isEqualTo(9);
        assertThat(result.weight()).isEqualTo(4);
        assertThat(result.itemIds()).containsExactly("A", "C");
    }
}
