package com.maxim.vm;

import com.maxim.bytecode.Bytecode;
import com.maxim.bytecode.FunctionMetadata;
import com.maxim.bytecode.Instruction;
import com.maxim.bytecode.Opcode;
import com.maxim.exception.VMException;
import com.maxim.jit.JITCompiler;
import com.maxim.jit.MemoizationCache;
import com.maxim.jit.Profiler;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Stack;

public class VirtualMachine {
  private static final int GC_THRESHOLD = 10000;
  private final Bytecode bytecode;
  private final Stack<Object> operandStack = new Stack<>();
  private final Stack<CallFrame> callStack = new Stack<>();
  private final CallFrame globalFrame;
  private final Heap heap = new Heap();
  private final Profiler profiler;
  private final JITCompiler jitCompiler;
  private final MemoizationCache memoCache;
  private final boolean jitEnabled;
  private int ip = 0;
  private String lastCalledFunction = null;
  private List<Object> lastFunctionArgs = null;
  private final Map<String, Boolean> functionHasArraysCache = new HashMap<>();
  private final Map<String, Integer> memoizationHits = new HashMap<>();
  private final Map<String, Integer> memoizationMisses = new HashMap<>();
  private final Map<String, Boolean> memoizationEnabled = new HashMap<>();
  private static final int MEMOIZATION_EVALUATION_COUNT = 50;
  private static final double MEMOIZATION_MIN_HIT_RATE = 0.05;

  public VirtualMachine(Bytecode bytecode) {
    this(bytecode, true);
  }

  public VirtualMachine(Bytecode bytecode, boolean enableJIT) {
    this(bytecode, enableJIT, 3, 10000);
  }

  public VirtualMachine(Bytecode bytecode, boolean enableJIT, int jitThreshold, int gcThreshold) {
    this.bytecode = bytecode;
    this.globalFrame = new CallFrame(0, 256);
    this.jitEnabled = enableJIT;
    this.profiler = new Profiler(jitThreshold);
    this.jitCompiler = new JITCompiler(profiler);
    this.memoCache = new MemoizationCache();
    if (enableJIT) {
      for (FunctionMetadata func : bytecode.getFunctions()) {
        profiler.registerFunction(func.name(), func.startAddress(), func.startAddress() + 100);
      }
    } else {
      memoCache.setEnabled(false);
    }
  }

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

  private void executeInstruction(Instruction instr) {
    Opcode opcode = instr.getOpcode();
    switch (opcode) {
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
      case ADD ->
          binaryNumericOp(
              (a, b) -> {
                if (a instanceof Long || b instanceof Long) {
                  return toLong(a) + toLong(b);
                }
                return (Integer) a + (Integer) b;
              });
      case SUB ->
          binaryNumericOp(
              (a, b) -> {
                if (a instanceof Long || b instanceof Long) {
                  return toLong(a) - toLong(b);
                }
                return (Integer) a - (Integer) b;
              });
      case MUL ->
          binaryNumericOp(
              (a, b) -> {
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
      case EQ -> compareOp(Object::equals);
      case NE -> compareOp((a, b) -> !a.equals(b));
      case LT -> compareNumericOp((a, b) -> a < b);
      case LE -> compareNumericOp((a, b) -> a <= b);
      case GT -> compareNumericOp((a, b) -> a > b);
      case GE -> compareNumericOp((a, b) -> a >= b);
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
      case CALL -> {
        int functionIndex = instr.getParametersAsInt2();
        FunctionMetadata func = bytecode.getFunctionByIndex(functionIndex);
        if (jitEnabled) {
          Boolean hasArrayParamsCached = functionHasArraysCache.get(func.name());
          boolean hasArrayParams;
          if (hasArrayParamsCached == null) {
            hasArrayParams = hasArrayParameters(func.parameterCount());
            functionHasArraysCache.put(func.name(), hasArrayParams);
          } else {
            hasArrayParams = hasArrayParamsCached;
          }
          if (!hasArrayParams) {
            Boolean memoEnabled = memoizationEnabled.get(func.name());
            if (memoEnabled == null) {
              memoEnabled = true;
              memoizationEnabled.put(func.name(), true);
            }
            if (memoEnabled) {
              List<Object> args = collectFunctionArgs(func.parameterCount());
              Object cachedResult = memoCache.get(func.name(), args);
              if (cachedResult != null) {
                int hits = memoizationHits.getOrDefault(func.name(), 0) + 1;
                memoizationHits.put(func.name(), hits);
                for (int i = 0; i < func.parameterCount(); i++) {
                  operandStack.pop();
                }
                operandStack.push(cachedResult);
              } else {
                int misses = memoizationMisses.getOrDefault(func.name(), 0) + 1;
                memoizationMisses.put(func.name(), misses);
                int hits = memoizationHits.getOrDefault(func.name(), 0);
                int total = hits + misses;
                if (total >= MEMOIZATION_EVALUATION_COUNT) {
                  double hitRate = (double) hits / total;
                  if (hitRate < MEMOIZATION_MIN_HIT_RATE) {
                    memoizationEnabled.put(func.name(), false);
                  }
                }
                lastCalledFunction = func.name();
                lastFunctionArgs = new ArrayList<>(args);
                profiler.recordFunctionCall(func.name());
                if (profiler.isHot(func.name()) && !jitCompiler.isCompiled(func.name())) {
                  jitCompiler.compile(
                      func.name(), bytecode, func.startAddress(), func.startAddress() + 100);
                }
                callFunction(func);
              }
            } else {
              profiler.recordFunctionCall(func.name());
              if (profiler.isHot(func.name()) && !jitCompiler.isCompiled(func.name())) {
                jitCompiler.compile(
                    func.name(), bytecode, func.startAddress(), func.startAddress() + 100);
              }
              callFunction(func);
            }
          } else {
            profiler.recordFunctionCall(func.name());
            if (profiler.isHot(func.name()) && !jitCompiler.isCompiled(func.name())) {
              jitCompiler.compile(
                  func.name(), bytecode, func.startAddress(), func.startAddress() + 100);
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
        if (jitEnabled && lastCalledFunction != null && lastFunctionArgs != null) {
          memoCache.put(lastCalledFunction, lastFunctionArgs, returnValue);
          lastCalledFunction = null;
          lastFunctionArgs = null;
        }
        returnFromFunction();
        operandStack.push(returnValue);
      }
      case POP -> operandStack.pop();
      case DUP -> {
        Object value = operandStack.peek();
        operandStack.push(value);
      }
      case NEW_ARRAY -> {
        int size = instr.getParametersAsInt2();
        if (size < 0) {
          throw new VMException("Array size cannot be negative: " + size);
        }
        ArrayObject array = heap.allocate(new ArrayObject(size));
        operandStack.push(array);
      }
      case NEW_ARRAY_DYN -> {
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
          throw new VMException(
              "Type error: expected array, got " + arrayObj.getClass().getSimpleName());
        }
        Object value = array.get(index);
        operandStack.push(value);
      }
      case ARRAY_STORE -> {
        Object value = operandStack.pop();
        int index = popInt();
        Object arrayObj = operandStack.pop();
        if (!(arrayObj instanceof ArrayObject array)) {
          throw new VMException(
              "Type error: expected array, got " + arrayObj.getClass().getSimpleName());
        }
        array.set(index, value);
      }
      case ARRAY_LENGTH -> {
        Object arrayObj = operandStack.pop();
        if (!(arrayObj instanceof ArrayObject array)) {
          throw new VMException(
              "Type error: expected array, got " + arrayObj.getClass().getSimpleName());
        }
        operandStack.push(array.getLength());
      }
      case ARRAY_SWAP -> {
        int j = popInt();
        int i = popInt();
        Object arrayObj = operandStack.pop();
        if (!(arrayObj instanceof ArrayObject array)) {
          throw new VMException(
              "Type error: expected array, got " + arrayObj.getClass().getSimpleName());
        }
        Object temp = array.get(i);
        array.set(i, array.get(j));
        array.set(j, temp);
      }
      case PRINT -> {
        Object value = operandStack.pop();
        System.out.println(value);
      }
      default -> throw new VMException("Unknown opcode: " + opcode);
    }
    if (heap.size() >= GC_THRESHOLD) {
      runGarbageCollector();
    }
  }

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

  private List<Object> collectFunctionArgs(int paramCount) {
    List<Object> args = new ArrayList<>(paramCount);
    int stackSize = operandStack.size();
    for (int i = stackSize - paramCount; i < stackSize; i++) {
      args.add(operandStack.get(i));
    }
    return args;
  }

  private void callFunction(FunctionMetadata func) {
    CallFrame frame = new CallFrame(ip, func.localVariableCount());
    Object[] params = new Object[func.parameterCount()];
    for (int i = func.parameterCount() - 1; i >= 0; i--) {
      params[i] = operandStack.pop();
    }
    for (int i = 0; i < params.length; i++) {
      frame.setLocalVariables(i, params[i]);
    }
    callStack.push(frame);
    ip = func.startAddress();
  }

  private void returnFromFunction() {
    if (callStack.isEmpty()) {
      throw new VMException("Call stack underflow - return without call");
    }
    CallFrame frame = callStack.pop();
    ip = frame.getReturnAddress();
  }

  private CallFrame getCurrentFrame() {
    if (callStack.isEmpty()) {
      return globalFrame;
    }
    return callStack.peek();
  }

  private void binaryNumericOp(NumericBinaryOp op) {
    Object b = operandStack.pop();
    Object a = operandStack.pop();
    if (!(a instanceof Integer || a instanceof Long)) {
      throw new VMException(
          "Type error: expected numeric type, got " + a.getClass().getSimpleName());
    }
    if (!(b instanceof Integer || b instanceof Long)) {
      throw new VMException(
          "Type error: expected numeric type, got " + b.getClass().getSimpleName());
    }
    operandStack.push(op.apply(a, b));
  }

  private long toLong(Object obj) {
    if (obj instanceof Long) {
      return (Long) obj;
    } else if (obj instanceof Integer) {
      return ((Integer) obj).longValue();
    }
    throw new VMException("Cannot convert to long: " + obj.getClass().getSimpleName());
  }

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

  private void compareOp(ObjectCompareOp op) {
    Object b = operandStack.pop();
    Object a = operandStack.pop();
    operandStack.push(op.compare(a, b));
  }

  private void runGarbageCollector() {
    List<HeapObject> roots = new ArrayList<>();
    for (Object obj : operandStack) {
      if (obj instanceof HeapObject heapObject) {
        roots.add(heapObject);
      }
    }
    for (CallFrame frame : callStack) {
      for (int i = 0; i < frame.getLocalCount(); i++) {
        Object local = frame.getLocalVariableUnsafe(i);
        if (local instanceof HeapObject heapObject) {
          roots.add(heapObject);
        }
      }
    }
    for (int i = 0; i < globalFrame.getLocalCount(); i++) {
      Object local = globalFrame.getLocalVariableUnsafe(i);
      if (local instanceof HeapObject heapObject) {
        roots.add(heapObject);
      }
    }
    heap.collectGarbage(roots);
  }

  private int popInt() {
    Object value = operandStack.pop();
    if (!(value instanceof Integer)) {
      throw new VMException("Type error: expected int, got " + value.getClass().getSimpleName());
    }
    return (Integer) value;
  }

  private boolean popBool() {
    Object value = operandStack.pop();
    if (!(value instanceof Boolean)) {
      throw new VMException(
          "Type error: expected boolean, got " + value.getClass().getSimpleName());
    }
    return (Boolean) value;
  }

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

  public long getJitCompilationTimeNanos() {
    return jitCompiler.getTotalCompilationTimeNanos();
  }

  public JITCompiler getJitCompiler() {
    return jitCompiler;
  }

  public Profiler getProfiler() {
    return profiler;
  }
}
