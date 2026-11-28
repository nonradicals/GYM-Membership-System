package com.gym.core;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class IdGenerator {
    private static final Pattern ID_FORMAT = Pattern.compile("([A-Z]+)(\\d+)");
    private final Map<String, Integer> counters = new HashMap<>();

    public String next(String prefix) {
        int value = counters.merge(prefix, 1, Integer::sum);
        return prefix + String.format("%03d", value);
    }

    // Keeps counters ahead of IDs loaded from the database so new IDs don't collide.
    public void observe(String id) {
        Matcher m = ID_FORMAT.matcher(id);
        if (m.matches()) {
            counters.merge(m.group(1), Integer.parseInt(m.group(2)), Math::max);
        }
    }
}
