package com.maxim.jit;

import com.maxim.bytecode.Bytecode;
import com.maxim.bytecode.Instruction;
import com.maxim.bytecode.Opcode;

import java.util.*;

/**
 * JIT (Just-In-Time) компилятор.
 * Оптимизирует горячий код во время выполнения.
 */
public class JITCompiler {
    private final Profiler profiler;
    private final Map<String, OptimizedCode> compiledCode = new HashMap<>();
    private boolean enabled;

    public JITCompiler(Profiler profiler) {
        this.profiler = profiler;
        this.enabled = true;
    }

    /**
     * Компилирует горячую функцию
     */
    public OptimizedCode compile(String functionName, Bytecode bytecode, int startAddress, int endAddress) {
        if (!enabled) return null;

        // Проверяем, уже скомпилирована ли
        if (compiledCode.containsKey(functionName)) {
            return compiledCode.get(functionName);
        }

        System.err.println("[JIT] Compiling hot function: " + functionName);

        // Извлекаем инструкции функции
        List<Instruction> instructions = extractInstructions(bytecode, startAddress, endAddress);

        // Применяем оптимизации
        instructions = optimizeConstantFolding(instructions);
        instructions = optimizeDeadCode(instructions);
        instructions = optimizeSimpleLoops(instructions);

        OptimizedCode optimized = new OptimizedCode(functionName, instructions);
        compiledCode.put(functionName, optimized);

        return optimized;
    }

    /**
     * Извлекает инструкции из диапазона адресов
     */
    private List<Instruction> extractInstructions(Bytecode bytecode, int start, int end) {
        List<Instruction> instructions = new ArrayList<>();
        for (int i = start; i < end && i < bytecode.size(); i++) {
            instructions.add(bytecode.getInstruction(i));
        }
        return instructions;
    }

    /**
     * Оптимизация: Constant Folding
     * Вычисляет константные выражения на этапе компиляции
     */
    private List<Instruction> optimizeConstantFolding(List<Instruction> instructions) {
        List<Instruction> optimized = new ArrayList<>();
        Stack<Object> constantStack = new Stack<>();
        int optimizationsApplied = 0;

        for (int i = 0; i < instructions.size(); i++) {
            Instruction instr = instructions.get(i);
            Opcode op = instr.getOpcode();

            // Отслеживаем константы
            if (op == Opcode.LDC_INT) {
                constantStack.push(instr.getParametersAsInt4());
                optimized.add(instr);
            }
            // Оптимизируем простые арифметические операции с константами
            else if ((op == Opcode.ADD || op == Opcode.SUB || op == Opcode.MUL)
                    && constantStack.size() >= 2
                    && constantStack.peek() instanceof Integer
                    && constantStack.get(constantStack.size() - 2) instanceof Integer) {

                int b = (Integer) constantStack.pop();
                int a = (Integer) constantStack.pop();
                int result = switch (op) {
                    case ADD -> a + b;
                    case SUB -> a - b;
                    case MUL -> a * b;
                    default -> 0;
                };

                // Заменяем две константы и операцию на одну константу
                optimized.remove(optimized.size() - 1); // Удаляем LDC b
                optimized.remove(optimized.size() - 1); // Удаляем LDC a
                optimized.add(Instruction.ldcInt(result)); // Добавляем результат
                constantStack.push(result);
                optimizationsApplied++;
            } else {
                optimized.add(instr);
                // Сбрасываем стек для безопасности
                if (op != Opcode.LDC_INT && op != Opcode.LDC_LONG && op != Opcode.LDC_STRING) {
                    constantStack.clear();
                }
            }
        }

        if (optimizationsApplied > 0) {
            System.err.println("[JIT]   Constant folding: " + optimizationsApplied + " optimizations");
        }

        return optimized;
    }

    /**
     * Оптимизация: Dead Code Elimination
     * Удаляет недостижимый код после безусловных переходов и возвратов
     */
    private List<Instruction> optimizeDeadCode(List<Instruction> instructions) {
        List<Instruction> optimized = new ArrayList<>();
        boolean skipUntilLabel = false;
        int removedCount = 0;

        for (Instruction instr : instructions) {
            Opcode op = instr.getOpcode();

            if (skipUntilLabel) {
                // Пропускаем код до следующей метки (jump target)
                // Упрощенно: пропускаем до следующего JMP_FALSE/JMP_TRUE/CALL
                if (op == Opcode.JMP_FALSE || op == Opcode.JMP_TRUE || op == Opcode.CALL) {
                    skipUntilLabel = false;
                    optimized.add(instr);
                } else {
                    removedCount++;
                }
            } else {
                optimized.add(instr);

                // После RET или безусловного JMP следующий код недостижим
                if (op == Opcode.RET || op == Opcode.RET_VALUE || op == Opcode.JMP) {
                    skipUntilLabel = true;
                }
            }
        }

        if (removedCount > 0) {
            System.err.println("[JIT]   Dead code elimination: " + removedCount + " instructions removed");
        }

        return optimized;
    }

    /**
     * Оптимизация: Простые циклы
     * Оптимизирует паттерн for (int i = 0; i < n; i++)
     */
    private List<Instruction> optimizeSimpleLoops(List<Instruction> instructions) {
        // Упрощенная оптимизация - просто помечаем циклы для ускоренного выполнения
        // В реальном JIT здесь была бы развертка цикла или векторизация
        return instructions;
    }

    /**
     * Получает скомпилированный код
     */
    public OptimizedCode getCompiledCode(String functionName) {
        return compiledCode.get(functionName);
    }

    /**
     * Проверяет, скомпилирована ли функция
     */
    public boolean isCompiled(String functionName) {
        return compiledCode.containsKey(functionName);
    }

    /**
     * Очищает кэш скомпилированного кода
     */
    public void clearCache() {
        compiledCode.clear();
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Получает статистику JIT компиляции
     */
    public String getStatistics() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== JIT Compiler Statistics ===\n");
        sb.append(String.format("Compiled functions: %d\n", compiledCode.size()));
        sb.append(String.format("Status: %s\n\n", enabled ? "Enabled" : "Disabled"));

        if (!compiledCode.isEmpty()) {
            sb.append("Compiled Code:\n");
            for (Map.Entry<String, OptimizedCode> entry : compiledCode.entrySet()) {
                sb.append("  ").append(entry.getKey()).append(": ");
                sb.append(entry.getValue().getInstructions().size()).append(" instructions\n");
            }
        }

        return sb.toString();
    }
}
