package com.maxim.bytecode;

import java.util.*;

public class Bytecode {
  private final List<Instruction> instructions = new ArrayList<>();
  private final List<String> stringConstants = new ArrayList<>();
  private final List<FunctionMetadata> functions = new ArrayList<>();
  private final Map<String, Integer> functionIndexMap = new HashMap<>();

  public int emit(Instruction instruction) {
    int address = instructions.size();
    instructions.add(instruction);
    return address;
  }

  public void emit(Opcode opcode) {
    emit(new Instruction(opcode));
  }

  public int addStringConstant(String value) {
    int index = stringConstants.indexOf(value);
    if (index != -1) {
      return index;
    }
    stringConstants.add(value);
    return stringConstants.size() - 1;
  }

  public String getStringConstant(int index) {
    if (index < 0 || index >= stringConstants.size()) {
      throw new IndexOutOfBoundsException("String constant index out of bounds: " + index);
    }
    return stringConstants.get(index);
  }

  public void registerFunction(FunctionMetadata metadata) {
    int index = functions.size();
    functions.add(metadata);
    functionIndexMap.put(metadata.name(), index);
  }

  public void updateFunction(String name, FunctionMetadata metadata) {
    Integer index = functionIndexMap.get(name);
    if (index == null) {
      throw new IllegalArgumentException("Function not found: " + name);
    }
    functions.set(index, metadata);
  }

  public FunctionMetadata getFunction(String name) {
    Integer index = functionIndexMap.get(name);
    if (index == null) {
      return null;
    }
    return functions.get(index);
  }

  public FunctionMetadata getFunctionByIndex(int index) {
    if (index < 0 || index >= functions.size()) {
      throw new IndexOutOfBoundsException("Function index out of bounds: " + index);
    }
    return functions.get(index);
  }

  public int getFunctionIndex(String name) {
    Integer index = functionIndexMap.get(name);
    if (index == null) {
      throw new IllegalArgumentException("Function not found: " + name);
    }
    return index;
  }

  public int getFunctionCount() {
    return functions.size();
  }

  public void replaceInstructions(List<Instruction> newInstructions) {
    instructions.clear();
    instructions.addAll(newInstructions);
  }

  public Instruction getInstruction(int address) {
    if (address < 0 || address >= instructions.size()) {
      throw new IndexOutOfBoundsException("Instruction address out of bounds: " + address);
    }
    return instructions.get(address);
  }

  public void patchInstruction(int address, Instruction instruction) {
    if (address < 0 || address >= instructions.size()) {
      throw new IndexOutOfBoundsException("Instruction address out of bounds: " + address);
    }
    instructions.set(address, instruction);
  }

  public int size() {
    return instructions.size();
  }

  public List<Instruction> getInstructions() {
    return instructions;
  }

  public List<String> getStringConstants() {
    return stringConstants;
  }

  public Collection<FunctionMetadata> getFunctions() {
    return functions;
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < size(); i++) {
      var instr = getInstruction(i);
      sb.append(String.format("%3d: %s\n", i, formatInstruction(instr, this)));
    }
    return sb.toString();
  }

  private static String formatInstruction(com.maxim.bytecode.Instruction instr, Bytecode bytecode) {
    var opcode = instr.getOpcode();
    return switch (opcode) {
      case LDC_INT -> String.format("LDC_INT %d", instr.getParametersAsInt4());
      case LDC_LONG -> String.format("LDC_LONG %d", instr.getParametersAsLong8());
      case LDC_STRING ->
          String.format(
              "LDC_STRING %d (\"%s\")",
              instr.getParametersAsInt2(), bytecode.getStringConstant(instr.getParametersAsInt2()));
      case LOAD -> String.format("LOAD %d", instr.getParametersAsInt2());
      case STORE -> String.format("STORE %d", instr.getParametersAsInt2());
      case JMP -> String.format("JMP %d", instr.getParametersAsInt2());
      case JMP_FALSE -> String.format("JMP_FALSE %d", instr.getParametersAsInt2());
      case JMP_TRUE -> String.format("JMP_TRUE %d", instr.getParametersAsInt2());
      case CALL -> {
        int funcIdx = instr.getParametersAsInt2();
        var func = bytecode.getFunctionByIndex(funcIdx);
        yield String.format("CALL %d (%s)", funcIdx, func.name());
      }
      default -> opcode.toString();
    };
  }
}
