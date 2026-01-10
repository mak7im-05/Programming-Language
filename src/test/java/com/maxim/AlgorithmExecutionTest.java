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
 * End-to-end тесты выполнения алгоритмов на виртуальной машине.
 * Кросс-платформенные (Windows / macOS / Linux).
 */
public class AlgorithmExecutionTest {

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
            return baos.toString();
        } finally {
            System.setOut(oldOut);
        }
    }

    /** Универсальное сравнение вывода (независимо от ОС) */
    private void assertOutputEquals(String expected, String actual) {
        String[] expectedLines = expected.trim().split("\\R");
        String[] actualLines = actual.trim().split("\\R");
        assertArrayEquals(expectedLines, actualLines);
    }

    /* ===================== ФАКТОРИАЛ ===================== */

    @Test
    void testFactorial5() {
        assertOutputEquals(
                "120",
                execute("""
                    int factorial(int n) {
                        if (n <= 1) {
                            return 1;
                        }
                        return n * factorial(n - 1);
                    }

                    print(factorial(5));
                    """)
        );
    }

    @Test
    void testFactorial0() {
        assertOutputEquals(
                "1",
                execute("""
                    int factorial(int n) {
                        if (n <= 1) {
                            return 1;
                        }
                        return n * factorial(n - 1);
                    }

                    print(factorial(0));
                    """)
        );
    }

    @Test
    void testFactorial10() {
        assertOutputEquals(
                "3628800",
                execute("""
                    int factorial(int n) {
                        if (n <= 1) {
                            return 1;
                        }
                        return n * factorial(n - 1);
                    }

                    print(factorial(10));
                    """)
        );
    }

    /* ===================== ФИБОНАЧЧИ ===================== */

    @Test
    void testFibonacciRecursive() {
        assertOutputEquals(
                "55",
                execute("""
                    int fib(int n) {
                        if (n <= 1) {
                            return n;
                        }
                        return fib(n - 1) + fib(n - 2);
                    }

                    print(fib(10));
                    """)
        );
    }

    @Test
    void testFibonacciIterative() {
        assertOutputEquals(
                "55",
                execute("""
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

                    print(fibIterative(10));
                    """)
        );
    }

    /* ===================== НОД ===================== */

    @Test
    void testGCD() {
        assertOutputEquals(
                "6",
                execute("""
                    int gcd(int a, int b) {
                        while (b != 0) {
                            int temp = b;
                            b = a % b;
                            a = temp;
                        }
                        return a;
                    }

                    print(gcd(48, 18));
                    """)
        );
    }

    /* ===================== МАССИВЫ ===================== */

    @Test
    void testArrayBasic() {
        assertOutputEquals(
                "10\n20\n30",
                execute("""
                    int[] arr = [10, 20, 30];
                    print(arr[0]);
                    print(arr[1]);
                    print(arr[2]);
                    """)
        );
    }

    @Test
    void testBubbleSort() {
        assertOutputEquals(
                "11\n12\n22\n25\n34\n64\n90",
                execute("""
                    int[] arr = [64, 34, 25, 12, 22, 11, 90];
                    int n = arr.length;

                    for (int i = 0; i < n - 1; i = i + 1) {
                        for (int j = 0; j < n - i - 1; j = j + 1) {
                            if (arr[j] > arr[j + 1]) {
                                int temp = arr[j];
                                arr[j] = arr[j + 1];
                                arr[j + 1] = temp;
                            }
                        }
                    }

                    for (int i = 0; i < n; i = i + 1) {
                        print(arr[i]);
                    }
                    """)
        );
    }

    /* ===================== QUICK SORT ===================== */

    @Test
    void testQuickSort() {
        assertOutputEquals(
                "1\n5\n7\n8\n9\n10",
                execute("""
                    int quickSort(int[] arr, int low, int high) {
                        if (low < high) {
                            int p = partition(arr, low, high);
                            quickSort(arr, low, p - 1);
                            quickSort(arr, p + 1, high);
                        }
                        return 0;
                    }

                    int partition(int[] arr, int low, int high) {
                        int pivot = arr[high];
                        int i = low - 1;

                        for (int j = low; j < high; j = j + 1) {
                            if (arr[j] <= pivot) {
                                i = i + 1;
                                int temp = arr[i];
                                arr[i] = arr[j];
                                arr[j] = temp;
                            }
                        }

                        int temp = arr[i + 1];
                        arr[i + 1] = arr[high];
                        arr[high] = temp;

                        return i + 1;
                    }

                    int[] arr = [10, 7, 8, 9, 1, 5];
                    quickSort(arr, 0, arr.length - 1);

                    for (int i = 0; i < arr.length; i = i + 1) {
                        print(arr[i]);
                    }
                    """)
        );
    }

    /* ===================== РЕШЕТО ЭРАТОСФЕНА ===================== */

    @Test
    void testSieveOfEratosthenes() {
        assertOutputEquals(
                "2\n3\n5\n7\n11\n13\n17\n19\n23\n29",
                execute("""
                    int n = 30;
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

                    for (int i = 2; i <= n; i = i + 1) {
                        if (isPrime[i]) {
                            print(i);
                        }
                    }
                    """)
        );
    }
}
