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

  private static String SOURCE_FILE = "jit_bench.lang";
  
  private static boolean ENABLE_JIT = true;
  
  private static boolean BENCHMARK_MODE = true;
  
  private static boolean QUIET_MODE = true;
  
  private static int BENCHMARK_ITERATIONS = 1;
  
  private static int DATA_SIZE = 100000;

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
      String source = Files.readString(Path.of(SOURCE_FILE));
      if (DATA_SIZE > 0) {
        source = source.replace("SIZE_PARAM", String.valueOf(DATA_SIZE));
      }
      
      if (BENCHMARK_MODE) {
        runBenchmark(source, SOURCE_FILE, ENABLE_JIT, BENCHMARK_ITERATIONS);
      } else {
        run(source, ENABLE_JIT, QUIET_MODE);
      }
    } catch (IOException e) {
      System.err.println("Cannot read file: " + SOURCE_FILE);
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
      System.out.println("\nWarmup...");
      for (int i = 0; i < 2; i++) {
        new VirtualMachine(compile(source), false).execute();
      }
      System.out.println("\nRunning WITHOUT JIT (" + iterations + " iterations)...");
      long timeNoJIT = measureExecution(source, false, iterations);
      System.out.println("\nRunning WITH JIT (" + iterations + " iterations)...");
      BenchmarkResult withJIT = measureExecutionDetailed(source, true, iterations);
      double netSpeedup = (double) timeNoJIT / withJIT.netExecutionTime;
      System.out.println("\n" + "=".repeat(70));
      System.out.println("RESULTS:");
      System.out.println("  Without JIT:          " + formatTime(timeNoJIT));
      System.out.println("  With JIT (total):     " + formatTime(withJIT.totalTime));
      System.out.println(
          "    - JIT compilation:  "
              + formatTime(withJIT.jitTime)
              + " ("
              + String.format("%.1f%%", 100.0 * withJIT.jitTime / withJIT.totalTime)
              + ")");
      System.out.println(
          "    - Net execution:    "
              + formatTime(withJIT.netExecutionTime)
              + " ("
              + String.format("%.1f%%", 100.0 * withJIT.netExecutionTime / withJIT.totalTime)
              + ")");
      System.out.println(
          "  Speedup:          "
              + String.format("%.2fx", netSpeedup));
      System.out.println("=".repeat(70));
    } else {
      System.out.println("\nRunning (" + iterations + " iterations)...");
      long time = measureExecution(source, false, iterations);
      System.out.println("\n" + "=".repeat(70));
      System.out.println("RESULTS:");
      System.out.println("  Execution time:     " + formatTime(time));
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
      System.err.println(
          "  JIT compile:     "
              + formatTime(avgJitTime)
              + " ("
              + String.format("%.1f%%", 100.0 * avgJitTime / avgTotalTime)
              + ")");
      System.err.println(
          "  Net execution:   "
              + formatTime(avgNetTime)
              + " ("
              + String.format("%.1f%%", 100.0 * avgNetTime / avgTotalTime)
              + ")");
    }
    return totalTime / iterations;
  }

  private static BenchmarkResult measureExecutionDetailed(
      String source, boolean enableJIT, int iterations) {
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
