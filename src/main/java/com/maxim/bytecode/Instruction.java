package com.maxim.bytecode;

import java.util.Arrays;
import java.util.Objects;

/**
 * Представляет одну инструкцию в байт-коде.
 * Содержит код операции и параметры переменной длины.
 */
public class Instruction {
    private final Opcode opcode;
    private final byte[] parameters; // Параметры инструкции (0-4 байта обычно)

    public Instruction(Opcode opcode) {
        this(opcode, new byte[0]);
    }

    public Instruction(Opcode opcode, byte[] parameters) {
        this.opcode = opcode;
        this.parameters = parameters;
    }

    public static Instruction ldcInt(int value) {
        byte[] params = new byte[4];
        params[0] = (byte) ((value >> 24) & 0xFF);
        params[1] = (byte) ((value >> 16) & 0xFF);
        params[2] = (byte) ((value >> 8) & 0xFF);
        params[3] = (byte) (value & 0xFF);
        return new Instruction(Opcode.LDC_INT, params);
    }

    public static Instruction ldcLong(long value) {
        byte[] params = new byte[8];
        params[0] = (byte) ((value >> 56) & 0xFF);
        params[1] = (byte) ((value >> 48) & 0xFF);
        params[2] = (byte) ((value >> 40) & 0xFF);
        params[3] = (byte) ((value >> 32) & 0xFF);
        params[4] = (byte) ((value >> 24) & 0xFF);
        params[5] = (byte) ((value >> 16) & 0xFF);
        params[6] = (byte) ((value >> 8) & 0xFF);
        params[7] = (byte) (value & 0xFF);
        return new Instruction(Opcode.LDC_LONG, params);
    }

    public static Instruction ldcString(int index) {
        return new Instruction(Opcode.LDC_STRING, encode2Bytes(index));
    }

    public static Instruction load(int index) {
        return new Instruction(Opcode.LOAD, encode2Bytes(index));
    }

    public static Instruction store(int index) {
        return new Instruction(Opcode.STORE, encode2Bytes(index));
    }

    public static Instruction jmp(int offset) {
        return new Instruction(Opcode.JMP, encode2Bytes(offset));
    }

    public static Instruction jmpFalse(int offset) {
        return new Instruction(Opcode.JMP_FALSE, encode2Bytes(offset));
    }

    public static Instruction jmpTrue(int offset) {
        return new Instruction(Opcode.JMP_TRUE, encode2Bytes(offset));
    }

    public static Instruction call(int functionIndex) {
        return new Instruction(Opcode.CALL, encode2Bytes(functionIndex));
    }

    public static Instruction newArray(int size) {
        return new Instruction(Opcode.NEW_ARRAY, encode2Bytes(size));
    }

    public static Instruction arrayLoad() {
        return new Instruction(Opcode.ARRAY_LOAD);
    }

    public static Instruction arrayStore() {
        return new Instruction(Opcode.ARRAY_STORE);
    }

    public static Instruction arrayLength() {
        return new Instruction(Opcode.ARRAY_LENGTH);
    }

    public static Instruction dup() {
        return new Instruction(Opcode.DUP);
    }

    public static Instruction arraySwap() {
        return new Instruction(Opcode.ARRAY_SWAP);
    }

    private static byte[] encode2Bytes(int value) {
        byte[] params = new byte[2];
        params[0] = (byte) ((value >> 8) & 0xFF);
        params[1] = (byte) (value & 0xFF);
        return params;
    }

    public Opcode getOpcode() {
        return opcode;
    }

    public byte[] getParameters() {
        return parameters;
    }

    public int getParametersAsInt4() {
        if (parameters.length < 4) {
            throw new IllegalArgumentException("Expected 4 bytes, got " + parameters.length);
        }
        return ((parameters[0] & 0xFF) << 24) |
                ((parameters[1] & 0xFF) << 16) |
                ((parameters[2] & 0xFF) << 8) |
                (parameters[3] & 0xFF);
    }

    public int getParametersAsInt2() {
        if (parameters.length < 2) {
            throw new IllegalArgumentException("Expected 2 bytes, got " + parameters.length);
        }
        return ((parameters[0] & 0xFF) << 8) | (parameters[1] & 0xFF);
    }

    public long getParametersAsLong8() {
        if (parameters.length < 8) {
            throw new IllegalArgumentException("Expected 8 bytes, got " + parameters.length);
        }
        return ((long)(parameters[0] & 0xFF) << 56) |
                ((long)(parameters[1] & 0xFF) << 48) |
                ((long)(parameters[2] & 0xFF) << 40) |
                ((long)(parameters[3] & 0xFF) << 32) |
                ((long)(parameters[4] & 0xFF) << 24) |
                ((long)(parameters[5] & 0xFF) << 16) |
                ((long)(parameters[6] & 0xFF) << 8) |
                (long)(parameters[7] & 0xFF);
    }

    @Override
    public String toString() {
        if (parameters.length == 0) {
            return opcode.name();
        }
        if (parameters.length == 8) {
            return opcode.name() + " " + getParametersAsLong8();
        }
        if (parameters.length == 4) {
            return opcode.name() + " " + getParametersAsInt4();
        }
        if (parameters.length == 2) {
            return opcode.name() + " " + getParametersAsInt2();
        }
        return opcode.name() + " " + Arrays.toString(parameters);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Instruction that = (Instruction) o;
        return opcode == that.opcode && Arrays.equals(parameters, that.parameters);
    }

    @Override
    public int hashCode() {
        return Objects.hash(opcode, Arrays.hashCode(parameters));
    }
}
