package vn.edu.ptit.npoj.application.judge.algorithm;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class NumericAlgorithms {
    private NumericAlgorithms() {
    }

    public static long gcd(long first, long second) {
        if (first == Long.MIN_VALUE || second == Long.MIN_VALUE) {
            throw new IllegalArgumentException("Long.MIN_VALUE is outside the supported gcd domain");
        }
        long left = Math.abs(first);
        long right = Math.abs(second);
        while (right != 0) {
            long remainder = left % right;
            left = right;
            right = remainder;
        }
        return left;
    }

    public static boolean isPrime(int value) {
        if (value < 2) return false;
        if (value % 2 == 0) return value == 2;
        for (int divisor = 3; (long) divisor * divisor <= value; divisor += 2) {
            if (value % divisor == 0) return false;
        }
        return true;
    }

    public static BigDecimal median(int[] values) {
        int[] sorted = sortedNonEmpty(values);
        int middle = sorted.length / 2;
        if (sorted.length % 2 == 1) return BigDecimal.valueOf(sorted[middle]);
        long sum = (long) sorted[middle - 1] + sorted[middle];
        return BigDecimal.valueOf(sum).divide(BigDecimal.valueOf(2), 1, RoundingMode.UNNECESSARY)
                .stripTrailingZeros();
    }

    public static int nearestRankPercentile(int[] values, int percentile) {
        if (percentile < 1 || percentile > 100) {
            throw new IllegalArgumentException("Percentile must be in 1..100");
        }
        int[] sorted = sortedNonEmpty(values);
        int rank = (int) Math.ceil(percentile * sorted.length / 100.0);
        return sorted[rank - 1];
    }

    public static List<BigDecimal> slidingMedians(int[] values, int windowSize) {
        if (values == null || windowSize < 1 || windowSize > values.length) {
            throw new IllegalArgumentException("Window size must fit the input");
        }
        List<BigDecimal> medians = new ArrayList<>(values.length - windowSize + 1);
        for (int start = 0; start + windowSize <= values.length; start++) {
            medians.add(median(Arrays.copyOfRange(values, start, start + windowSize)));
        }
        return List.copyOf(medians);
    }

    public static int longestIncreasingSubsequenceLength(int[] values) {
        if (values == null) throw new IllegalArgumentException("Values are required");
        int[] tails = new int[values.length];
        int size = 0;
        for (int value : values) {
            int left = 0;
            int right = size;
            while (left < right) {
                int middle = (left + right) >>> 1;
                if (tails[middle] < value) left = middle + 1;
                else right = middle;
            }
            tails[left] = value;
            if (left == size) size++;
        }
        return size;
    }

    public static int longestIncreasingRun(int[] values) {
        if (values == null || values.length == 0) return 0;
        int longest = 1;
        int current = 1;
        for (int index = 1; index < values.length; index++) {
            current = values[index] > values[index - 1] ? current + 1 : 1;
            longest = Math.max(longest, current);
        }
        return longest;
    }

    public static List<Integer> topKFrequent(int[] values, int limit) {
        if (values == null || limit < 0) throw new IllegalArgumentException("Invalid top-k input");
        Map<Integer, Integer> frequencies = new HashMap<>();
        for (int value : values) frequencies.merge(value, 1, Integer::sum);
        return frequencies.entrySet().stream()
                .sorted(Map.Entry.<Integer, Integer>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(limit)
                .map(Map.Entry::getKey)
                .toList();
    }

    private static int[] sortedNonEmpty(int[] values) {
        if (values == null || values.length == 0) {
            throw new IllegalArgumentException("At least one value is required");
        }
        int[] sorted = values.clone();
        Arrays.sort(sorted);
        return sorted;
    }
}
