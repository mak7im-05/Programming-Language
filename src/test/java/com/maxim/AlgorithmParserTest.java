package com.maxim;

import com.maxim.lexer.Lexer;
import com.maxim.lexer.Token;
import com.maxim.parser.Parser;
import com.maxim.parser.ast.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты парсинга алгоритмов для демонстрации возможностей языка.
 * Проверяют корректность разбора:
 * 1. Рекурсивный факториал
 * 2. Числа Фибоначчи
 * 3. НОД (алгоритм Евклида)
 * 4. Проверка на простое число
 * 5. Работа с массивами
 */
public class AlgorithmParserTest {

    private ProgramNode parse(String src) {
        Lexer lexer = new Lexer(src);
        List<Token> tokens = lexer.getTokens();
        Parser parser = new Parser(tokens);
        return parser.parseProgram();
    }

    /**
     * Тест: рекурсивная функция вычисления факториала
     * factorial(5) = 5 * 4 * 3 * 2 * 1 = 120
     */
    @Test
    void testRecursiveFactorial() {
        String code = """
                int factorial(int n) {
                    if (n <= 1) {
                        return 1;
                    }
                    return n * factorial(n - 1);
                }
                """;

        ProgramNode program = parse(code);
        assertEquals(1, program.declaration().size());

        FunctionNode func = (FunctionNode) program.declaration().getFirst();
        assertEquals("factorial", func.getName());
        assertEquals("int", func.getReturnType());
        assertEquals(1, func.getParams().size());
        assertEquals("n", func.getParams().getFirst().name());

        // Тело содержит if и return
        assertFalse(func.getBody().getStatements().isEmpty());
    }

    /**
     * Тест: вызов факториала
     */
    @Test
    void testFactorialCall() {
        String code = """
                int factorial(int n) {
                    if (n <= 1) {
                        return 1;
                    }
                    return n * factorial(n - 1);
                }

                int result = factorial(5);
                """;

        ProgramNode program = parse(code);
        assertEquals(2, program.declaration().size());

        VariableNode result = (VariableNode) program.declaration().get(1);
        assertEquals("result", result.getName());
        assertInstanceOf(CallNode.class, result.getInitializer());
    }

    /**
     * Тест: рекурсивное вычисление чисел Фибоначчи
     * fib(6) = 8 (0, 1, 1, 2, 3, 5, 8)
     */
    @Test
    void testFibonacci() {
        String code = """
                int fib(int n) {
                    if (n <= 1) {
                        return n;
                    }
                    return fib(n - 1) + fib(n - 2);
                }
                """;

        ProgramNode program = parse(code);
        FunctionNode func = (FunctionNode) program.declaration().getFirst();
        assertEquals("fib", func.getName());
        assertEquals("int", func.getReturnType());
    }

    /**
     * Тест: итеративные числа Фибоначчи
     */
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
                """;

        ProgramNode program = parse(code);
        FunctionNode func = (FunctionNode) program.declaration().getFirst();
        assertEquals("fibIterative", func.getName());
    }

    /**
     * Тест: НОД с использованием while
     * gcd(48, 18) = 6
     */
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
                """;

        ProgramNode program = parse(code);
        FunctionNode func = (FunctionNode) program.declaration().getFirst();
        assertEquals("gcd", func.getName());
        assertEquals(2, func.getParams().size());
    }

    /**
     * Тест: рекурсивный НОД
     */
    @Test
    void testGCDRecursive() {
        String code = """
                int gcdRecursive(int a, int b) {
                    if (b == 0) {
                        return a;
                    }
                    return gcdRecursive(b, a % b);
                }
                """;

        ProgramNode program = parse(code);
        FunctionNode func = (FunctionNode) program.declaration().getFirst();
        assertEquals("gcdRecursive", func.getName());
    }

    /**
     * Тест: проверка числа на простоту
     * isPrime(7) = true, isPrime(8) = false
     */
    @Test
    void testIsPrime() {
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
                """;

        ProgramNode program = parse(code);
        FunctionNode func = (FunctionNode) program.declaration().getFirst();
        assertEquals("isPrime", func.getName());
        assertEquals("boolean", func.getReturnType());
    }

    /**
     * Тест: итеративное возведение в степень
     * power(2, 10) = 1024
     */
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
                """;

        ProgramNode program = parse(code);
        FunctionNode func = (FunctionNode) program.declaration().getFirst();
        assertEquals("power", func.getName());
        assertEquals(2, func.getParams().size());
    }

    /**
     * Тест: быстрое возведение в степень (рекурсивное)
     */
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
                """;

        ProgramNode program = parse(code);
        FunctionNode func = (FunctionNode) program.declaration().getFirst();
        assertEquals("fastPower", func.getName());
    }

    /**
     * Тест: объявление и инициализация массива
     */
    @Test
    void testArrayDeclaration() {
        String code = """
                int[] numbers = [5, 2, 8, 1, 9];
                int first = numbers[0];
                int len = numbers.length;
                """;

        ProgramNode program = parse(code);
        assertEquals(3, program.declaration().size());

        // Массив
        VariableNode arr = (VariableNode) program.declaration().get(0);
        assertEquals("int[]", arr.getType());
        assertInstanceOf(ArrayLiteralNode.class, arr.getInitializer());

        // Доступ по индексу
        VariableNode first = (VariableNode) program.declaration().get(1);
        assertInstanceOf(ArrayAccessNode.class, first.getInitializer());

        // Длина массива
        VariableNode len = (VariableNode) program.declaration().get(2);
        assertInstanceOf(MemberAccessNode.class, len.getInitializer());
    }

    /**
     * Тест: присваивание элементам массива
     */
    @Test
    void testArrayAssignment() {
        String code = """
                int[] arr = [1, 2, 3];
                arr[0] = 10;
                arr[1] = arr[0] + arr[2];
                """;

        ProgramNode program = parse(code);
        assertEquals(3, program.declaration().size());
    }

    /**
     * Тест: вложенные вызовы функций
     */
    @Test
    void testNestedCalls() {
        String code = """
                int add(int a, int b) {
                    return a + b;
                }

                int mul(int a, int b) {
                    return a * b;
                }

                int result = mul(add(1, 2), add(3, 4));
                """;

        ProgramNode program = parse(code);
        assertEquals(3, program.declaration().size());

        VariableNode result = (VariableNode) program.declaration().get(2);
        assertInstanceOf(CallNode.class, result.getInitializer());
    }

    /**
     * Тест: сложные условия
     */
    @Test
    void testComplexConditions() {
        String code = """
                boolean check(int x, int y) {
                    if (x > 0 && y > 0) {
                        return true;
                    }
                    if (x < 0 || y < 0) {
                        return false;
                    }
                    return x == 0 && y == 0;
                }
                """;

        ProgramNode program = parse(code);
        FunctionNode func = (FunctionNode) program.declaration().getFirst();
        assertEquals("check", func.getName());
        assertEquals("boolean", func.getReturnType());
    }

    /**
     * Тест: вложенные циклы
     */
    @Test
    void testNestedLoops() {
        String code = """
                int sumMatrix(int n) {
                    int sum = 0;
                    for (int i = 0; i < n; i = i + 1) {
                        for (int j = 0; j < n; j = j + 1) {
                            sum = sum + i * j;
                        }
                    }
                    return sum;
                }
                """;

        ProgramNode program = parse(code);
        FunctionNode func = (FunctionNode) program.declaration().getFirst();
        assertEquals("sumMatrix", func.getName());
    }

    /**
     * Тест: программа с несколькими функциями
     */
    @Test
    void testCompleteProgram() {
        String code = """
                int abs(int n) {
                    if (n < 0) {
                        return -n;
                    }
                    return n;
                }

                int max(int a, int b) {
                    if (a > b) {
                        return a;
                    }
                    return b;
                }

                int min(int a, int b) {
                    if (a < b) {
                        return a;
                    }
                    return b;
                }

                int x = 10;
                int y = -5;
                int absY = abs(y);
                int maximum = max(x, absY);
                int minimum = min(x, absY);
                """;

        ProgramNode program = parse(code);
        assertEquals(8, program.declaration().size());

        // Функции
        assertEquals("abs", ((FunctionNode) program.declaration().get(0)).getName());
        assertEquals("max", ((FunctionNode) program.declaration().get(1)).getName());
        assertEquals("min", ((FunctionNode) program.declaration().get(2)).getName());

        // Переменные
        assertEquals("x", ((VariableNode) program.declaration().get(3)).getName());
        assertEquals("y", ((VariableNode) program.declaration().get(4)).getName());
        assertEquals("absY", ((VariableNode) program.declaration().get(5)).getName());
    }

    /**
     * Тест: сортировка массива пузырьком
     * Использует глобальный массив и вложенные циклы
     */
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
                """;

        ProgramNode program = parse(code);
        assertEquals(3, program.declaration().size());

        // Массив
        VariableNode arr = (VariableNode) program.declaration().get(0);
        assertEquals("arr", arr.getName());
        assertEquals("int[]", arr.getType());
        assertInstanceOf(ArrayLiteralNode.class, arr.getInitializer());

        // Длина массива
        VariableNode n = (VariableNode) program.declaration().get(1);
        assertEquals("n", n.getName());
        assertInstanceOf(MemberAccessNode.class, n.getInitializer());
    }

    /**
     * Тест: функция для обмена элементов в массиве
     */
    @Test
    void testSwapFunction() {
        String code = """
                int[] data = [1, 2, 3, 4, 5];

                void swap(int i, int j) {
                    int temp = data[i];
                    data[i] = data[j];
                    data[j] = temp;
                }

                swap(0, 4);
                """;

        ProgramNode program = parse(code);
        assertEquals(3, program.declaration().size());

        FunctionNode swap = (FunctionNode) program.declaration().get(1);
        assertEquals("swap", swap.getName());
        assertEquals("void", swap.getReturnType());
        assertEquals(2, swap.getParams().size());
    }

    /**
     * Тест: инициализация массива для решета Эратосфена
     */
    @Test
    void testSieveInitialization() {
        String code = """
                int n = 100;
                boolean[] isPrime = [true, true, true, true, true];
                isPrime[0] = false;
                isPrime[1] = false;
                """;

        ProgramNode program = parse(code);
        assertEquals(4, program.declaration().size());

        // boolean массив
        VariableNode isPrimeArr = (VariableNode) program.declaration().get(1);
        assertEquals("isPrime", isPrimeArr.getName());
        assertEquals("boolean[]", isPrimeArr.getType());
        assertInstanceOf(ArrayLiteralNode.class, isPrimeArr.getInitializer());
    }

    /**
     * Тест: основной цикл решета Эратосфена
     * Помечает все кратные простого числа как составные
     */
    @Test
    void testSieveMainLoop() {
        String code = """
                boolean[] sieve = [true, true, true, true, true, true, true, true, true, true, true];
                int n = sieve.length;

                for (int i = 2; i * i < n; i = i + 1) {
                    if (sieve[i]) {
                        for (int j = i * i; j < n; j = j + i) {
                            sieve[j] = false;
                        }
                    }
                }
                """;

        ProgramNode program = parse(code);
        assertEquals(3, program.declaration().size());

        // boolean[] массив
        VariableNode sieveArr = (VariableNode) program.declaration().get(0);
        assertEquals("sieve", sieveArr.getName());
        assertEquals("boolean[]", sieveArr.getType());
    }

    /**
     * Тест: функция подсчёта простых чисел в массиве
     */
    @Test
    void testCountPrimes() {
        String code = """
                boolean[] primes = [false, false, true, true, false, true, false, true];

                int countPrimes() {
                    int count = 0;
                    for (int i = 0; i < primes.length; i = i + 1) {
                        if (primes[i]) {
                            count = count + 1;
                        }
                    }
                    return count;
                }

                int result = countPrimes();
                """;

        ProgramNode program = parse(code);
        assertEquals(3, program.declaration().size());

        FunctionNode func = (FunctionNode) program.declaration().get(1);
        assertEquals("countPrimes", func.getName());
        assertEquals("int", func.getReturnType());
        assertEquals(0, func.getParams().size());

        VariableNode result = (VariableNode) program.declaration().get(2);
        assertEquals("result", result.getName());
        assertInstanceOf(CallNode.class, result.getInitializer());
    }

    /**
     * Тест: полная программа решета Эратосфена
     */
    @Test
    void testSieveOfEratosthenesComplete() {
        String code = """
                boolean[] isPrime = [true, true, true, true, true, true, true, true, true, true, true];
                int n = isPrime.length;

                isPrime[0] = false;
                isPrime[1] = false;

                for (int i = 2; i * i < n; i = i + 1) {
                    if (isPrime[i]) {
                        for (int j = i * i; j < n; j = j + i) {
                            isPrime[j] = false;
                        }
                    }
                }

                int countPrimes() {
                    int count = 0;
                    for (int i = 2; i < n; i = i + 1) {
                        if (isPrime[i]) {
                            count = count + 1;
                        }
                    }
                    return count;
                }

                int primeCount = countPrimes();
                """;

        ProgramNode program = parse(code);

        // Проверяем структуру программы
        assertFalse(program.declaration().isEmpty());

        // Находим функцию countPrimes
        boolean foundCountPrimes = false;
        for (var decl : program.declaration()) {
            if (decl instanceof FunctionNode func && "countPrimes".equals(func.getName())) {
                foundCountPrimes = true;
                assertEquals("int", func.getReturnType());
            }
        }
        assertTrue(foundCountPrimes, "Function countPrimes should be present");
    }
}
