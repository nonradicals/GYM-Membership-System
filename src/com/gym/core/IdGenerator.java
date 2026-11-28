package com.gym.core;

import java.util.HashMap;
import java.util.Map;

public class IdGenerator {
    private final Map<String, Integer> counters = new HashMap<>();

    public String next(String prefix) {
        int value = counters.merge(prefix, 1, Integer::sum);
        return prefix + String.format("%03d", value);
    }
}
