package com.maxim.jit;

/**
 * Представляет "горячий" участок кода - функцию или цикл,
 * который выполняется достаточно часто для оптимизации.
 */
public class HotSpot {
    private final HotSpotType type;
    private final String name;
    private final int startAddress;
    private final int endAddress;
    private long executionCount;
    private long totalExecutionTime;
    private boolean optimized;

    public HotSpot(HotSpotType type, String name, int startAddress, int endAddress) {
        this.type = type;
        this.name = name;
        this.startAddress = startAddress;
        this.endAddress = endAddress;
        this.executionCount = 0;
        this.totalExecutionTime = 0;
        this.optimized = false;
    }

    public void recordExecution(long executionTime) {
        this.executionCount++;
        this.totalExecutionTime += executionTime;
    }

    public boolean isHot(int threshold) {
        return executionCount >= threshold;
    }

    public double getAverageExecutionTime() {
        return executionCount == 0 ? 0 : (double) totalExecutionTime / executionCount;
    }

    // Getters
    public HotSpotType getType() { return type; }
    public String getName() { return name; }
    public int getStartAddress() { return startAddress; }
    public int getEndAddress() { return endAddress; }
    public long getExecutionCount() { return executionCount; }
    public long getTotalExecutionTime() { return totalExecutionTime; }
    public boolean isOptimized() { return optimized; }
    public void setOptimized(boolean optimized) { this.optimized = optimized; }

    @Override
    public String toString() {
        return String.format("HotSpot{type=%s, name='%s', executions=%d, avgTime=%.2fns, optimized=%s}",
                type, name, executionCount, getAverageExecutionTime(), optimized);
    }

    public enum HotSpotType {
        FUNCTION,
        LOOP
    }
}
