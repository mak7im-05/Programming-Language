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
    
    // Класс для хранения результатов бенчмарка
    private static class BenchmarkResult {
        long totalTime;
        long jitTime;
        long netExecutionTime;
        
        BenchmarkResult(long totalTime, long jitTime) {
            this.totalTime = totalTime;
            this.jitTime = jitTime;
            this.netExecutionTime = totalTime - jitTime;
        }
    }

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
            System.out.println("JIT: " + (enableJIT ? "enabled (threshold=3)" : "disabled"));
            System.out.println("GC threshold: 10000 objects");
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

            System.out.println("\nRunning WITH JIT (" + iterations + " iterations)...");
            BenchmarkResult withJIT = measureExecutionDetailed(source, true, iterations);

            // Результаты
            double totalSpeedup = (double) timeNoJIT / withJIT.totalTime;
            double netSpeedup = (double) timeNoJIT / withJIT.netExecutionTime;
            
            System.out.println("\n" + "=".repeat(70));
            System.out.println("RESULTS:");
            System.out.println("  Without JIT:          " + formatTime(timeNoJIT));
            System.out.println("  With JIT (total):     " + formatTime(withJIT.totalTime));
            System.out.println("    - JIT compilation:  " + formatTime(withJIT.jitTime) + 
                              " (" + String.format("%.1f%%", 100.0 * withJIT.jitTime / withJIT.totalTime) + ")");
            System.out.println("    - Net execution:    " + formatTime(withJIT.netExecutionTime) + 
                              " (" + String.format("%.1f%%", 100.0 * withJIT.netExecutionTime / withJIT.totalTime) + ")");
            System.out.println("  Total speedup:        " + String.format("%.2fx", totalSpeedup));
            System.out.println("  Net speedup:          " + String.format("%.2fx", netSpeedup) + " (excluding JIT time)");

            if (netSpeedup > 1.05) {
                System.out.println("  Status:               ✓ JIT improves net execution time");
            } else if (netSpeedup < 0.95) {
                System.out.println("  Status:               ⚠ JIT overhead hurts performance");
            } else {
                System.out.println("  Status:               = Similar net performance");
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
        long totalJitTime = 0;

        for (int i = 0; i < iterations; i++) {
            Bytecode bytecode = compile(source);
            VirtualMachine vm = new VirtualMachine(bytecode, enableJIT);

            long start = System.nanoTime();
            vm.execute();
            long end = System.nanoTime();

            totalTime += (end - start);
            if (enableJIT) {
                totalJitTime += vm.getJitCompilationTimeNanos();
            }
        }

        if (enableJIT && totalJitTime > 0) {
            long avgJitTime = totalJitTime / iterations;
            long avgTotalTime = totalTime / iterations;
            long avgNetTime = avgTotalTime - avgJitTime;
            
            System.err.println("\n[JIT Statistics]");
            System.err.println("  Total time:      " + formatTime(avgTotalTime));
            System.err.println("  JIT compile:     " + formatTime(avgJitTime) + 
                              " (" + String.format("%.1f%%", 100.0 * avgJitTime / avgTotalTime) + ")");
            System.err.println("  Net execution:   " + formatTime(avgNetTime) + 
                              " (" + String.format("%.1f%%", 100.0 * avgNetTime / avgTotalTime) + ")");
        }

        return totalTime / iterations;
    }
    
    private static BenchmarkResult measureExecutionDetailed(String source, boolean enableJIT, int iterations) {
        long totalTime = 0;
        long totalJitTime = 0;

        for (int i = 0; i < iterations; i++) {
            Bytecode bytecode = compile(source);
            VirtualMachine vm = new VirtualMachine(bytecode, enableJIT);

            long start = System.nanoTime();
            vm.execute();
            long end = System.nanoTime();

            totalTime += (end - start);
            if (enableJIT) {
                totalJitTime += vm.getJitCompilationTimeNanos();
            }
        }

        long avgTotalTime = totalTime / iterations;
        long avgJitTime = totalJitTime / iterations;
        
        return new BenchmarkResult(avgTotalTime, avgJitTime);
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
