package com.maxim;

import com.maxim.bytecode.Bytecode;
import com.maxim.bytecode.Instruction;
import com.maxim.bytecode.Opcode;
import com.maxim.vm.VirtualMachine;
import com.maxim.vm.VMException;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты виртуальной машины
 */
public class VMTest {

    @Test
    void testSimpleAddition() {
        // Программа: 2 + 3
        Bytecode bytecode = new Bytecode();
        bytecode.emit(Instruction.ldcInt(2));
        bytecode.emit(Instruction.ldcInt(3));
        bytecode.emit(Opcode.ADD);
        bytecode.emit(Opcode.PRINT_INT);
        bytecode.emit(Opcode.HALT);

        String output = captureOutput(() -> {
            VirtualMachine vm = new VirtualMachine(bytecode);
            vm.execute();
        });

        assertEquals("5", output.trim());
    }

    @Test
    void testArithmeticOperations() {
        // Программа: (10 + 5) * 2 - 3 = 27
        Bytecode bytecode = new Bytecode();
        bytecode.emit(Instruction.ldcInt(10));
        bytecode.emit(Instruction.ldcInt(5));
        bytecode.emit(Opcode.ADD);           // [15]
        bytecode.emit(Instruction.ldcInt(2));
        bytecode.emit(Opcode.MUL);           // [30]
        bytecode.emit(Instruction.ldcInt(3));
        bytecode.emit(Opcode.SUB);           // [27]
        bytecode.emit(Opcode.PRINT_INT);
        bytecode.emit(Opcode.HALT);

        String output = captureOutput(() -> {
            VirtualMachine vm = new VirtualMachine(bytecode);
            vm.execute();
        });

        assertEquals("27", output.trim());
    }

    @Test
    void testBooleanOperations() {
        // Программа: true && false || true
        Bytecode bytecode = new Bytecode();
        bytecode.emit(Opcode.LDC_TRUE);
        bytecode.emit(Opcode.LDC_FALSE);
        bytecode.emit(Opcode.AND);           // [false]
        bytecode.emit(Opcode.LDC_TRUE);
        bytecode.emit(Opcode.OR);            // [true]
        bytecode.emit(Opcode.PRINT_BOOL);
        bytecode.emit(Opcode.HALT);

        String output = captureOutput(() -> {
            VirtualMachine vm = new VirtualMachine(bytecode);
            vm.execute();
        });

        assertEquals("true", output.trim());
    }

    @Test
    void testComparison() {
        // Программа: 5 < 10
        Bytecode bytecode = new Bytecode();
        bytecode.emit(Instruction.ldcInt(5));
        bytecode.emit(Instruction.ldcInt(10));
        bytecode.emit(Opcode.LT);
        bytecode.emit(Opcode.PRINT_BOOL);
        bytecode.emit(Opcode.HALT);

        String output = captureOutput(() -> {
            VirtualMachine vm = new VirtualMachine(bytecode);
            vm.execute();
        });

        assertEquals("true", output.trim());
    }

    @Test
    void testStringConstant() {
        // Программа: print("Hello, World!")
        Bytecode bytecode = new Bytecode();
        int strIndex = bytecode.addStringConstant("Hello, World!");
        bytecode.emit(Instruction.ldcString(strIndex));
        bytecode.emit(Opcode.PRINT_STRING);
        bytecode.emit(Opcode.HALT);

        String output = captureOutput(() -> {
            VirtualMachine vm = new VirtualMachine(bytecode);
            vm.execute();
        });

        assertEquals("Hello, World!", output.trim());
    }

    @Test
    void testDivisionByZero() {
        // Программа: 10 / 0
        Bytecode bytecode = new Bytecode();
        bytecode.emit(Instruction.ldcInt(10));
        bytecode.emit(Instruction.ldcInt(0));
        bytecode.emit(Opcode.DIV);

        assertThrows(VMException.class, () -> {
            VirtualMachine vm = new VirtualMachine(bytecode);
            vm.execute();
        });
    }

    @Test
    void testTypeError() {
        // Программа: "string" + 5 (должно упасть с type error)
        Bytecode bytecode = new Bytecode();
        int strIndex = bytecode.addStringConstant("test");
        bytecode.emit(Instruction.ldcString(strIndex));
        bytecode.emit(Instruction.ldcInt(5));
        bytecode.emit(Opcode.ADD);  // ADD ожидает int, получит string

        assertThrows(VMException.class, () -> {
            VirtualMachine vm = new VirtualMachine(bytecode);
            vm.execute();
        });
    }

    /**
     * Захватить вывод в System.out
     */
    private String captureOutput(Runnable runnable) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintStream oldOut = System.out;
        try {
            System.setOut(new PrintStream(baos));
            runnable.run();
            return baos.toString();
        } finally {
            System.setOut(oldOut);
        }
    }
}
