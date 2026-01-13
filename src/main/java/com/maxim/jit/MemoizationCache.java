package com.maxim.jit;

import java.util.*;

public class MemoizationCache {
  private final Map<String, Map<List<Object>, Object>> cache = new HashMap<>();
  private long hits = 0;
  private long misses = 0;
  private boolean enabled = true;

  public Object get(String functionName, List<Object> args) {
    if (!enabled) return null;
    Map<List<Object>, Object> functionCache = cache.get(functionName);
    if (functionCache == null) {
      misses++;
      return null;
    }
    Object result = functionCache.get(args);
    if (result == null) {
      misses++;
      return null;
    }
    hits++;
    return result;
  }

  public void put(String functionName, List<Object> args, Object result) {
    if (!enabled) return;
    cache.computeIfAbsent(functionName, k -> new HashMap<>()).put(new ArrayList<>(args), result);
  }

  public boolean contains(String functionName, List<Object> args) {
    if (!enabled) return false;
    Map<List<Object>, Object> functionCache = cache.get(functionName);
    return functionCache != null && functionCache.containsKey(args);
  }

  public void clear() {
    cache.clear();
    hits = 0;
    misses = 0;
  }

  public void clear(String functionName) {
    cache.remove(functionName);
  }

  public String getStatistics() {
    long total = hits + misses;
    double hitRate = total > 0 ? (double) hits / total * 100 : 0;
    return String.format(
        "Memoization Cache: %d hits, %d misses (%.1f%% hit rate), %d functions cached",
        hits, misses, hitRate, cache.size());
  }

  public long getHits() {
    return hits;
  }

  public long getMisses() {
    return misses;
  }

  public void setEnabled(boolean enabled) {
    this.enabled = enabled;
  }

  public boolean isEnabled() {
    return enabled;
  }
}
