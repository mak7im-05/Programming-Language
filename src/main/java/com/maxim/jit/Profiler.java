package com.maxim.jit;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Профилировщик для отслеживания горячих участков кода.
 * Собирает статистику о выполнении функций и циклов.
 */
public class Profiler {
    private static final int DEFAULT_HOT_THRESHOLD = 100;

    private final Map<String, HotSpot> hotSpots = new ConcurrentHashMap<>();
    private final Map<Integer, Long> loopCounters = new ConcurrentHashMap<>();
    private final int hotThreshold;
    private boolean enabled;

    public Profiler() {
        this(DEFAULT_HOT_THRESHOLD);
    }

    public Profiler(int hotThreshold) {
        this.hotThreshold = hotThreshold;
        this.enabled = true;
    }

    /**
     * Регистрирует функцию для профилирования
     */
    public void registerFunction(String name, int startAddress, int endAddress) {
        if (!enabled) return;
        hotSpots.putIfAbsent(name,
                new HotSpot(HotSpot.HotSpotType.FUNCTION, name, startAddress, endAddress));
    }

    /**
     * Записывает вызов функции БЕЗ измерения времени
     */
    public void recordFunctionCall(String name) {
        if (!enabled) return;
        HotSpot hotSpot = hotSpots.get(name);
        if (hotSpot != null) {
            hotSpot.recordExecution(0); // Не измеряем время - только счетчик
        }
    }

    /**
     * Записывает выполнение функции С измерением времени
     */
    public void recordFunctionExecution(String name, long executionTime) {
        if (!enabled) return;
        HotSpot hotSpot = hotSpots.get(name);
        if (hotSpot != null) {
            hotSpot.recordExecution(executionTime);
        }
    }

    /**
     * Записывает итерацию цикла
     */
    public void recordLoopIteration(int loopAddress) {
        if (!enabled) return;
        loopCounters.merge(loopAddress, 1L, Long::sum);
    }

    /**
     * Проверяет, является ли функция "горячей"
     */
    public boolean isHot(String functionName) {
        if (!enabled) return false;
        HotSpot hotSpot = hotSpots.get(functionName);
        return hotSpot != null && hotSpot.isHot(hotThreshold);
    }

    /**
     * Проверяет, является ли цикл "горячим"
     */
    public boolean isHotLoop(int loopAddress) {
        if (!enabled) return false;
        return loopCounters.getOrDefault(loopAddress, 0L) >= hotThreshold;
    }

    /**
     * Получает список горячих функций
     */
    public List<HotSpot> getHotFunctions() {
        List<HotSpot> hot = new ArrayList<>();
        for (HotSpot spot : hotSpots.values()) {
            if (spot.getType() == HotSpot.HotSpotType.FUNCTION && spot.isHot(hotThreshold)) {
                hot.add(spot);
            }
        }
        hot.sort(Comparator.comparingLong(HotSpot::getExecutionCount).reversed());
        return hot;
    }

    /**
     * Получает статистику профилирования
     */
    public String getStatistics() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== JIT Profiler Statistics ===\n");
        sb.append(String.format("Hot threshold: %d\n", hotThreshold));
        sb.append(String.format("Tracked functions: %d\n", hotSpots.size()));
        sb.append(String.format("Tracked loops: %d\n\n", loopCounters.size()));

        List<HotSpot> hotFunctions = getHotFunctions();
        if (!hotFunctions.isEmpty()) {
            sb.append("Hot Functions:\n");
            for (HotSpot spot : hotFunctions) {
                sb.append("  ").append(spot).append("\n");
            }
        }

        return sb.toString();
    }

    /**
     * Сбрасывает статистику
     */
    public void reset() {
        hotSpots.clear();
        loopCounters.clear();
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public int getHotThreshold() {
        return hotThreshold;
    }

    public HotSpot getHotSpot(String name) {
        return hotSpots.get(name);
    }
}
