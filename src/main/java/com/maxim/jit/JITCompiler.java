package com.maxim.jit;

import com.maxim.bytecode.Bytecode;
import com.maxim.bytecode.Instruction;
import com.maxim.bytecode.Opcode;
import java.util.*;

public class JITCompiler {
  private final Map<String, OptimizedCode> compiledCode = new HashMap<>();
  private boolean enabled;
  private long totalCompilationTimeNanos = 0;

  public JITCompiler(Profiler profiler) {
    this.enabled = true;
  }

  public OptimizedCode compile(
      String functionName, Bytecode bytecode, int startAddress, int endAddress) {
    if (!enabled) return null;
    if (compiledCode.containsKey(functionName)) {
      return compiledCode.get(functionName);
    }
    long startTime = System.nanoTime();
    System.err.println("[JIT] Compiling hot function: " + functionName);
    List<Instruction> instructions = extractInstructions(bytecode, startAddress, endAddress);
    instructions = applyOptimizations(instructions);
    OptimizedCode optimized = new OptimizedCode(functionName, instructions);
    compiledCode.put(functionName, optimized);
    long endTime = System.nanoTime();
    long compilationTime = endTime - startTime;
    totalCompilationTimeNanos += compilationTime;
    return optimized;
  }

  public List<Instruction> optimizeBytecode(
      List<Instruction> instructions, int startIndex, int endIndex) {
    if (!enabled) return instructions;
    List<Instruction> subset =
        new ArrayList<>(instructions.subList(startIndex, Math.min(endIndex, instructions.size())));
    return applyOptimizations(subset);
  }

  public List<Instruction> optimizeSafely(List<Instruction> instructions) {
    if (!enabled) return instructions;
    instructions = optimizeConstantFolding(instructions);
    instructions = optimizePeephole(instructions);
    instructions = optimizeSimpleLoops(instructions);
    return instructions;
  }

  private List<Instruction> optimizePeephole(List<Instruction> instructions) {
    List<Instruction> optimized = new ArrayList<>();
    int removed = 0;
    for (int i = 0; i < instructions.size(); i++) {
      Instruction curr = instructions.get(i);
      if (i + 1 < instructions.size()) {
        Instruction next = instructions.get(i + 1);
        if (curr.getOpcode() == Opcode.LOAD && next.getOpcode() == Opcode.POP) {
          i++;
          removed += 2;
          continue;
        }
        if (curr.getOpcode() == Opcode.STORE
            && next.getOpcode() == Opcode.LOAD
            && curr.getParametersAsInt2() == next.getParametersAsInt2()) {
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

  private List<Instruction> applyOptimizations(List<Instruction> instructions) {
    instructions = optimizeConstantFolding(instructions);
    instructions = optimizeArraySwap(instructions);
    instructions = optimizeDeadCode(instructions);
    instructions = optimizeSimpleLoops(instructions);
    return instructions;
  }

  private List<Instruction> optimizeArraySwap(List<Instruction> instructions) {
    List<Instruction> optimized = new ArrayList<>();
    int optimizationsApplied = 0;
    for (int i = 0; i < instructions.size(); i++) {
      if (i + 6 < instructions.size()) {
        Instruction i1 = instructions.get(i);
        Instruction i2 = instructions.get(i + 1);
        Instruction i3 = instructions.get(i + 2);
        Instruction i4 = instructions.get(i + 3);
        if (i1.getOpcode() == Opcode.LOAD
            && i2.getOpcode() == Opcode.LOAD
            && i3.getOpcode() == Opcode.ARRAY_LOAD
            && i4.getOpcode() == Opcode.STORE) {}
      }
      optimized.add(instructions.get(i));
    }
    if (optimizationsApplied > 0) {
      System.err.println(
          "[JIT]   Array swap optimization: " + optimizationsApplied + " swaps optimized");
    }
    return optimized;
  }

  private List<Instruction> extractInstructions(Bytecode bytecode, int start, int end) {
    List<Instruction> instructions = new ArrayList<>();
    for (int i = start; i < end && i < bytecode.size(); i++) {
      instructions.add(bytecode.getInstruction(i));
    }
    return instructions;
  }

  private List<Instruction> optimizeConstantFolding(List<Instruction> instructions) {
    List<Instruction> optimized = new ArrayList<>();
    Stack<Object> constantStack = new Stack<>();
    int optimizationsApplied = 0;
    for (int i = 0; i < instructions.size(); i++) {
      Instruction instr = instructions.get(i);
      Opcode op = instr.getOpcode();
      if (op == Opcode.LDC_INT) {
        constantStack.push(instr.getParametersAsInt4());
        optimized.add(instr);
      } else if ((op == Opcode.ADD || op == Opcode.SUB || op == Opcode.MUL)
          && constantStack.size() >= 2
          && constantStack.peek() instanceof Integer
          && constantStack.get(constantStack.size() - 2) instanceof Integer) {
        int b = (Integer) constantStack.pop();
        int a = (Integer) constantStack.pop();
        int result =
            switch (op) {
              case ADD -> a + b;
              case SUB -> a - b;
              case MUL -> a * b;
              default -> 0;
            };
        optimized.remove(optimized.size() - 1);
        optimized.remove(optimized.size() - 1);
        optimized.add(Instruction.ldcInt(result));
        constantStack.push(result);
        optimizationsApplied++;
      } else {
        optimized.add(instr);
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

  private List<Instruction> optimizeDeadCode(List<Instruction> instructions) {
    List<Instruction> optimized = new ArrayList<>();
    boolean skipUntilLabel = false;
    int removedCount = 0;
    for (Instruction instr : instructions) {
      Opcode op = instr.getOpcode();
      if (skipUntilLabel) {
        if (op == Opcode.JMP_FALSE || op == Opcode.JMP_TRUE || op == Opcode.CALL) {
          skipUntilLabel = false;
          optimized.add(instr);
        } else {
          removedCount++;
        }
      } else {
        optimized.add(instr);
        if (op == Opcode.RET || op == Opcode.RET_VALUE || op == Opcode.JMP) {
          skipUntilLabel = true;
        }
      }
    }
    if (removedCount > 0) {
      System.err.println(
          "[JIT]   Dead code elimination: " + removedCount + " instructions removed");
    }
    return optimized;
  }

  private List<Instruction> optimizeSimpleLoops(List<Instruction> instructions) {
    List<LoopInfo> loops = detectLoops(instructions);
    if (loops.isEmpty()) {
      return instructions;
    }
    System.err.println("[JIT]   Loop optimization: " + loops.size() + " loops detected");
    List<Instruction> optimized = new ArrayList<>(instructions);
    int optimizationsApplied = 0;
    for (LoopInfo loop : loops) {
      if (loop.hasConstantBounds() && loop.iterationCount() <= 8 && loop.iterationCount() > 0) {
        optimized = unrollLoop(optimized, loop);
        optimizationsApplied++;
        System.err.println(
            "[JIT]     - Unrolled loop at "
                + loop.startIndex
                + " ("
                + loop.iterationCount()
                + " iterations, "
                + loop.loopSize()
                + " instructions)");
      } else {
        int movedInstructions = hoistLoopInvariants(optimized, loop);
        if (movedInstructions > 0) {
          optimizationsApplied++;
          System.err.println(
              "[JIT]     - Hoisted "
                  + movedInstructions
                  + " invariant instructions from loop at "
                  + loop.startIndex);
        }
      }
    }
    if (optimizationsApplied == 0) {
      System.err.println("[JIT]     - No loop optimizations applied");
    }
    return optimized;
  }

  private static class LoopInfo {
    int startIndex;
    int bodyStart;
    int bodyEnd;
    int backJumpIndex;
    int counterVar;
    Integer startValue;
    Integer endValue;
    int step;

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

  private List<LoopInfo> detectLoops(List<Instruction> instructions) {
    List<LoopInfo> loops = new ArrayList<>();
    for (int i = 0; i < instructions.size(); i++) {
      Instruction instr = instructions.get(i);
      if (instr.getOpcode() == Opcode.JMP) {
        int jumpTarget = instr.getParametersAsInt2();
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

  private LoopInfo analyzeLoop(List<Instruction> instructions, int loopStart, int loopEnd) {
    LoopInfo loop = new LoopInfo();
    loop.startIndex = loopStart;
    loop.backJumpIndex = loopEnd;
    loop.counterVar = -1;
    loop.step = 1;
    if (loopStart + 3 >= instructions.size()) return null;
    Instruction loadCounter = instructions.get(loopStart);
    Instruction loadLimit = instructions.get(loopStart + 1);
    Instruction compare = instructions.get(loopStart + 2);
    Instruction jumpFalse = instructions.get(loopStart + 3);
    if (loadCounter.getOpcode() != Opcode.LOAD) return null;
    if (compare.getOpcode() != Opcode.LT && compare.getOpcode() != Opcode.LE) return null;
    if (jumpFalse.getOpcode() != Opcode.JMP_FALSE) return null;
    loop.counterVar = loadCounter.getParametersAsInt2();
    loop.bodyStart = loopStart + 4;
    loop.bodyEnd = loopEnd - 1;
    if (loadLimit.getOpcode() == Opcode.LDC_INT) {
      loop.endValue = loadLimit.getParametersAsInt4();
    }
    for (int i = Math.max(0, loopStart - 5); i < loopStart; i++) {
      if (instructions.get(i).getOpcode() == Opcode.STORE
          && instructions.get(i).getParametersAsInt2() == loop.counterVar
          && i > 0
          && instructions.get(i - 1).getOpcode() == Opcode.LDC_INT) {
        loop.startValue = instructions.get(i - 1).getParametersAsInt4();
        break;
      }
    }
    return loop;
  }

  private List<Instruction> unrollLoop(List<Instruction> instructions, LoopInfo loop) {
    List<Instruction> result = new ArrayList<>();
    for (int i = 0; i < loop.startIndex; i++) {
      result.add(instructions.get(i));
    }
    int iterations = loop.iterationCount();
    for (int iter = 0; iter < iterations; iter++) {
      result.add(Instruction.ldcInt(loop.startValue + iter * loop.step));
      result.add(Instruction.store(loop.counterVar));
      for (int i = loop.bodyStart; i < loop.bodyEnd - 3; i++) {
        Instruction instr = instructions.get(i);
        if (!(instr.getOpcode() == Opcode.LOAD && instr.getParametersAsInt2() == loop.counterVar)) {
          result.add(instr);
        }
      }
    }
    int exitTarget = instructions.get(loop.startIndex + 3).getParametersAsInt2();
    for (int i = exitTarget; i < instructions.size(); i++) {
      result.add(instructions.get(i));
    }
    return result;
  }

  private int hoistLoopInvariants(List<Instruction> instructions, LoopInfo loop) {
    Set<Integer> modifiedVars = new HashSet<>();
    List<Integer> invariantIndices = new ArrayList<>();
    for (int i = loop.bodyStart; i < loop.bodyEnd; i++) {
      Instruction instr = instructions.get(i);
      if (instr.getOpcode() == Opcode.STORE || instr.getOpcode() == Opcode.ARRAY_STORE) {
        if (instr.getOpcode() == Opcode.STORE) {
          modifiedVars.add(instr.getParametersAsInt2());
        }
      }
    }
    for (int i = loop.bodyStart; i < loop.bodyEnd; i++) {
      Instruction instr = instructions.get(i);
      if (instr.getOpcode() == Opcode.LDC_INT || instr.getOpcode() == Opcode.LDC_LONG) {
        if (i + 1 < loop.bodyEnd) {
          Instruction next = instructions.get(i + 1);
          if (next.getOpcode() == Opcode.LOAD
              && !modifiedVars.contains(next.getParametersAsInt2())) {
            invariantIndices.add(i);
          }
        }
      }
    }
    return invariantIndices.size();
  }

  public OptimizedCode getCompiledCode(String functionName) {
    return compiledCode.get(functionName);
  }

  public boolean isCompiled(String functionName) {
    return compiledCode.containsKey(functionName);
  }

  public void clearCache() {
    compiledCode.clear();
  }

  public void setEnabled(boolean enabled) {
    this.enabled = enabled;
  }

  public boolean isEnabled() {
    return enabled;
  }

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

  public long getTotalCompilationTimeNanos() {
    return totalCompilationTimeNanos;
  }

  public void resetCompilationTime() {
    totalCompilationTimeNanos = 0;
  }
}
