package com.maxim.jit;

import com.maxim.bytecode.Instruction;

import java.util.List;

/**
 * Представляет оптимизированный JIT-скомпилированный код.
 */
public class OptimizedCode {
    private final String functionName;
    private final List<Instruction> instructions;
    private final long compilationTime;

    public OptimizedCode(String functionName, List<Instruction> instructions) {
        this.functionName = functionName;
        this.instructions = instructions;
        this.compilationTime = System.nanoTime();
    }

    public String getFunctionName() {
        return functionName;
    }

    public List<Instruction> getInstructions() {
        return instructions;
    }

    public long getCompilationTime() {
        return compilationTime;
    }

    @Override
    public String toString() {
        return String.format("OptimizedCode{function='%s', instructions=%d}",
                functionName, instructions.size());
    }
}
