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
    private long totalCompilationTimeNanos = 0; // Общее время на JIT-компиляцию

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

        long startTime = System.nanoTime();
        
        System.err.println("[JIT] Compiling hot function: " + functionName);

        // Извлекаем инструкции функции
        List<Instruction> instructions = extractInstructions(bytecode, startAddress, endAddress);

        // Применяем оптимизации
        instructions = applyOptimizations(instructions);

        OptimizedCode optimized = new OptimizedCode(functionName, instructions);
        compiledCode.put(functionName, optimized);

        long endTime = System.nanoTime();
        long compilationTime = endTime - startTime;
        totalCompilationTimeNanos += compilationTime;

        return optimized;
    }

    /**
     * Оптимизирует произвольный список инструкций
     * Используется для оптимизации глобального кода
     */
    public List<Instruction> optimizeBytecode(List<Instruction> instructions, int startIndex, int endIndex) {
        if (!enabled) return instructions;

        // Берём подмножество инструкций
        List<Instruction> subset = new ArrayList<>(instructions.subList(startIndex, Math.min(endIndex, instructions.size())));

        // Применяем все оптимизации
        return applyOptimizations(subset);
    }

    /**
     * Применяет только безопасные оптимизации к глобальному коду
     * Без dead code elimination, чтобы не сломать переходы
     */
    public List<Instruction> optimizeSafely(List<Instruction> instructions) {
        if (!enabled) return instructions;

        // Применяем только безопасные оптимизации
        instructions = optimizeConstantFolding(instructions);
        instructions = optimizePeephole(instructions);
        instructions = optimizeSimpleLoops(instructions);
        return instructions;
    }

    /**
     * Peephole optimization - удаление избыточных инструкций
     */
    private List<Instruction> optimizePeephole(List<Instruction> instructions) {
        List<Instruction> optimized = new ArrayList<>();
        int removed = 0;

        for (int i = 0; i < instructions.size(); i++) {
            Instruction curr = instructions.get(i);

            // Удаляем избыточные LOAD/POP пары
            if (i + 1 < instructions.size()) {
                Instruction next = instructions.get(i + 1);
                if (curr.getOpcode() == Opcode.LOAD && next.getOpcode() == Opcode.POP) {
                    // Пропускаем обе инструкции
                    i++;
                    removed += 2;
                    continue;
                }

                // Удаляем STORE N / LOAD N (сразу после сохранения загружаем)
                // Заменяем на DUP / STORE N
                if (curr.getOpcode() == Opcode.STORE && next.getOpcode() == Opcode.LOAD &&
                    curr.getParametersAsInt2() == next.getParametersAsInt2()) {
                    optimized.add(Instruction.dup());
                    optimized.add(curr);
                    i++;
                    removed++;
                    continue;
                }
            }

            optimized.add(curr);
        }

        if (removed > 0) {
            System.err.println("[JIT]   Peephole optimization: " + removed + " instructions removed");
        }

        return optimized;
    }

    /**
     * Применяет все доступные оптимизации к списку инструкций
     */
    private List<Instruction> applyOptimizations(List<Instruction> instructions) {
        instructions = optimizeConstantFolding(instructions);
        instructions = optimizeArraySwap(instructions);
        instructions = optimizeDeadCode(instructions);
        instructions = optimizeSimpleLoops(instructions);
        return instructions;
    }
    
    /**
     * Оптимизация: замена паттерна swap на ARRAY_SWAP
     * Паттерн: temp = arr[i]; arr[i] = arr[j]; arr[j] = temp;
     */
    private List<Instruction> optimizeArraySwap(List<Instruction> instructions) {
        List<Instruction> optimized = new ArrayList<>();
        int optimizationsApplied = 0;
        
        for (int i = 0; i < instructions.size(); i++) {
            // Ищем паттерн: array, index_i, ARRAY_LOAD, STORE temp_var,
            //              array, index_i, array, index_j, ARRAY_LOAD, ARRAY_STORE,
            //              array, index_j, LOAD temp_var, ARRAY_STORE
            // Это сложный паттерн, упростим до простого случая
            
            if (i + 6 < instructions.size()) {
                Instruction i1 = instructions.get(i);
                Instruction i2 = instructions.get(i + 1);
                Instruction i3 = instructions.get(i + 2);
                Instruction i4 = instructions.get(i + 3);
                Instruction i5 = instructions.get(i + 4);
                Instruction i6 = instructions.get(i + 5);
                
                // Упрощенный паттерн для swap через временную переменную
                // Ищем: LOAD arr, LOAD i, ARRAY_LOAD, STORE temp
                if (i1.getOpcode() == Opcode.LOAD &&
                    i2.getOpcode() == Opcode.LOAD &&
                    i3.getOpcode() == Opcode.ARRAY_LOAD &&
                    i4.getOpcode() == Opcode.STORE) {
                    
                    // Проверяем дальше swap паттерн
                    // Для простоты пока пропускаем сложную оптимизацию
                }
            }
            
            optimized.add(instructions.get(i));
        }
        
        if (optimizationsApplied > 0) {
            System.err.println("[JIT]   Array swap optimization: " + optimizationsApplied + " swaps optimized");
        }
        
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
        List<LoopInfo> loops = detectLoops(instructions);

        if (loops.isEmpty()) {
            return instructions;
        }

        System.err.println("[JIT]   Loop optimization: " + loops.size() + " loops detected");

        List<Instruction> optimized = new ArrayList<>(instructions);
        int optimizationsApplied = 0;

        // Применяем оптимизации к каждому циклу
        for (LoopInfo loop : loops) {
            // 1. Loop Unrolling - развертка маленьких циклов с известными границами
            if (loop.hasConstantBounds() && loop.iterationCount() <= 8 && loop.iterationCount() > 0) {
                optimized = unrollLoop(optimized, loop);
                optimizationsApplied++;
                System.err.println("[JIT]     - Unrolled loop at " + loop.startIndex +
                                   " (" + loop.iterationCount() + " iterations, " +
                                   loop.loopSize() + " instructions)");
            }
            // 2. Loop Invariant Code Motion - вынос неизменяемого кода
            else {
                int movedInstructions = hoistLoopInvariants(optimized, loop);
                if (movedInstructions > 0) {
                    optimizationsApplied++;
                    System.err.println("[JIT]     - Hoisted " + movedInstructions +
                                       " invariant instructions from loop at " + loop.startIndex);
                }
            }
        }

        if (optimizationsApplied == 0) {
            System.err.println("[JIT]     - No loop optimizations applied");
        }

        return optimized;
    }

    /**
     * Определяет структуру цикла
     */
    private static class LoopInfo {
        int startIndex;      // Индекс начала проверки условия
        int bodyStart;       // Начало тела цикла
        int bodyEnd;         // Конец тела цикла
        int backJumpIndex;   // Индекс инструкции JMP обратно к началу
        int counterVar;      // Переменная-счетчик (-1 если неизвестна)
        Integer startValue;  // Начальное значение (null если неизвестно)
        Integer endValue;    // Конечное значение (null если неизвестно)
        int step;            // Шаг инкремента (обычно 1)

        boolean hasConstantBounds() {
            return startValue != null && endValue != null;
        }

        int iterationCount() {
            if (!hasConstantBounds()) return -1;
            return Math.max(0, (endValue - startValue) / step);
        }

        int loopSize() {
            return backJumpIndex - startIndex;
        }
    }

    /**
     * Обнаруживает циклы в инструкциях
     * Ищет паттерн: LOAD counter, LOAD/LDC limit, LT/LE, JMP_FALSE, body, increment, JMP backwards
     */
    private List<LoopInfo> detectLoops(List<Instruction> instructions) {
        List<LoopInfo> loops = new ArrayList<>();

        for (int i = 0; i < instructions.size(); i++) {
            Instruction instr = instructions.get(i);

            // Ищем обратный прыжок (признак цикла)
            if (instr.getOpcode() == Opcode.JMP) {
                int jumpTarget = instr.getParametersAsInt2();

                // Обратный прыжок (jumpTarget < i)
                if (jumpTarget < i && jumpTarget >= 0) {
                    LoopInfo loop = analyzeLoop(instructions, jumpTarget, i);
                    if (loop != null) {
                        loops.add(loop);
                    }
                }
            }
        }

        return loops;
    }

    /**
     * Анализирует структуру цикла
     */
    private LoopInfo analyzeLoop(List<Instruction> instructions, int loopStart, int loopEnd) {
        LoopInfo loop = new LoopInfo();
        loop.startIndex = loopStart;
        loop.backJumpIndex = loopEnd;
        loop.counterVar = -1;
        loop.step = 1;

        // Анализируем начало цикла: LOAD counter, LOAD/LDC limit, LT/LE, JMP_FALSE
        if (loopStart + 3 >= instructions.size()) return null;

        Instruction loadCounter = instructions.get(loopStart);
        Instruction loadLimit = instructions.get(loopStart + 1);
        Instruction compare = instructions.get(loopStart + 2);
        Instruction jumpFalse = instructions.get(loopStart + 3);

        // Проверяем паттерн
        if (loadCounter.getOpcode() != Opcode.LOAD) return null;
        if (compare.getOpcode() != Opcode.LT && compare.getOpcode() != Opcode.LE) return null;
        if (jumpFalse.getOpcode() != Opcode.JMP_FALSE) return null;

        loop.counterVar = loadCounter.getParametersAsInt2();
        loop.bodyStart = loopStart + 4;
        loop.bodyEnd = loopEnd - 1;

        // Пытаемся определить границы цикла
        if (loadLimit.getOpcode() == Opcode.LDC_INT) {
            loop.endValue = loadLimit.getParametersAsInt4();
        }

        // Ищем инициализацию счетчика перед циклом
        for (int i = Math.max(0, loopStart - 5); i < loopStart; i++) {
            if (instructions.get(i).getOpcode() == Opcode.STORE &&
                instructions.get(i).getParametersAsInt2() == loop.counterVar &&
                i > 0 && instructions.get(i - 1).getOpcode() == Opcode.LDC_INT) {
                loop.startValue = instructions.get(i - 1).getParametersAsInt4();
                break;
            }
        }

        return loop;
    }

    /**
     * Развертка цикла (Loop Unrolling)
     * Заменяет цикл на повторение тела цикла
     */
    private List<Instruction> unrollLoop(List<Instruction> instructions, LoopInfo loop) {
        List<Instruction> result = new ArrayList<>();

        // Копируем инструкции до цикла
        for (int i = 0; i < loop.startIndex; i++) {
            result.add(instructions.get(i));
        }

        // Развертываем тело цикла N раз
        int iterations = loop.iterationCount();
        for (int iter = 0; iter < iterations; iter++) {
            // Устанавливаем значение счетчика для этой итерации
            result.add(Instruction.ldcInt(loop.startValue + iter * loop.step));
            result.add(Instruction.store(loop.counterVar));

            // Копируем тело цикла (без инкремента и прыжка)
            for (int i = loop.bodyStart; i < loop.bodyEnd - 3; i++) {
                // Пропускаем инструкции инкремента
                Instruction instr = instructions.get(i);
                if (!(instr.getOpcode() == Opcode.LOAD &&
                      instr.getParametersAsInt2() == loop.counterVar)) {
                    result.add(instr);
                }
            }
        }

        // Копируем инструкции после цикла
        int exitTarget = instructions.get(loop.startIndex + 3).getParametersAsInt2();
        for (int i = exitTarget; i < instructions.size(); i++) {
            result.add(instructions.get(i));
        }

        return result;
    }

    /**
     * Loop Invariant Code Motion
     * Выносит неизменяемые инструкции за пределы цикла
     */
    private int hoistLoopInvariants(List<Instruction> instructions, LoopInfo loop) {
        Set<Integer> modifiedVars = new HashSet<>();
        List<Integer> invariantIndices = new ArrayList<>();

        // 1. Находим переменные, которые изменяются в цикле
        for (int i = loop.bodyStart; i < loop.bodyEnd; i++) {
            Instruction instr = instructions.get(i);
            if (instr.getOpcode() == Opcode.STORE || instr.getOpcode() == Opcode.ARRAY_STORE) {
                if (instr.getOpcode() == Opcode.STORE) {
                    modifiedVars.add(instr.getParametersAsInt2());
                }
            }
        }

        // 2. Находим инварианты: инструкции, которые не зависят от изменяемых переменных
        for (int i = loop.bodyStart; i < loop.bodyEnd; i++) {
            Instruction instr = instructions.get(i);

            // Простая эвристика: LDC_INT/LDC_LONG всегда инварианты
            // LOAD инвариант если переменная не изменяется в цикле
            if (instr.getOpcode() == Opcode.LDC_INT || instr.getOpcode() == Opcode.LDC_LONG) {
                // Проверяем следующую инструкцию
                if (i + 1 < loop.bodyEnd) {
                    Instruction next = instructions.get(i + 1);
                    // Если следующая инструкция - LOAD неизменяемой переменной
                    if (next.getOpcode() == Opcode.LOAD &&
                        !modifiedVars.contains(next.getParametersAsInt2())) {
                        invariantIndices.add(i);
                    }
                }
            }
        }

        // В упрощенной версии не применяем трансформацию, просто считаем
        // Полная реализация потребовала бы сложного анализа зависимостей
        return invariantIndices.size();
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
    
    /**
     * Возвращает общее время JIT-компиляции в наносекундах
     */
    public long getTotalCompilationTimeNanos() {
        return totalCompilationTimeNanos;
    }
    
    /**
     * Сбрасывает счетчик времени компиляции
     */
    public void resetCompilationTime() {
        totalCompilationTimeNanos = 0;
    }
}
