package com.maxim;

import com.maxim.bytecode.Bytecode;
import com.maxim.compiler.Compiler;
import com.maxim.lexer.Lexer;
import com.maxim.lexer.Token;
import com.maxim.parser.Parser;
import com.maxim.parser.ast.ProgramNode;
import com.maxim.vm.VirtualMachine;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class Runner {

    // файл должен лежать в корне проекта
    private static final String SOURCE_FILE = "task2.lang";

    public static void main(String[] args) {
        try {
            // Парсинг аргументов
            String filename = SOURCE_FILE;
            boolean enableJIT = false;
            boolean benchmark = false;
            boolean quiet = false;
            int dataSize = -1;
            int iterations = 1;

            for (String arg : args) {
                if (arg.equals("--jit")) {
                    enableJIT = true;
                } else if (arg.equals("--benchmark")) {
                    benchmark = true;
                    quiet = true; // В режиме бенчмарка не выводим промежуточные стадии
                } else if (arg.equals("--quiet")) {
                    quiet = true;
                } else if (arg.startsWith("--size=")) {
                    dataSize = Integer.parseInt(arg.substring(7));
                } else if (arg.startsWith("--iterations=")) {
                    iterations = Integer.parseInt(arg.substring(13));
                } else if (!arg.startsWith("--")) {
                    filename = arg;
                }
            }

            String source = Files.readString(Path.of(filename));

            // Подставляем SIZE если указан
            if (dataSize > 0) {
                source = source.replace("SIZE_PARAM", String.valueOf(dataSize));
            }

            if (benchmark) {
                runBenchmark(source, filename, enableJIT, iterations);
            } else {
                run(source, enableJIT, quiet);
            }
        } catch (IOException e) {
            System.err.println("Cannot read file");
            e.printStackTrace();
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static void run(String source, boolean enableJIT, boolean quiet) {
        if (!quiet) {
            System.out.println("=== LEXER ===");
        }
        Lexer lexer = new Lexer(source);
        List<Token> tokens = lexer.getTokens();
        if (!quiet) {
            System.out.println("count of token: " + tokens.size());
            System.out.println("\n=== PARSER ===");
        }

        Parser parser = new Parser(tokens);
        ProgramNode program = parser.parseProgram();
        if (!quiet) {
            System.out.println(program);
        }

        Compiler compiler = new Compiler();
        Bytecode bytecode = compiler.compile(program);

        if (!quiet) {
            System.out.println("\n=== BYTECODE ===");
            System.out.println(bytecode);
            System.out.println("\n=== EXECUTION ===");
        }

        long startTime = System.nanoTime();
        new VirtualMachine(bytecode, enableJIT).execute();
        long endTime = System.nanoTime();

        if (!quiet) {
            System.out.println("\n=== TIME ===");
            System.out.println("Execution time: " + formatTime(endTime - startTime));
            System.out.println("JIT: " + (enableJIT ? "enabled" : "disabled"));
        }
    }

    public static void runBenchmark(String source, String filename, boolean compareJIT, int iterations) {
        System.out.println("=".repeat(70));
        System.out.println("BENCHMARK: " + filename);
        System.out.println("=".repeat(70));

        if (compareJIT) {
            // Сравниваем с JIT и без JIT
            System.out.println("\nWarmup...");
            for (int i = 0; i < 2; i++) {
                new VirtualMachine(compile(source), false).execute();
            }

            System.out.println("\nRunning WITHOUT JIT (" + iterations + " iterations)...");
            long timeNoJIT = measureExecution(source, false, iterations);

            System.out.println("Running WITH JIT (" + iterations + " iterations)...");
            long timeWithJIT = measureExecution(source, true, iterations);

            // Результаты
            double speedup = (double) timeNoJIT / timeWithJIT;
            System.out.println("\n" + "=".repeat(70));
            System.out.println("RESULTS:");
            System.out.println("  Without JIT: " + formatTime(timeNoJIT));
            System.out.println("  With JIT:    " + formatTime(timeWithJIT));
            System.out.println("  Speedup:     " + String.format("%.2fx", speedup));

            if (speedup > 1.05) {
                System.out.println("  Status:      ✓ JIT is faster");
            } else if (speedup < 0.95) {
                System.out.println("  Status:      ⚠ JIT is slower (profiling overhead)");
            } else {
                System.out.println("  Status:      = Similar performance");
            }
            System.out.println("=".repeat(70));
        } else {
            // Просто замеряем время
            System.out.println("\nRunning (" + iterations + " iterations)...");
            long time = measureExecution(source, false, iterations);

            System.out.println("\n" + "=".repeat(70));
            System.out.println("RESULTS:");
            System.out.println("  Execution time: " + formatTime(time));
            System.out.println("=".repeat(70));
        }
    }

    private static long measureExecution(String source, boolean enableJIT, int iterations) {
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

    private static Bytecode compile(String source) {
        Lexer lexer = new Lexer(source);
        List<Token> tokens = lexer.getTokens();
        Parser parser = new Parser(tokens);
        ProgramNode program = parser.parseProgram();
        Compiler compiler = new Compiler();
        return compiler.compile(program);
    }

    private static String formatTime(long nanos) {
        if (nanos < 1_000) {
            return nanos + " ns";
        } else if (nanos < 1_000_000) {
            return String.format("%.2f μs", nanos / 1_000.0);
        } else if (nanos < 1_000_000_000) {
            return String.format("%.2f ms", nanos / 1_000_000.0);
        } else {
            return String.format("%.2f s", nanos / 1_000_000_000.0);
        }
    }
}
