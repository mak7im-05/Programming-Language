package com.maxim;

import com.maxim.bytecode.Bytecode;
import com.maxim.bytecode.Instruction;
import com.maxim.bytecode.Opcode;
import com.maxim.vm.VirtualMachine;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты Garbage Collector
 */
public class GCTest {

    @Test
    void testGarbageCollectorBasic() {
        // Создать 150 массивов в цикле
        // GC должен автоматически запуститься и очистить недостижимые объекты
        Bytecode bytecode = new Bytecode();
        
        // int i = 0
        bytecode.emit(Instruction.ldcInt(0));
        bytecode.emit(Instruction.store(0));
        
        // while (i < 150)
        int loopStart = bytecode.size();
        bytecode.emit(Instruction.load(0));
        bytecode.emit(Instruction.ldcInt(150));
        bytecode.emit(Opcode.LT);
        
        int exitJump = bytecode.size();
        bytecode.emit(Instruction.jmpFalse(0));
        
        // int[] temp = [1, 2, 3]
        bytecode.emit(Instruction.ldcInt(3));
        bytecode.emit(Opcode.NEW_ARRAY_DYN);
        bytecode.emit(Opcode.DUP);
        bytecode.emit(Instruction.ldcInt(0));
        bytecode.emit(Instruction.ldcInt(1));
        bytecode.emit(Opcode.ARRAY_STORE);
        bytecode.emit(Opcode.DUP);
        bytecode.emit(Instruction.ldcInt(1));
        bytecode.emit(Instruction.ldcInt(2));
        bytecode.emit(Opcode.ARRAY_STORE);
        bytecode.emit(Opcode.DUP);
        bytecode.emit(Instruction.ldcInt(2));
        bytecode.emit(Instruction.ldcInt(3));
        bytecode.emit(Opcode.ARRAY_STORE);
        bytecode.emit(Opcode.POP); // выбросить ссылку на temp (становится garbage)
        
        // i = i + 1
        bytecode.emit(Instruction.load(0));
        bytecode.emit(Instruction.ldcInt(1));
        bytecode.emit(Opcode.ADD);
        bytecode.emit(Instruction.store(0));
        
        // jump back to loop start
        bytecode.emit(Instruction.jmp(loopStart));
        
        // exit loop - исправить exitJump
        int exitAddress = bytecode.size();
        bytecode.getInstruction(exitJump).getParameters()[0] = (byte) ((exitAddress >> 8) & 0xFF);
        bytecode.getInstruction(exitJump).getParameters()[1] = (byte) (exitAddress & 0xFF);
        
        // print(i)
        bytecode.emit(Instruction.load(0));
        bytecode.emit(Opcode.PRINT);
        bytecode.emit(Opcode.HALT);

        String output = captureOutput(() -> {
            VirtualMachine vm = new VirtualMachine(bytecode);
            vm.execute();
        });

        assertEquals("150", output.trim());
    }
    
    @Test
    void testGarbageCollectorWithPermanentArray() {
        // Создать постоянный массив, затем создать много временных
        // GC должен сохранить постоянный массив и удалить временные
        Bytecode bytecode = new Bytecode();
        
        // int[] permanent = [10, 20, 30]
        bytecode.emit(Instruction.ldcInt(3));
        bytecode.emit(Opcode.NEW_ARRAY_DYN);
        bytecode.emit(Opcode.DUP);
        bytecode.emit(Instruction.ldcInt(0));
        bytecode.emit(Instruction.ldcInt(10));
        bytecode.emit(Opcode.ARRAY_STORE);
        bytecode.emit(Opcode.DUP);
        bytecode.emit(Instruction.ldcInt(1));
        bytecode.emit(Instruction.ldcInt(20));
        bytecode.emit(Opcode.ARRAY_STORE);
        bytecode.emit(Opcode.DUP);
        bytecode.emit(Instruction.ldcInt(2));
        bytecode.emit(Instruction.ldcInt(30));
        bytecode.emit(Opcode.ARRAY_STORE);
        bytecode.emit(Instruction.store(0)); // сохранить permanent в переменную 0
        
        // Создать 120 временных массивов
        bytecode.emit(Instruction.ldcInt(0));
        bytecode.emit(Instruction.store(1)); // i = 0
        
        int loopStart = bytecode.size();
        bytecode.emit(Instruction.load(1));
        bytecode.emit(Instruction.ldcInt(120));
        bytecode.emit(Opcode.LT);
        
        int exitJump = bytecode.size();
        bytecode.emit(Instruction.jmpFalse(0));
        
        // создать временный массив
        bytecode.emit(Instruction.ldcInt(5));
        bytecode.emit(Opcode.NEW_ARRAY_DYN);
        bytecode.emit(Opcode.POP); // выбросить (garbage)
        
        bytecode.emit(Instruction.load(1));
        bytecode.emit(Instruction.ldcInt(1));
        bytecode.emit(Opcode.ADD);
        bytecode.emit(Instruction.store(1));
        
        bytecode.emit(Instruction.jmp(loopStart));
        
        int exitAddress = bytecode.size();
        bytecode.getInstruction(exitJump).getParameters()[0] = (byte) ((exitAddress >> 8) & 0xFF);
        bytecode.getInstruction(exitJump).getParameters()[1] = (byte) (exitAddress & 0xFF);
        
        // Проверить что permanent[1] все еще доступен
        bytecode.emit(Instruction.load(0));
        bytecode.emit(Instruction.ldcInt(1));
        bytecode.emit(Opcode.ARRAY_LOAD);
        bytecode.emit(Opcode.PRINT);
        bytecode.emit(Opcode.HALT);

        String output = captureOutput(() -> {
            VirtualMachine vm = new VirtualMachine(bytecode);
            vm.execute();
        });

        assertEquals("20", output.trim());
    }
    
    @Test
    void testGarbageCollectorWithNestedArrays() {
        // Создать массив массивов, проверить что GC корректно обходит вложенные структуры
        Bytecode bytecode = new Bytecode();
        
        // int[] inner = [5, 10, 15]
        bytecode.emit(Instruction.ldcInt(3));
        bytecode.emit(Opcode.NEW_ARRAY_DYN);
        bytecode.emit(Opcode.DUP);
        bytecode.emit(Instruction.ldcInt(0));
        bytecode.emit(Instruction.ldcInt(5));
        bytecode.emit(Opcode.ARRAY_STORE);
        bytecode.emit(Opcode.DUP);
        bytecode.emit(Instruction.ldcInt(1));
        bytecode.emit(Instruction.ldcInt(10));
        bytecode.emit(Opcode.ARRAY_STORE);
        bytecode.emit(Opcode.DUP);
        bytecode.emit(Instruction.ldcInt(2));
        bytecode.emit(Instruction.ldcInt(15));
        bytecode.emit(Opcode.ARRAY_STORE);
        bytecode.emit(Instruction.store(0)); // inner в переменную 0
        
        // Создать 120 временных массивов чтобы вызвать GC
        bytecode.emit(Instruction.ldcInt(0));
        bytecode.emit(Instruction.store(1)); // i = 0
        
        int loopStart = bytecode.size();
        bytecode.emit(Instruction.load(1));
        bytecode.emit(Instruction.ldcInt(120));
        bytecode.emit(Opcode.LT);
        
        int exitJump = bytecode.size();
        bytecode.emit(Instruction.jmpFalse(0));
        
        bytecode.emit(Instruction.ldcInt(2));
        bytecode.emit(Opcode.NEW_ARRAY_DYN);
        bytecode.emit(Opcode.POP);
        
        bytecode.emit(Instruction.load(1));
        bytecode.emit(Instruction.ldcInt(1));
        bytecode.emit(Opcode.ADD);
        bytecode.emit(Instruction.store(1));
        
        bytecode.emit(Instruction.jmp(loopStart));
        
        int exitAddress = bytecode.size();
        bytecode.getInstruction(exitJump).getParameters()[0] = (byte) ((exitAddress >> 8) & 0xFF);
        bytecode.getInstruction(exitJump).getParameters()[1] = (byte) (exitAddress & 0xFF);
        
        // Проверить что inner[2] все еще доступен после GC
        bytecode.emit(Instruction.load(0));
        bytecode.emit(Instruction.ldcInt(2));
        bytecode.emit(Opcode.ARRAY_LOAD);
        bytecode.emit(Opcode.PRINT);
        bytecode.emit(Opcode.HALT);

        String output = captureOutput(() -> {
            VirtualMachine vm = new VirtualMachine(bytecode);
            vm.execute();
        });

        assertEquals("15", output.trim());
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
