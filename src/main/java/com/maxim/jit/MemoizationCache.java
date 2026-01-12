package com.maxim.jit;

import java.util.*;

/**
 * Кеш для мемоизации результатов функций.
 * Сохраняет результаты вызовов функций для ускорения повторных вычислений.
 */
public class MemoizationCache {
    private final Map<String, Map<List<Object>, Object>> cache = new HashMap<>();
    private long hits = 0;
    private long misses = 0;
    private boolean enabled = true;

    /**
     * Получить закешированный результат
     */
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

    /**
     * Сохранить результат в кеш
     */
    public void put(String functionName, List<Object> args, Object result) {
        if (!enabled) return;

        cache.computeIfAbsent(functionName, k -> new HashMap<>())
             .put(new ArrayList<>(args), result);
    }

    /**
     * Проверить, есть ли результат в кеше
     */
    public boolean contains(String functionName, List<Object> args) {
        if (!enabled) return false;

        Map<List<Object>, Object> functionCache = cache.get(functionName);
        return functionCache != null && functionCache.containsKey(args);
    }

    /**
     * Очистить кеш
     */
    public void clear() {
        cache.clear();
        hits = 0;
        misses = 0;
    }

    /**
     * Очистить кеш конкретной функции
     */
    public void clear(String functionName) {
        cache.remove(functionName);
    }

    /**
     * Получить статистику
     */
    public String getStatistics() {
        long total = hits + misses;
        double hitRate = total > 0 ? (double) hits / total * 100 : 0;

        return String.format(
            "Memoization Cache: %d hits, %d misses (%.1f%% hit rate), %d functions cached",
            hits, misses, hitRate, cache.size()
        );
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
