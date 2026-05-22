package com.stress.stress_monitor.service;

import org.springframework.stereotype.Service;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class StressScoreCalculatorService {

    private static final int WINDOW_SIZE = 20;
    private static final double IQR_MULTIPLIER = 1.5;
    private static final double SMOOTHING_ALPHA = 0.3;

    private final Map<Long, Deque<Double>> rawValuesCache = new ConcurrentHashMap<>();
    private final Map<Long, Double> lastSmoothedScore = new ConcurrentHashMap<>();

    public synchronized int computeSmoothedStressScore(Long userId, double rawStressScore) {
        Deque<Double> queue = rawValuesCache.computeIfAbsent(userId, k -> new ArrayDeque<>());
        queue.addLast(rawStressScore);
        if (queue.size() > WINDOW_SIZE) queue.pollFirst();

        if (queue.size() < 5) {
            return (int) Math.round(Math.min(100, Math.max(0, applySmoothing(userId, rawStressScore))));
        }

        List<Double> values = new ArrayList<>(queue);
        double[] quartiles = computeQuartiles(values);
        double q1 = quartiles[0], q3 = quartiles[1];
        double iqr = q3 - q1;
        double lower = q1 - IQR_MULTIPLIER * iqr;
        double upper = q3 + IQR_MULTIPLIER * iqr;

        double sum = 0;
        int count = 0;
        for (double v : values) {
            if (v >= lower && v <= upper) {
                sum += v;
                count++;
            }
        }
        double filtered = (count == 0) ? rawStressScore : sum / count;
        double smoothed = applySmoothing(userId, filtered);
        return (int) Math.round(Math.min(100, Math.max(0, smoothed)));
    }

    private double applySmoothing(Long userId, double currentRaw) {
        Double previous = lastSmoothedScore.get(userId);
        if (previous == null) {
            lastSmoothedScore.put(userId, currentRaw);
            return currentRaw;
        }
        double smoothed = SMOOTHING_ALPHA * currentRaw + (1 - SMOOTHING_ALPHA) * previous;
        lastSmoothedScore.put(userId, smoothed);
        return smoothed;
    }

    private double[] computeQuartiles(List<Double> values) {
        List<Double> sorted = new ArrayList<>(values);
        Collections.sort(sorted);
        double q1 = percentile(sorted, 0.25);
        double q3 = percentile(sorted, 0.75);
        return new double[]{q1, q3};
    }

    private double percentile(List<Double> sorted, double p) {
        int n = sorted.size();
        double pos = (n - 1) * p;
        int left = (int) Math.floor(pos);
        int right = (int) Math.ceil(pos);
        if (left == right) return sorted.get(left);
        double weight = pos - left;
        return sorted.get(left) * (1 - weight) + sorted.get(right) * weight;
    }

    public double computeRawStressScore(double bpm, double gsr) {
        double bpmScore = (bpm - 60) / 60.0 * 50;
        double gsrScore = (gsr - 2) / 18.0 * 50;
        double raw = bpmScore + gsrScore;
        return Math.min(100, Math.max(0, raw));
    }
}