package com.maxim;

import com.maxim.bytecode.Bytecode;
import com.maxim.bytecode.Instruction;
import com.maxim.bytecode.Opcode;
import com.maxim.vm.VirtualMachine;
import com.maxim.exception.VMException;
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
        bytecode.emit(Opcode.PRINT);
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
        bytecode.emit(Opcode.PRINT);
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
        bytecode.emit(Opcode.PRINT);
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
        bytecode.emit(Opcode.PRINT);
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
        bytecode.emit(Opcode.PRINT);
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
    
    @Test
    void testArrayCreation() {
        // Создать массив размера 5 и вывести его длину
        Bytecode bytecode = new Bytecode();
        bytecode.emit(Instruction.ldcInt(5));        // размер
        bytecode.emit(Opcode.NEW_ARRAY_DYN);             // создать массив
        bytecode.emit(Opcode.ARRAY_LENGTH);          // получить длину
        bytecode.emit(Opcode.PRINT);                 // вывести
        bytecode.emit(Opcode.HALT);

        String output = captureOutput(() -> {
            VirtualMachine vm = new VirtualMachine(bytecode);
            vm.execute();
        });

        assertEquals("5", output.trim());
    }
    
    @Test
    void testArrayStoreAndLoad() {
        // arr[2] = 42; print arr[2]
        Bytecode bytecode = new Bytecode();
        bytecode.emit(Instruction.ldcInt(5));        // размер массива
        bytecode.emit(Opcode.NEW_ARRAY_DYN);             // создать массив
        bytecode.emit(Instruction.store(0));         // сохранить в переменную 0
        
        // arr[2] = 42
        bytecode.emit(Instruction.load(0));          // загрузить массив
        bytecode.emit(Instruction.ldcInt(2));        // индекс
        bytecode.emit(Instruction.ldcInt(42));       // значение
        bytecode.emit(Opcode.ARRAY_STORE);           // записать
        
        // print arr[2]
        bytecode.emit(Instruction.load(0));          // загрузить массив
        bytecode.emit(Instruction.ldcInt(2));        // индекс
        bytecode.emit(Opcode.ARRAY_LOAD);            // прочитать
        bytecode.emit(Opcode.PRINT);                 // вывести
        bytecode.emit(Opcode.HALT);

        String output = captureOutput(() -> {
            VirtualMachine vm = new VirtualMachine(bytecode);
            vm.execute();
        });

        assertEquals("42", output.trim());
    }
    
    @Test
    void testArrayMultipleElements() {
        // Создать массив [10, 20, 30] и вывести все элементы
        Bytecode bytecode = new Bytecode();
        bytecode.emit(Instruction.ldcInt(3));        // размер массива
        bytecode.emit(Opcode.NEW_ARRAY_DYN);             // создать массив
        bytecode.emit(Instruction.store(0));         // сохранить в переменную 0
        
        // arr[0] = 10
        bytecode.emit(Instruction.load(0));
        bytecode.emit(Instruction.ldcInt(0));
        bytecode.emit(Instruction.ldcInt(10));
        bytecode.emit(Opcode.ARRAY_STORE);
        
        // arr[1] = 20
        bytecode.emit(Instruction.load(0));
        bytecode.emit(Instruction.ldcInt(1));
        bytecode.emit(Instruction.ldcInt(20));
        bytecode.emit(Opcode.ARRAY_STORE);
        
        // arr[2] = 30
        bytecode.emit(Instruction.load(0));
        bytecode.emit(Instruction.ldcInt(2));
        bytecode.emit(Instruction.ldcInt(30));
        bytecode.emit(Opcode.ARRAY_STORE);
        
        // print arr[0]
        bytecode.emit(Instruction.load(0));
        bytecode.emit(Instruction.ldcInt(0));
        bytecode.emit(Opcode.ARRAY_LOAD);
        bytecode.emit(Opcode.PRINT);
        
        // print arr[1]
        bytecode.emit(Instruction.load(0));
        bytecode.emit(Instruction.ldcInt(1));
        bytecode.emit(Opcode.ARRAY_LOAD);
        bytecode.emit(Opcode.PRINT);
        
        // print arr[2]
        bytecode.emit(Instruction.load(0));
        bytecode.emit(Instruction.ldcInt(2));
        bytecode.emit(Opcode.ARRAY_LOAD);
        bytecode.emit(Opcode.PRINT);
        
        bytecode.emit(Opcode.HALT);

        String output = captureOutput(() -> {
            VirtualMachine vm = new VirtualMachine(bytecode);
            vm.execute();
        });

        String[] lines = output.trim().split("\n");
        assertEquals(3, lines.length);
        assertEquals("10", lines[0].trim());
        assertEquals("20", lines[1].trim());
        assertEquals("30", lines[2].trim());
    }
    
    @Test
    void testArrayIndexOutOfBounds() {
        // Попытка обратиться к arr[10] когда размер 5
        Bytecode bytecode = new Bytecode();
        bytecode.emit(Instruction.ldcInt(5));
        bytecode.emit(Opcode.NEW_ARRAY_DYN);
        bytecode.emit(Instruction.ldcInt(10));       // недопустимый индекс
        bytecode.emit(Opcode.ARRAY_LOAD);
        bytecode.emit(Opcode.HALT);

        assertThrows(ArrayIndexOutOfBoundsException.class, () -> {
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
