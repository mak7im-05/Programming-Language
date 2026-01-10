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
 * Проверяют корректность результатов:
 * 1. Рекурсивный факториал
 * 2. Числа Фибоначчи
 * 3. НОД (алгоритм Евклида)
 * 4. Проверка на простое число
 * 5. Возведение в степень
 * 6. Работа с массивами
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
            return baos.toString().trim();
        } finally {
            System.setOut(oldOut);
        }
    }

    @Test
    void testFactorial5() {
        String code = """
                int factorial(int n) {
                    if (n <= 1) {
                        return 1;
                    }
                    return n * factorial(n - 1);
                }

                int result = factorial(5);
                print(result);
                """;

        assertEquals("120", execute(code));
    }

    @Test
    void testFactorial0() {
        String code = """
                int factorial(int n) {
                    if (n <= 1) {
                        return 1;
                    }
                    return n * factorial(n - 1);
                }

                print(factorial(0));
                """;

        assertEquals("1", execute(code));
    }

    @Test
    void testFactorial10() {
        String code = """
                int factorial(int n) {
                    if (n <= 1) {
                        return 1;
                    }
                    return n * factorial(n - 1);
                }

                print(factorial(10));
                """;

        assertEquals("3628800", execute(code));
    }

    @Test
    void testFibonacciRecursive() {
        String code = """
                int fib(int n) {
                    if (n <= 1) {
                        return n;
                    }
                    return fib(n - 1) + fib(n - 2);
                }

                print(fib(10));
                """;

        assertEquals("55", execute(code));
    }

    @Test
    void testFibonacciIterative() {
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

                print(fibIterative(10));
                """;

        assertEquals("55", execute(code));
    }

    @Test
    void testFibonacciIterative20() {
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

                print(fibIterative(20));
                """;

        assertEquals("6765", execute(code));
    }

    @Test
    void testGCDIterative() {
        String code = """
                int gcd(int a, int b) {
                    while (b != 0) {
                        int temp = b;
                        b = a % b;
                        a = temp;
                    }
                    return a;
                }

                print(gcd(48, 18));
                """;

        assertEquals("6", execute(code));
    }

    @Test
    void testGCDRecursive() {
        String code = """
                int gcdRecursive(int a, int b) {
                    if (b == 0) {
                        return a;
                    }
                    return gcdRecursive(b, a % b);
                }

                print(gcdRecursive(56, 42));
                """;

        assertEquals("14", execute(code));
    }

    @Test
    void testGCDLargeNumbers() {
        String code = """
                int gcd(int a, int b) {
                    while (b != 0) {
                        int temp = b;
                        b = a % b;
                        a = temp;
                    }
                    return a;
                }

                print(gcd(1071, 462));
                """;

        assertEquals("21", execute(code));
    }

    @Test
    void testIsPrime7() {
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

                print(isPrime(7));
                """;

        assertEquals("true", execute(code));
    }

    @Test
    void testIsPrime8() {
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

                print(isPrime(8));
                """;

        assertEquals("false", execute(code));
    }

    @Test
    void testIsPrime97() {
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

                print(isPrime(97));
                """;

        assertEquals("true", execute(code));
    }

    @Test
    void testPower() {
        String code = """
                int power(int base, int exp) {
                    int result = 1;
                    for (int i = 0; i < exp; i = i + 1) {
                        result = result * base;
                    }
                    return result;
                }

                print(power(2, 10));
                """;

        assertEquals("1024", execute(code));
    }

    @Test
    void testFastPower() {
        String code = """
                int fastPower(int base, int exp) {
                    if (exp == 0) {
                        return 1;
                    }
                    if (exp % 2 == 0) {
                        int half = fastPower(base, exp / 2);
                        return half * half;
                    }
                    return base * fastPower(base, exp - 1);
                }

                print(fastPower(2, 10));
                """;

        assertEquals("1024", execute(code));
    }

    @Test
    void testPower3to5() {
        String code = """
                int power(int base, int exp) {
                    int result = 1;
                    for (int i = 0; i < exp; i = i + 1) {
                        result = result * base;
                    }
                    return result;
                }

                print(power(3, 5));
                """;

        assertEquals("243", execute(code));
    }

    @Test
    void testArrayBasic() {
        String code = """
                int[] arr = [10, 20, 30];
                print(arr[0]);
                print(arr[1]);
                print(arr[2]);
                """;

        assertEquals("10\n20\n30", execute(code));
    }

    @Test
    void testArrayLength() {
        String code = """
                int[] arr = [1, 2, 3, 4, 5];
                print(arr.length);
                """;

        assertEquals("5", execute(code));
    }

    @Test
    void testArrayAssignment() {
        String code = """
                int[] arr = [1, 2, 3];
                arr[0] = 100;
                arr[2] = 300;
                print(arr[0]);
                print(arr[1]);
                print(arr[2]);
                """;

        assertEquals("100\n2\n300", execute(code));
    }

    @Test
    void testArraySum() {
        String code = """
                int[] arr = [1, 2, 3, 4, 5];
                int sum = 0;
                for (int i = 0; i < arr.length; i = i + 1) {
                    sum = sum + arr[i];
                }
                print(sum);
                """;

        assertEquals("15", execute(code));
    }

    @Test
    void testBubbleSort() {
        String code = """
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
                """;

        assertEquals("11\n12\n22\n25\n34\n64\n90", execute(code));
    }

    @Test
    void testSumOfFactorials() {
        String code = """
                int factorial(int n) {
                    if (n <= 1) {
                        return 1;
                    }
                    return n * factorial(n - 1);
                }

                int sum = 0;
                for (int i = 1; i <= 5; i = i + 1) {
                    sum = sum + factorial(i);
                }
                print(sum);
                """;

        // 1! + 2! + 3! + 4! + 5! = 1 + 2 + 6 + 24 + 120 = 153
        assertEquals("153", execute(code));
    }

    @Test
    void testCountPrimes() {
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
                for (int n = 2; n <= 20; n = n + 1) {
                    if (isPrime(n)) {
                        count = count + 1;
                    }
                }
                print(count);
                """;

        // Простые до 20: 2, 3, 5, 7, 11, 13, 17, 19 = 8
        assertEquals("8", execute(code));
    }

    @Test
    void testMaxInArray() {
        String code = """
                int[] arr = [3, 7, 2, 9, 1, 5];
                int max = arr[0];
                for (int i = 1; i < arr.length; i = i + 1) {
                    if (arr[i] > max) {
                        max = arr[i];
                    }
                }
                print(max);
                """;

        assertEquals("9", execute(code));
    }

    @Test
    void testMinInArray() {
        String code = """
                int[] arr = [3, 7, 2, 9, 1, 5];
                int min = arr[0];
                for (int i = 1; i < arr.length; i = i + 1) {
                    if (arr[i] < min) {
                        min = arr[i];
                    }
                }
                print(min);
                """;

        assertEquals("1", execute(code));
    }

    @Test
    void testQuickSort() {
        String code = """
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
            """;

        assertEquals("1\n5\n7\n8\n9\n10", execute(code));
    }



    @Test
    void testSieveOfEratosthenes() {
        String code = """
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
            """;

        assertEquals(
                "2\n3\n5\n7\n11\n13\n17\n19\n23\n29",
                execute(code)
        );
    }
}
