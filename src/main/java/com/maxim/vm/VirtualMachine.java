package com.maxim.vm;

import com.maxim.bytecode.Bytecode;
import com.maxim.bytecode.FunctionMetadata;
import com.maxim.bytecode.Instruction;
import com.maxim.bytecode.Opcode;
import com.maxim.exception.VMException;
import com.maxim.jit.JITCompiler;
import com.maxim.jit.MemoizationCache;
import com.maxim.jit.OptimizedCode;
import com.maxim.jit.Profiler;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Stack;

/**
 * Stack-based виртуальная машина для выполнения байткода.
 * Архитектура:
 * - Operand Stack - стек операндов для вычислений
 * - Call Stack - стек вызовов для функций и локальных переменных
 * - Instruction Pointer (IP) - указатель на текущую инструкцию
 * - JIT Compiler - оптимизация горячего кода
 */
public class VirtualMachine {
    private static final int GC_THRESHOLD = 10000; // Порог для запуска сборщика мусора

    private final Bytecode bytecode;
    private final Stack<Object> operandStack = new Stack<>();
    private final Stack<CallFrame> callStack = new Stack<>();
    private final CallFrame globalFrame; // Глобальный фрейм для переменных вне функций
    private final Heap heap = new Heap(); // Куча для динамических объектов
    private final Profiler profiler; // Профилировщик для JIT
    private final JITCompiler jitCompiler; // JIT компилятор
    private final MemoizationCache memoCache; // Кеш для мемоизации
    private final boolean jitEnabled;
    private int ip = 0; // Instruction pointer

    // Для мемоизации: отслеживаем вызовы функций
    private String lastCalledFunction = null;
    private List<Object> lastFunctionArgs = null;

    // Кеш для проверки массивов в параметрах функций
    private final Map<String, Boolean> functionHasArraysCache = new HashMap<>();

    // Отслеживание эффективности мемоизации
    private final Map<String, Integer> memoizationHits = new HashMap<>();
    private final Map<String, Integer> memoizationMisses = new HashMap<>();
    private final Map<String, Boolean> memoizationEnabled = new HashMap<>();
    private static final int MEMOIZATION_EVALUATION_COUNT = 50; // Оценить после 50 вызовов
    private static final double MEMOIZATION_MIN_HIT_RATE = 0.05; // Минимум 5% hit rate

    public VirtualMachine(Bytecode bytecode) {
        this(bytecode, true); // JIT включен по умолчанию
    }

    public VirtualMachine(Bytecode bytecode, boolean enableJIT) {
        this(bytecode, enableJIT, 3, 10000); // Агрессивные пороги: JIT=3, GC=10000
    }
    
    public VirtualMachine(Bytecode bytecode, boolean enableJIT, int jitThreshold, int gcThreshold) {
        this.bytecode = bytecode;
        this.globalFrame = new CallFrame(0, 256);
        this.jitEnabled = enableJIT;
        this.profiler = new Profiler(jitThreshold); // Настраиваемый порог для JIT
        this.jitCompiler = new JITCompiler(profiler);
        this.memoCache = new MemoizationCache(); // Кеш для мемоизации

        if (enableJIT) {
            // Регистрируем все функции для профилирования
            for (FunctionMetadata func : bytecode.getFunctions()) {
                profiler.registerFunction(func.name(), func.startAddress(),
                    func.startAddress() + 100); // Примерная длина
            }

            // Примечание: Оптимизация глобального кода отключена
            // Для максимальной производительности оборачивайте код в функции
        } else {
            // Если JIT выключен, то и мемоизация тоже
            memoCache.setEnabled(false);
        }
    }

    /**
     * Запустить выполнение программы
     */
    public void execute() {
        try {
            while (ip < bytecode.size()) {
                Instruction instr = bytecode.getInstruction(ip);
                ip++;
                executeInstruction(instr);
            }
        } catch (VMException e) {
            System.err.println("Runtime error at IP=" + (ip - 1) + ": " + e.getMessage());
            throw e;
        }
    }

    /**
     * Выполнить одну инструкцию
     */
    private void executeInstruction(Instruction instr) {
        Opcode opcode = instr.getOpcode();

        switch (opcode) {
            // === Загрузка констант ===
            case LDC_INT -> {
                int value = instr.getParametersAsInt4();
                operandStack.push(value);
            }
            case LDC_LONG -> {
                long value = instr.getParametersAsLong8();
                operandStack.push(value);
            }
            case LDC_STRING -> {
                int index = instr.getParametersAsInt2();
                String value = bytecode.getStringConstant(index);
                operandStack.push(value);
            }
            case LDC_TRUE -> operandStack.push(true);
            case LDC_FALSE -> operandStack.push(false);

            // === Переменные ===
            case LOAD -> {
                int index = instr.getParametersAsInt2();
                Object value = getCurrentFrame().getLocalVariable(index);
                operandStack.push(value);
            }
            case STORE -> {
                int index = instr.getParametersAsInt2();
                Object value = operandStack.pop();
                getCurrentFrame().setLocalVariables(index, value);
            }

            // === Арифметические операции ===
            case ADD -> binaryNumericOp((a, b) -> {
                if (a instanceof Long || b instanceof Long) {
                    return toLong(a) + toLong(b);
                }
                return (Integer) a + (Integer) b;
            });
            case SUB -> binaryNumericOp((a, b) -> {
                if (a instanceof Long || b instanceof Long) {
                    return toLong(a) - toLong(b);
                }
                return (Integer) a - (Integer) b;
            });
            case MUL -> binaryNumericOp((a, b) -> {
                if (a instanceof Long || b instanceof Long) {
                    return toLong(a) * toLong(b);
                }
                return (Integer) a * (Integer) b;
            });
            case DIV -> {
                Object bObj = operandStack.pop();
                Object aObj = operandStack.pop();
                if (aObj instanceof Long || bObj instanceof Long) {
                    long a = toLong(aObj);
                    long b = toLong(bObj);
                    if (b == 0) throw new VMException("Division by zero");
                    operandStack.push(a / b);
                } else {
                    int a = (Integer) aObj;
                    int b = (Integer) bObj;
                    if (b == 0) throw new VMException("Division by zero");
                    operandStack.push(a / b);
                }
            }
            case MOD -> {
                int b = popInt();
                int a = popInt();
                if (b == 0) {
                    throw new VMException("Modulo by zero");
                }
                operandStack.push(a % b);
            }

            // === Логические операции ===
            case NOT -> {
                boolean value = popBool();
                operandStack.push(!value);
            }
            case AND -> {
                boolean b = popBool();
                boolean a = popBool();
                operandStack.push(a && b);
            }
            case OR -> {
                boolean b = popBool();
                boolean a = popBool();
                operandStack.push(a || b);
            }

            // === Операции сравнения ===
            case EQ -> compareOp(Object::equals);
            case NE -> compareOp((a, b) -> !a.equals(b));
            case LT -> compareNumericOp((a, b) -> a < b);
            case LE -> compareNumericOp((a, b) -> a <= b);
            case GT -> compareNumericOp((a, b) -> a > b);
            case GE -> compareNumericOp((a, b) -> a >= b);

            // === Управление потоком ===
            case JMP -> {
                ip = instr.getParametersAsInt2();
            }
            case JMP_FALSE -> {
                int offset = instr.getParametersAsInt2();
                boolean condition = popBool();
                if (!condition) {
                    ip = offset;
                }
            }
            case JMP_TRUE -> {
                int offset = instr.getParametersAsInt2();
                boolean condition = popBool();
                if (condition) {
                    ip = offset;
                }
            }

            // === Вызовы функций ===
            case CALL -> {
                int functionIndex = instr.getParametersAsInt2();
                FunctionMetadata func = bytecode.getFunctionByIndex(functionIndex);

                // JIT: Мемоизация + Профилирование
                if (jitEnabled) {
                    // Проверяем, есть ли массивы в параметрах (с кешированием)
                    Boolean hasArrayParamsCached = functionHasArraysCache.get(func.name());
                    boolean hasArrayParams;

                    if (hasArrayParamsCached == null) {
                        // Первый вызов - проверяем и кешируем
                        hasArrayParams = hasArrayParameters(func.parameterCount());
                        functionHasArraysCache.put(func.name(), hasArrayParams);
                    } else {
                        hasArrayParams = hasArrayParamsCached;
                    }

                    if (!hasArrayParams) {
                        // Проверяем, не отключена ли мемоизация для этой функции
                        Boolean memoEnabled = memoizationEnabled.get(func.name());
                        if (memoEnabled == null) {
                            memoEnabled = true; // По умолчанию включена
                            memoizationEnabled.put(func.name(), true);
                        }

                        if (memoEnabled) {
                            // МЕМОИЗАЦИЯ только для функций БЕЗ массивов
                            List<Object> args = collectFunctionArgs(func.parameterCount());
                            Object cachedResult = memoCache.get(func.name(), args);

                            if (cachedResult != null) {
                                // CACHE HIT! Удаляем аргументы и возвращаем результат
                                int hits = memoizationHits.getOrDefault(func.name(), 0) + 1;
                                memoizationHits.put(func.name(), hits);

                                for (int i = 0; i < func.parameterCount(); i++) {
                                    operandStack.pop();
                                }
                                operandStack.push(cachedResult);
                            } else {
                                // CACHE MISS
                                int misses = memoizationMisses.getOrDefault(func.name(), 0) + 1;
                                memoizationMisses.put(func.name(), misses);

                                int hits = memoizationHits.getOrDefault(func.name(), 0);
                                int total = hits + misses;

                                // После N вызовов проверяем hit rate
                                if (total >= MEMOIZATION_EVALUATION_COUNT) {
                                    double hitRate = (double) hits / total;
                                    if (hitRate < MEMOIZATION_MIN_HIT_RATE) {
                                        // Hit rate слишком низкий - отключаем мемоизацию
                                        memoizationEnabled.put(func.name(), false);
                                    }
                                }

                                lastCalledFunction = func.name();
                                lastFunctionArgs = new ArrayList<>(args);

                                profiler.recordFunctionCall(func.name());

                                // Проверить, стала ли функция горячей
                                if (profiler.isHot(func.name()) && !jitCompiler.isCompiled(func.name())) {
                                    jitCompiler.compile(
                                        func.name(),
                                        bytecode,
                                        func.startAddress(),
                                        func.startAddress() + 100
                                    );
                                }

                                callFunction(func);
                            }
                        } else {
                            // Мемоизация отключена - просто вызываем
                            profiler.recordFunctionCall(func.name());

                            // Проверить, стала ли функция горячей
                            if (profiler.isHot(func.name()) && !jitCompiler.isCompiled(func.name())) {
                                jitCompiler.compile(
                                    func.name(),
                                    bytecode,
                                    func.startAddress(),
                                    func.startAddress() + 100
                                );
                            }

                            callFunction(func);
                        }
                    } else {
                        // Функции с массивами - БЕЗ мемоизации, но С профилированием и оптимизацией
                        profiler.recordFunctionCall(func.name());

                        // Проверить, стала ли функция горячей
                        if (profiler.isHot(func.name()) && !jitCompiler.isCompiled(func.name())) {
                            jitCompiler.compile(
                                func.name(),
                                bytecode,
                                func.startAddress(),
                                func.startAddress() + 100
                            );
                        }

                        callFunction(func);
                    }
                } else {
                    callFunction(func);
                }
            }
            case RET -> {
                returnFromFunction();
            }
            case RET_VALUE -> {
                Object returnValue = operandStack.pop();

                // JIT: Кешируем результат функции
                if (jitEnabled && lastCalledFunction != null && lastFunctionArgs != null) {
                    memoCache.put(lastCalledFunction, lastFunctionArgs, returnValue);
                    lastCalledFunction = null;
                    lastFunctionArgs = null;
                }

                returnFromFunction();
                operandStack.push(returnValue);
            }

            // === Работа со стеком ===
            case POP -> operandStack.pop();
            case DUP -> {
                Object value = operandStack.peek();
                operandStack.push(value);
            }

            // === Работа с массивами ===
            case NEW_ARRAY -> {
                // Размер берется из параметров инструкции, а не из стека
                int size = instr.getParametersAsInt2();
                if (size < 0) {
                    throw new VMException("Array size cannot be negative: " + size);
                }
                ArrayObject array = heap.allocate(new ArrayObject(size));
                operandStack.push(array);
            }
            case NEW_ARRAY_DYN -> {
                // Размер берется из стека
                int size = popInt();
                if (size < 0) {
                    throw new VMException("Array size cannot be negative: " + size);
                }
                ArrayObject array = heap.allocate(new ArrayObject(size));
                operandStack.push(array);
            }
            case ARRAY_LOAD -> {
                int index = popInt();
                Object arrayObj = operandStack.pop();
                if (!(arrayObj instanceof ArrayObject array)) {
                    throw new VMException("Type error: expected array, got " + arrayObj.getClass().getSimpleName());
                }
                Object value = array.get(index);
                operandStack.push(value);
            }
            case ARRAY_STORE -> {
                Object value = operandStack.pop();
                int index = popInt();
                Object arrayObj = operandStack.pop();
                if (!(arrayObj instanceof ArrayObject array)) {
                    throw new VMException("Type error: expected array, got " + arrayObj.getClass().getSimpleName());
                }
                array.set(index, value);
            }
            case ARRAY_LENGTH -> {
                Object arrayObj = operandStack.pop();
                if (!(arrayObj instanceof ArrayObject array)) {
                    throw new VMException("Type error: expected array, got " + arrayObj.getClass().getSimpleName());
                }
                operandStack.push(array.getLength());
            }
            case ARRAY_SWAP -> {
                int j = popInt();
                int i = popInt();
                Object arrayObj = operandStack.pop();
                if (!(arrayObj instanceof ArrayObject array)) {
                    throw new VMException("Type error: expected array, got " + arrayObj.getClass().getSimpleName());
                }
                // Оптимизированная swap операция
                Object temp = array.get(i);
                array.set(i, array.get(j));
                array.set(j, temp);
            }

            // === Встроенные функции ===
            case PRINT -> {
                Object value = operandStack.pop();
                System.out.println(value);
            }

            default -> throw new VMException("Unknown opcode: " + opcode);
        }
        // Запустить GC если куча слишком большая
        if (heap.size() >= GC_THRESHOLD) {
            runGarbageCollector();
        }
    }

    /**
     * Проверить, содержат ли параметры функции массивы
     * Массивы изменяемы, поэтому мемоизация для них не эффективна
     */
    private boolean hasArrayParameters(int paramCount) {
        if (paramCount == 0) return false;

        int stackSize = operandStack.size();
        for (int i = stackSize - paramCount; i < stackSize; i++) {
            Object arg = operandStack.get(i);
            if (arg instanceof ArrayObject) {
                return true;
            }
        }
        return false;
    }

    /**
     * Собрать аргументы функции со стека БЕЗ их удаления
     * Используется для мемоизации
     */
    private List<Object> collectFunctionArgs(int paramCount) {
        List<Object> args = new ArrayList<>(paramCount);
        // Копируем аргументы со стека (последние N элементов)
        int stackSize = operandStack.size();
        for (int i = stackSize - paramCount; i < stackSize; i++) {
            args.add(operandStack.get(i));
        }
        return args;
    }

    /**
     * Вызвать функцию
     */
    private void callFunction(FunctionMetadata func) {
        // Создать новый фрейм для функции
        CallFrame frame = new CallFrame(ip, func.localVariableCount());

        // Снять параметры со стека в обратном порядке
        Object[] params = new Object[func.parameterCount()];
        for (int i = func.parameterCount() - 1; i >= 0; i--) {
            params[i] = operandStack.pop();
        }

        // Сохранить параметры как локальные переменные
        for (int i = 0; i < params.length; i++) {
            frame.setLocalVariables(i, params[i]);
        }

        callStack.push(frame);

        // Перейти к началу функции
        ip = func.startAddress();
    }

    /**
     * Вернуться из функции
     */
    private void returnFromFunction() {
        if (callStack.isEmpty()) {
            throw new VMException("Call stack underflow - return without call");
        }

        CallFrame frame = callStack.pop();
        ip = frame.getReturnAddress();
    }

    /**
     * Получить текущий фрейм вызова
     */
    private CallFrame getCurrentFrame() {
        // Если в функции - вернуть фрейм функции, иначе глобальный
        if (callStack.isEmpty()) {
            return globalFrame;
        }
        return callStack.peek();
    }

    /**
     * Бинарная целочисленная операция
     */
    private void binaryIntOp(IntBinaryOp op) {
        int b = popInt();
        int a = popInt();
        operandStack.push(op.apply(a, b));
    }

    /**
     * Бинарная числовая операция (поддерживает int и long)
     */
    private void binaryNumericOp(NumericBinaryOp op) {
        Object b = operandStack.pop();
        Object a = operandStack.pop();

        // Проверка типов - должны быть Integer или Long
        if (!(a instanceof Integer || a instanceof Long)) {
            throw new VMException("Type error: expected numeric type, got " + a.getClass().getSimpleName());
        }
        if (!(b instanceof Integer || b instanceof Long)) {
            throw new VMException("Type error: expected numeric type, got " + b.getClass().getSimpleName());
        }

        operandStack.push(op.apply(a, b));
    }

    /**
     * Конвертировать в long
     */
    private long toLong(Object obj) {
        if (obj instanceof Long) {
            return (Long) obj;
        } else if (obj instanceof Integer) {
            return ((Integer) obj).longValue();
        }
        throw new VMException("Cannot convert to long: " + obj.getClass().getSimpleName());
    }

    /**
     * Операция сравнения целых чисел
     */
    private void compareIntOp(IntCompareOp op) {
        int b = popInt();
        int a = popInt();
        operandStack.push(op.compare(a, b));
    }

    /**
     * Операция сравнения числовых значений (поддерживает int и long)
     */
    private void compareNumericOp(NumericCompareOp op) {
        Object bObj = operandStack.pop();
        Object aObj = operandStack.pop();

        if (aObj instanceof Long || bObj instanceof Long) {
            long a = toLong(aObj);
            long b = toLong(bObj);
            operandStack.push(op.compare(a, b));
        } else {
            int a = (Integer) aObj;
            int b = (Integer) bObj;
            operandStack.push(op.compare(a, b));
        }
    }

    /**
     * Операция сравнения объектов
     */
    private void compareOp(ObjectCompareOp op) {
        Object b = operandStack.pop();
        Object a = operandStack.pop();
        operandStack.push(op.compare(a, b));
    }

    /**
     * Снять целое число со стека
     */

    /**
     * Запустить сборщик мусора (Mark-and-Sweep GC)
     */
    private void runGarbageCollector() {
        List<HeapObject> roots = new ArrayList<>();

        // Собрать корни из operand stack (только HeapObject)
        for (Object obj : operandStack) {
            if (obj instanceof HeapObject heapObject) {
                roots.add(heapObject);
            }
        }

        // Собрать корни из всех локальных переменных в call stack (только HeapObject)
        for (CallFrame frame : callStack) {
            for (int i = 0; i < frame.getLocalCount(); i++) {
                Object local = frame.getLocalVariableUnsafe(i);
                if (local instanceof HeapObject heapObject) {
                    roots.add(heapObject);
                }
            }
        }

        // Собрать корни из глобального фрейма (только HeapObject)
        for (int i = 0; i < globalFrame.getLocalCount(); i++) {
            Object local = globalFrame.getLocalVariableUnsafe(i);
            if (local instanceof HeapObject heapObject) {
                roots.add(heapObject);
            }
        }

        // Запустить GC
        heap.collectGarbage(roots);
    }

    private int popInt() {
        Object value = operandStack.pop();
        if (!(value instanceof Integer)) {
            throw new VMException("Type error: expected int, got " + value.getClass().getSimpleName());
        }
        return (Integer) value;
    }

    /**
     * Снять long число со стека
     */
    private long popLong() {
        Object value = operandStack.pop();
        if (!(value instanceof Long)) {
            throw new VMException("Type error: expected long, got " + value.getClass().getSimpleName());
        }
        return (Long) value;
    }

    /**
     * Снять строку со стека
     */
    private String popString() {
        Object value = operandStack.pop();
        if (!(value instanceof String)) {
            throw new VMException("Type error: expected string, got " + value.getClass().getSimpleName());
        }
        return (String) value;
    }

    /**
     * Оптимизировать глобальный байткод при запуске с JIT
     */
    private void optimizeGlobalCode() {
        try {
            // Применяем только безопасные оптимизации (без dead code elimination)
            List<Instruction> instructions = bytecode.getInstructions();
            List<Instruction> optimized = jitCompiler.optimizeSafely(instructions);

            // Заменяем оригинальные инструкции на оптимизированные
            bytecode.replaceInstructions(optimized);

            System.err.println("[JIT] Global code optimized");
        } catch (Exception e) {
            // Если оптимизация не удалась, просто игнорируем
            System.err.println("[JIT] Warning: Global code optimization failed: " + e.getMessage());
        }
    }

    /**
     * Снять boolean со стека
     */
    private boolean popBool() {
        Object value = operandStack.pop();
        if (!(value instanceof Boolean)) {
            throw new VMException("Type error: expected boolean, got " + value.getClass().getSimpleName());
        }
        return (Boolean) value;
    }

    /**
     * Снять массив со стека
     */
    private Object[] popArray() {
        Object value = operandStack.pop();
        if (!(value instanceof Object[])) {
            throw new VMException("Type error: expected array, got " + value.getClass().getSimpleName());
        }
        return (Object[]) value;
    }

    // === Функциональные интерфейсы ===

    @FunctionalInterface
    private interface IntBinaryOp {
        int apply(int a, int b);
    }

    @FunctionalInterface
    private interface NumericBinaryOp {
        Object apply(Object a, Object b);
    }

    @FunctionalInterface
    private interface IntCompareOp {
        boolean compare(int a, int b);
    }

    @FunctionalInterface
    private interface NumericCompareOp {
        boolean compare(long a, long b);
    }

    @FunctionalInterface
    private interface ObjectCompareOp {
        boolean compare(Object a, Object b);
    }
    
    /**
     * Получить общее время JIT-компиляции в наносекундах
     */
    public long getJitCompilationTimeNanos() {
        return jitCompiler.getTotalCompilationTimeNanos();
    }
    
    /**
     * Получить JIT компилятор (для тестирования и статистики)
     */
    public JITCompiler getJitCompiler() {
        return jitCompiler;
    }
    
    /**
     * Получить профайлер (для тестирования и статистики)
     */
    public Profiler getProfiler() {
        return profiler;
    }
}
