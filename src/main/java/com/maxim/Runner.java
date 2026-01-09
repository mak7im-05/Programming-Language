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
    private static final String SOURCE_FILE = "task1_factorial.lang";

    public static void main(String[] args) {
        try {
            String source = Files.readString(Path.of(SOURCE_FILE));
            run(source);
        } catch (IOException e) {
            System.err.println("Cannot read file: " + SOURCE_FILE);
            e.printStackTrace();
        }
    }

    public static void run(String source) {
        System.out.println("=== LEXER ===");
        Lexer lexer = new Lexer(source);
        List<Token> tokens = lexer.getTokens();
        System.out.println("count of token: " + tokens.size());

        System.out.println("\n=== PARSER ===");
        Parser parser = new Parser(tokens);
        ProgramNode program = parser.parseProgram();
        System.out.println(program);

        Compiler compiler = new Compiler();
        Bytecode bytecode = compiler.compile(program);

        System.out.println("\n=== BYTECODE ===");
        System.out.println(bytecode);

        System.out.println("\n=== EXECUTION ===");
        new VirtualMachine(bytecode).execute();
    }
}
