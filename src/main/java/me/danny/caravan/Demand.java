package me.danny.caravan;

import java.util.HashMap;
import java.util.Map;

/** 供需倍率：1.0 為原價。 */
public final class Demand {
    private final Map<String, Double> values = new HashMap<>();
    private double raise, drop, recover, min, max;

    public void configure(double raise, double drop, double recover, double min, double max) {
        this.raise = raise; this.drop = drop; this.recover = recover; this.min = min; this.max = max;
    }

    public double get(String key) { return values.getOrDefault(key, 1.0); }

    public void set(String key, double v) {
        v = Math.max(min, Math.min(max, v));
        if (Math.abs(v - 1) < 0.005) values.remove(key); else values.put(key, v);
    }

    public void bought(String key) { set(key, get(key) * (1 + raise)); }

    public void unsold(String key) { set(key, get(key) * (1 - drop)); }

    public void recover(double hours) {
        double keep = Math.pow(1 - recover, hours);
        for (String k : values.keySet().toArray(new String[0])) set(k, 1 + (get(k) - 1) * keep);
    }

    public Map<String, Double> all() { return values; }
}
