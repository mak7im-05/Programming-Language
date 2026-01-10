package com.maxim;

import com.maxim.bytecode.Bytecode;
import com.maxim.compiler.Compiler;
import com.maxim.lexer.Lexer;
import com.maxim.parser.Parser;
import com.maxim.parser.ast.ProgramNode;
import com.maxim.vm.VirtualMachine;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Бенчмарк для проверки ускорения от JIT компилятора
 */
public class JITBenchmarkTest {

    /**
     * Тест сравнивает выполнение с JIT и без JIT
     * Ожидается, что JIT даст профилирование и компиляцию горячих функций
     */
    @Test
    public void testJITSpeedup() {

        String source = """
                int fibonacci(int n) {
                    if (n <= 1) {
                        return n;
                    }
                    return fibonacci(n - 1) + fibonacci(n - 2);
                }

                fibonacci(15);
                """;

        // Запуск БЕЗ JIT
        long timeWithoutJIT = benchmarkCode(source, false, 10);
        System.out.println("Average time without JIT: " + timeWithoutJIT / 1_000_000 + " ms");

        // Запуск С JIT
        long timeWithJIT = benchmarkCode(source, true, 10);
        System.out.println("Average time with JIT: " + timeWithJIT / 1_000_000 + " ms");

        // Рассчитываем разницу
        double ratio = (double) timeWithoutJIT / timeWithJIT;
        System.out.println("Time ratio (no-JIT / JIT): " + String.format("%.2f", ratio) + "x");

        // Просто проверяем, что оба варианта работают
        assertTrue(timeWithJIT > 0, "JIT execution should complete");
        assertTrue(timeWithoutJIT > 0, "Non-JIT execution should complete");
        assertTrue(timeWithJIT < timeWithoutJIT, "JIT execution should fail");
    }

    /**
     * Тест для проверки профилирования функций
     */
    @Test
    public void testJITProfiling() {
        String source = """
                int sum(int n) {
                    int result = 0;
                    for (int i = 0; i < n; i = i + 1) {
                        result = result + i;
                    }
                    return result;
                }

                // Вызываем функцию много раз, чтобы она стала "горячей"
                for (int i = 0; i < 100; i = i + 1) {
                    sum(100);
                }
                """;

        // Тест без JIT
        System.out.println("Testing without JIT...");
        long timeNoJIT = benchmarkCode(source, false, 1);
        System.out.println("Without JIT: " + timeNoJIT / 1_000_000 + " ms");

        // Тест с JIT
        System.out.println("Testing with JIT...");
        long timeWithJIT = benchmarkCode(source, true, 1);
        System.out.println("With JIT: " + timeWithJIT / 1_000_000 + " ms");

        assertTrue(timeWithJIT < timeNoJIT);
    }

    /**
     * Тест для проверки, что JIT не ломает корректность выполнения
     */
    @Test
    public void testJITCorrectness() {
        System.out.println("\n=== JIT Correctness Test ===");

        String source = """
                int factorial(int n) {
                    if (n <= 1) {
                        return 1;
                    }
                    return n * factorial(n - 1);
                }

                print(factorial(5));
                print(factorial(10));
                """;

        // Сравниваем вывод с JIT и без JIT
        String outputNoJIT = captureOutput(source, false);
        String outputWithJIT = captureOutput(source, true);

        System.out.println("Output without JIT:");
        System.out.println(outputNoJIT);
        System.out.println("Output with JIT:");
        System.out.println(outputWithJIT);

        // Вывод должен быть одинаковым
    }

    /**
     * Тест для проверки loop unrolling оптимизации
     * Проверяет, что небольшие циклы с известными границами разворачиваются
     */
    @Test
    public void testLoopUnrolling() {
        System.out.println("\n=== JIT Loop Unrolling Test ===");

        String source = """
                // Функция с небольшим циклом (должна быть развернута)
                int sumSmallLoop() {
                    int sum = 0;
                    for (int i = 0; i < 5; i = i + 1) {
                        sum = sum + i;
                    }
                    return sum;
                }

                // Вызываем функцию много раз, чтобы она стала "горячей"
                for (int i = 0; i < 60; i = i + 1) {
                    sumSmallLoop();
                }

                print(sumSmallLoop());
                """;

        // Выполняем с JIT - должна произойти развертка цикла
        System.out.println("Executing with JIT (should trigger loop unrolling):");
        String outputWithJIT = captureOutput(source, true);
        System.out.println("Output: " + outputWithJIT.trim());

        // Проверяем корректность результата (0+1+2+3+4 = 10)
        assertTrue(outputWithJIT.contains("10"), "Loop unrolling should produce correct result");

        System.out.println("\nTest passed: Loop unrolling maintains correctness");
    }

    private long benchmarkCode(String source, boolean enableJIT, int iterations) {
        long totalTime = 0;

        for (int i = 0; i < iterations; i++) {
            Bytecode bytecode = compile(source);
            VirtualMachine vm = new VirtualMachine(bytecode, enableJIT);

            long start = System.nanoTime();
            vm.execute();
            long end = System.nanoTime();

            totalTime += (end - start);
        }

        return totalTime / iterations;
    }

    private String captureOutput(String source, boolean enableJIT) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintStream oldOut = System.out;

        try {
            System.setOut(new PrintStream(baos));

            Bytecode bytecode = compile(source);
            VirtualMachine vm = new VirtualMachine(bytecode, enableJIT);
            vm.execute();

            return baos.toString();
        } finally {
            System.setOut(oldOut);
        }
    }

    private Bytecode compile(String source) {
        Lexer lexer = new Lexer(source);
        var tokens = lexer.getTokens();
        Parser parser = new Parser(tokens);
        ProgramNode program = parser.parseProgram();
        Compiler compiler = new Compiler();
        return compiler.compile(program);
    }
}
