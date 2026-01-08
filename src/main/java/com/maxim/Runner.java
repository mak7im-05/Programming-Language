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
import java.nio.file.Paths;
import java.util.List;

/**
 * Точка входа для выполнения программ на нашем языке.
 * Использование: java Runner <file.lang>
 */
public class Runner {
    public static void main(String[] args) {
        if (args.length == 0) {
            System.err.println("Usage: java Runner <source-file>");
            System.exit(1);
        }

        String filename = args[0];
        
        try {
            // 1. Читаем исходный код
            String source = Files.readString(Paths.get(filename));
            
            // 2. Запускаем компиляцию и выполнение
            run(source);
            
        } catch (IOException e) {
            System.err.println("Error reading file: " + e.getMessage());
            System.exit(1);
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    /**
     * Запустить исходный код: Lexer → Parser → Compiler → VM
     */
    public static void run(String source) {
        System.out.println("=== LEXER ===");
        Lexer lexer = new Lexer(source);
        List<Token> tokens = lexer.getTokens();
        System.out.println("Tokens: " + tokens.size());
        
        System.out.println("\n=== PARSER ===");
        Parser parser = new Parser(tokens);
        ProgramNode program = parser.parseProgram();
        System.out.println("AST built successfully");
        
        System.out.println("\n=== COMPILER ===");
        Compiler compiler = new Compiler();
        Bytecode bytecode = compiler.compile(program);
        System.out.println("Instructions: " + bytecode.size());
        System.out.println("Functions: " + bytecode.getFunctions().size());
        
        // Показываем байткод (опционально)
        System.out.println("\n=== BYTECODE ===");
        printBytecode(bytecode);
        
        System.out.println("\n=== EXECUTION ===");
        VirtualMachine vm = new VirtualMachine(bytecode);
        vm.execute();
        
        System.out.println("\n=== DONE ===");
    }
    
    /**
     * Вывести байткод в читаемом формате
     */
    private static void printBytecode(Bytecode bytecode) {
        for (int i = 0; i < bytecode.size(); i++) {
            var instr = bytecode.getInstruction(i);
            System.out.printf("%3d: %s\n", i, formatInstruction(instr, bytecode));
        }
    }
    
    private static String formatInstruction(com.maxim.bytecode.Instruction instr, Bytecode bytecode) {
        var opcode = instr.getOpcode();
        
        return switch (opcode) {
            case LDC_INT -> String.format("LDC_INT %d", instr.getParametersAsInt4());
            case LDC_LONG -> String.format("LDC_LONG %d", instr.getParametersAsLong8());
            case LDC_STRING -> String.format("LDC_STRING %d (\"%s\")", 
                instr.getParametersAsInt2(), 
                bytecode.getStringConstant(instr.getParametersAsInt2()));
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
