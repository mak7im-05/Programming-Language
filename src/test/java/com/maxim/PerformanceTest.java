package com.maxim;

import com.maxim.bytecode.Bytecode;
import com.maxim.compiler.Compiler;
import com.maxim.lexer.Lexer;
import com.maxim.lexer.Token;
import com.maxim.parser.Parser;
import com.maxim.parser.ast.ProgramNode;
import com.maxim.vm.VirtualMachine;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты производительности для проверки алгоритмов на больших данных.
 */
public class PerformanceTest {

    private String execute(String source) {
        Lexer lexer = new Lexer(source);
        List<Token> tokens = lexer.getTokens();
        Parser parser = new Parser(tokens);
        ProgramNode program = parser.parseProgram();
        Compiler compiler = new Compiler();
        Bytecode bytecode = compiler.compile(program);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintStream oldOut = System.out;
        try {
            System.setOut(new PrintStream(baos));
            VirtualMachine vm = new VirtualMachine(bytecode);
            vm.execute();
            return baos.toString().trim();
        } finally {
            System.setOut(oldOut);
        }
    }

    @Test
    void testFactorial20() {
        String code = """
                long factorial(long n) {
                    if (n <= 1L) {
                        return 1L;
                    }
                    return n * factorial(n - 1L);
                }

                print(factorial(20L));
                """;

        long start = System.currentTimeMillis();
        String result = execute(code);
        long end = System.currentTimeMillis();

        // 20! = 2432902008176640000
        assertEquals("2432902008176640000", result);
        System.out.println("Factorial(20) executed in " + (end - start) + "ms");
    }

    @Test
    void testBubbleSortLarge() {
        // Генерируем массив из 10000 элементов в обратном порядке
        StringBuilder arrayBuilder = new StringBuilder("[");
        for (int i = 10000; i > 0; i--) {
            arrayBuilder.append(i);
            if (i > 1) arrayBuilder.append(", ");
        }
        arrayBuilder.append("]");

        String code = "int[] arr = " + arrayBuilder.toString() + ";\n" +
                "int n = arr.length;\n" +
                "\n" +
                "for (int i = 0; i < n - 1; i = i + 1) {\n" +
                "    for (int j = 0; j < n - i - 1; j = j + 1) {\n" +
                "        if (arr[j] > arr[j + 1]) {\n" +
                "            int temp = arr[j];\n" +
                "            arr[j] = arr[j + 1];\n" +
                "            arr[j + 1] = temp;\n" +
                "        }\n" +
                "    }\n" +
                "}\n" +
                "\n" +
                "print(arr[0]);\n" +
                "print(arr[n - 1]);";

        long start = System.currentTimeMillis();
        String result = execute(code);
        long end = System.currentTimeMillis();

        assertEquals("1\n10000", result);
        System.out.println("BubbleSort(10000) executed in " + (end - start) + "ms");
    }

    @Test
    void testQuickSortLarge() {
        // Генерируем массив из 10000 элементов в обратном порядке
        StringBuilder arrayBuilder = new StringBuilder("[");
        for (int i = 10000; i > 0; i--) {
            arrayBuilder.append(i);
            if (i > 1) arrayBuilder.append(", ");
        }
        arrayBuilder.append("]");

        String code = "int quickSort(int[] arr, int low, int high) {\n" +
                "    if (low < high) {\n" +
                "        int p = partition(arr, low, high);\n" +
                "        quickSort(arr, low, p - 1);\n" +
                "        quickSort(arr, p + 1, high);\n" +
                "    }\n" +
                "    return 0;\n" +
                "}\n" +
                "\n" +
                "int partition(int[] arr, int low, int high) {\n" +
                "    int pivot = arr[high];\n" +
                "    int i = low - 1;\n" +
                "\n" +
                "    for (int j = low; j < high; j = j + 1) {\n" +
                "        if (arr[j] <= pivot) {\n" +
                "            i = i + 1;\n" +
                "            int temp = arr[i];\n" +
                "            arr[i] = arr[j];\n" +
                "            arr[j] = temp;\n" +
                "        }\n" +
                "    }\n" +
                "\n" +
                "    int temp = arr[i + 1];\n" +
                "    arr[i + 1] = arr[high];\n" +
                "    arr[high] = temp;\n" +
                "\n" +
                "    return i + 1;\n" +
                "}\n" +
                "\n" +
                "int[] arr = " + arrayBuilder.toString() + ";\n" +
                "quickSort(arr, 0, arr.length - 1);\n" +
                "\n" +
                "print(arr[0]);\n" +
                "print(arr[arr.length - 1]);";

        long start = System.currentTimeMillis();
        String result = execute(code);
        long end = System.currentTimeMillis();

        assertEquals("1\n10000", result);
        System.out.println("QuickSort(10000) executed in " + (end - start) + "ms");
    }

    @Test
    void testPrimeNumbersUpTo100000() {
        // Проверяем простые числа до 100000
        String code = """
            boolean isPrime(int n) {
                if (n < 2) {
                    return false;
                }
                for (int i = 2; i * i <= n; i = i + 1) {
                    if (n % i == 0) {
                        return false;
                    }
                }
                return true;
            }

            int count = 0;
            for (int n = 2; n <= 100000; n = n + 1) {
                if (isPrime(n)) {
                    count = count + 1;
                }
            }
            print(count);
            """;

        long start = System.currentTimeMillis();
        String result = execute(code);
        long end = System.currentTimeMillis();

        // Количество простых чисел до 100000 = 9592
        assertEquals("9592", result);
        System.out.println("Prime numbers up to 100000 executed in " + (end - start) + "ms");
    }

    @Test
    void testSieveOfEratosthenesUpTo10000() {
        // Решето Эратосфена до 10000
        String code = """
            int n = 10000;
            boolean[] isPrime = new boolean[n + 1];

            for (int i = 0; i <= n; i = i + 1) {
                isPrime[i] = true;
            }

            isPrime[0] = false;
            isPrime[1] = false;

            for (int p = 2; p * p <= n; p = p + 1) {
                if (isPrime[p]) {
                    for (int i = p * p; i <= n; i = i + p) {
                        isPrime[i] = false;
                    }
                }
            }

            int count = 0;
            for (int i = 2; i <= n; i = i + 1) {
                if (isPrime[i]) {
                    count = count + 1;
                }
            }
            print(count);
            """;

        long start = System.currentTimeMillis();
        String result = execute(code);
        long end = System.currentTimeMillis();

        // Количество простых чисел до 10000 = 1229
        assertEquals("1229", result);
        System.out.println("Sieve of Eratosthenes up to 10000 executed in " + (end - start) + "ms");
    }

    @Test
    void testFibonacci30() {
        String code = """
                int fibIterative(int n) {
                    if (n <= 1) {
                        return n;
                    }
                    int prev = 0;
                    int curr = 1;
                    for (int i = 2; i <= n; i = i + 1) {
                        int next = prev + curr;
                        prev = curr;
                        curr = next;
                    }
                    return curr;
                }

                print(fibIterative(30));
                """;

        long start = System.currentTimeMillis();
        String result = execute(code);
        long end = System.currentTimeMillis();

        // 30-е число Фибоначчи = 832040
        assertEquals("832040", result);
        System.out.println("Fibonacci(30) executed in " + (end - start) + "ms");
    }

    @Test
    void testNestedLoops() {
        // Тест с вложенными циклами для проверки производительности
        String code = """
                int sum = 0;
                for (int i = 1; i <= 100; i = i + 1) {
                    for (int j = 1; j <= 100; j = j + 1) {
                        sum = sum + i * j;
                    }
                }
                print(sum);
                """;

        long start = System.currentTimeMillis();
        String result = execute(code);
        long end = System.currentTimeMillis();

        // Сумма = sum(i=1..100) sum(j=1..100) i*j = (sum(1..100))^2 = 5050^2 = 25502500
        assertEquals("25502500", result);
        System.out.println("Nested loops (100x100) executed in " + (end - start) + "ms");
    }
}
