package com.maxim;

import com.maxim.bytecode.Bytecode;
import com.maxim.bytecode.FunctionMetadata;
import com.maxim.bytecode.Instruction;
import com.maxim.bytecode.Opcode;
import com.maxim.compiler.Compiler;
import com.maxim.lexer.Lexer;
import com.maxim.lexer.Token;
import com.maxim.parser.Parser;
import com.maxim.parser.ast.ProgramNode;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для компилятора.
 * Проверяют корректность генерации байт-кода из AST.
 */
public class CompilerTest {

    private Bytecode compile(String source) {
        Lexer lexer = new Lexer(source);
        List<Token> tokens = lexer.getTokens();
        Parser parser = new Parser(tokens);
        ProgramNode program = parser.parseProgram();
        Compiler compiler = new Compiler();
        return compiler.compile(program);
    }

    private boolean hasOpcode(Bytecode bytecode, Opcode opcode) {
        for (Instruction inst : bytecode.getInstructions()) {
            if (inst.getOpcode() == opcode) {
                return true;
            }
        }
        return false;
    }

    // ============ Литералы ============

    @Test
    void testCompileIntegerLiteral() {
        Bytecode bytecode = compile("42;");
        assertNotNull(bytecode);
        assertFalse(bytecode.getInstructions().isEmpty());
        assertEquals(Opcode.LDC_INT, bytecode.getInstructions().getFirst().getOpcode());
    }

    @Test
    void testCompileStringLiteral() {
        // Проверяем что строковые литералы компилируются
        Bytecode bytecode = compile("string a = \"hello\";");
        assertNotNull(bytecode);
        assertEquals("hello", bytecode.getStringConstants().getFirst());
        // Строковые выражения компилируются как expression statements
    }

    @Test
    void testCompileBooleanLiterals() {
        Bytecode bytecode = compile("true; false;");
        assertTrue(hasOpcode(bytecode, Opcode.LDC_TRUE));
        assertTrue(hasOpcode(bytecode, Opcode.LDC_FALSE));
    }

    // ============ Переменные ============

    @Test
    void testCompileVariableDeclaration() {
        Bytecode bytecode = compile("int x = 10;");
        assertTrue(hasOpcode(bytecode, Opcode.LDC_INT));
        assertTrue(hasOpcode(bytecode, Opcode.STORE));
    }

    @Test
    void testCompileVariableLoad() {
        Bytecode bytecode = compile("int x = 5; int y = x;");
        assertTrue(hasOpcode(bytecode, Opcode.LOAD));
        assertTrue(hasOpcode(bytecode, Opcode.STORE));
    }

    // ============ Арифметические операции ============

    @Test
    void testCompileAddition() {
        Bytecode bytecode = compile("int x = 5 + 3;");
        assertTrue(hasOpcode(bytecode, Opcode.ADD));
        assertTrue(hasOpcode(bytecode, Opcode.STORE));
    }

    @Test
    void testCompileSubtraction() {
        Bytecode bytecode = compile("int x = 10 - 5;");
        assertTrue(hasOpcode(bytecode, Opcode.SUB));
    }

    @Test
    void testCompileMultiplication() {
        Bytecode bytecode = compile("int x = 2 * 3;");
        assertTrue(hasOpcode(bytecode, Opcode.MUL));
    }

    @Test
    void testCompileDivision() {
        Bytecode bytecode = compile("int x = 10 / 2;");
        assertTrue(hasOpcode(bytecode, Opcode.DIV));
    }

    @Test
    void testCompileModulo() {
        Bytecode bytecode = compile("int x = 10 % 3;");
        assertTrue(hasOpcode(bytecode, Opcode.MOD));
    }

    // ============ Сравнения ============

    @Test
    void testCompileComparison() {
        Bytecode bytecode = compile("boolean x = 5 > 3;");
        assertTrue(hasOpcode(bytecode, Opcode.GT));
    }

    @Test
    void testCompileEquality() {
        Bytecode bytecode = compile("boolean x = 5 == 5;");
        assertTrue(hasOpcode(bytecode, Opcode.EQ));
    }

    @Test
    void testCompileInequality() {
        Bytecode bytecode = compile("boolean x = 5 != 3;");
        assertTrue(hasOpcode(bytecode, Opcode.NE));
    }

    // ============ Логические операции ============

    @Test
    void testCompileLogicalAnd() {
        Bytecode bytecode = compile("boolean x = true && false;");
        assertTrue(hasOpcode(bytecode, Opcode.AND));
    }

    @Test
    void testCompileLogicalOr() {
        Bytecode bytecode = compile("boolean x = true || false;");
        assertTrue(hasOpcode(bytecode, Opcode.OR));
    }

    @Test
    void testCompileLogicalNot() {
        Bytecode bytecode = compile("boolean x = !true;");
        assertTrue(hasOpcode(bytecode, Opcode.NOT));
    }

    // ============ Функции ============

    @Test
    void testCompileSimpleFunction() {
        String code = """
                int add(int a, int b) {
                    return a + b;
                }
                """;
        Bytecode bytecode = compile(code);

        assertEquals(1, bytecode.getFunctionCount());
        FunctionMetadata func = bytecode.getFunctionByIndex(0);
        assertEquals("add", func.name());
        assertEquals("int", func.returnType());
        assertEquals(2, func.parameterCount());
    }

    @Test
    void testCompileMultipleFunctions() {
        String code = """
                int add(int a, int b) {
                    return a + b;
                }
                int multiply(int x, int y) {
                    return x * y;
                }
                """;
        Bytecode bytecode = compile(code);

        assertEquals(2, bytecode.getFunctionCount());
    }

    @Test
    void testCompileReturnStatement() {
        String code = """
                int getValue() {
                    return 42;
                }
                """;
        Bytecode bytecode = compile(code);

        assertTrue(hasOpcode(bytecode, Opcode.RET_VALUE));
    }

    // ============ Управление потоком ============

    @Test
    void testCompileIfStatement() {
        String code = """
                int x = 5;
                if (x > 3) {
                    x = 10;
                }
                """;
        Bytecode bytecode = compile(code);

        assertTrue(hasOpcode(bytecode, Opcode.JMP_FALSE));
    }

    @Test
    void testCompileIfElseStatement() {
        String code = """
                int x = 5;
                if (x > 3) {
                    x = 10;
                } else {
                    x = 1;
                }
                """;
        Bytecode bytecode = compile(code);

        assertTrue(hasOpcode(bytecode, Opcode.JMP_FALSE));
        assertTrue(hasOpcode(bytecode, Opcode.JMP));
    }

    @Test
    void testCompileWhileLoop() {
        String code = """
                int x = 0;
                while (x < 10) {
                    x = x + 1;
                }
                """;
        Bytecode bytecode = compile(code);

        assertTrue(hasOpcode(bytecode, Opcode.JMP_FALSE));
        assertTrue(hasOpcode(bytecode, Opcode.JMP));
        assertTrue(hasOpcode(bytecode, Opcode.ADD));
    }

    @Test
    void testCompileWhileLoopWithMultipleStatements() {
        String code = """
                int x = 5;
                int y = 0;
                while (x > 0) {
                    y = y + x;
                    x = x - 1;
                }
                """;
        Bytecode bytecode = compile(code);

        assertTrue(hasOpcode(bytecode, Opcode.JMP_FALSE));
        assertTrue(hasOpcode(bytecode, Opcode.JMP));
        assertTrue(hasOpcode(bytecode, Opcode.ADD));
        assertTrue(hasOpcode(bytecode, Opcode.SUB));
    }

    @Test
    void testCompileForLoop() {
        String code = """
                for (int i = 0; i < 10; i = i + 1) {
                    int x = i;
                }
                """;
        Bytecode bytecode = compile(code);

        assertTrue(hasOpcode(bytecode, Opcode.JMP_FALSE));
        assertTrue(hasOpcode(bytecode, Opcode.JMP));
        assertTrue(hasOpcode(bytecode, Opcode.ADD));
    }

    @Test
    void testCompileForLoopWithBody() {
        String code = """
                int sum = 0;
                for (int i = 1; i <= 5; i = i + 1) {
                    sum = sum + i;
                }
                """;
        Bytecode bytecode = compile(code);

        assertTrue(hasOpcode(bytecode, Opcode.JMP_FALSE));
        assertTrue(hasOpcode(bytecode, Opcode.JMP));
        assertTrue(hasOpcode(bytecode, Opcode.ADD));
        assertTrue(hasOpcode(bytecode, Opcode.LE));
    }

    @Test
    void testCompileNestedWhileLoops() {
        String code = """
                int x = 0;
                while (x < 3) {
                    int y = 0;
                    while (y < 2) {
                        y = y + 1;
                    }
                    x = x + 1;
                }
                """;
        Bytecode bytecode = compile(code);

        assertTrue(hasOpcode(bytecode, Opcode.JMP_FALSE));
        assertTrue(hasOpcode(bytecode, Opcode.JMP));
    }

    @Test
    void testCompileForLoopWithDecrement() {
        String code = """
                for (int i = 5; i > 0; i = i - 1) {
                    int x = i;
                }
                """;
        Bytecode bytecode = compile(code);

        assertTrue(hasOpcode(bytecode, Opcode.JMP_FALSE));
        assertTrue(hasOpcode(bytecode, Opcode.SUB));
    }

    @Test
    void testCompileRecursiveFactorial() {
        String code = """
            int fact(int n) {
                if (n <= 1) {
                    return 1;
                }
                return n * fact(n - 1);
            }
            """;

        Bytecode bytecode = compile(code);

        // Функция зарегистрирована
        assertEquals(1, bytecode.getFunctionCount());

        FunctionMetadata func = bytecode.getFunctionByIndex(0);
        assertEquals("fact", func.name());
        assertEquals("int", func.returnType());
        assertEquals(1, func.parameterCount());

        // Проверяем ключевые инструкции
        assertTrue(hasOpcode(bytecode, Opcode.JMP_FALSE), "if должен компилироваться в JMP_FALSE");
        assertTrue(hasOpcode(bytecode, Opcode.CALL), "рекурсивный вызов должен компилироваться в CALL");
        assertTrue(hasOpcode(bytecode, Opcode.MUL), "факториал должен использовать MUL");
        assertTrue(hasOpcode(bytecode, Opcode.RET_VALUE), "функция должна возвращать значение");
    }


    @Test
    void testCompileComplexExpression() {
        String code = """
                int x = (5 + 3) * 2;
                """;
        Bytecode bytecode = compile(code);

        assertTrue(hasOpcode(bytecode, Opcode.ADD));
        assertTrue(hasOpcode(bytecode, Opcode.MUL));
    }

    // ============ Вспомогательные тесты ============

    @Test
    void testBytecodeToString() {
        Bytecode bytecode = compile("int x = 42;");
        String output = bytecode.toString();
        
        assertNotNull(output);
        assertTrue(output.contains("BYTECODE"));
        assertTrue(output.contains("Instructions"));
    }

    @Test
    void testEmptyProgram() {
        Bytecode bytecode = compile("");
        assertNotNull(bytecode);
        assertNotNull(bytecode.getInstructions());
    }

    @Test
    void testBytecodeDefaultValue() {
        Bytecode bytecode = compile("int x; long a; boolean b; string s;");

        assertTrue(hasOpcode(bytecode, Opcode.LDC_INT));
        assertTrue(hasOpcode(bytecode, Opcode.LDC_LONG));
        assertTrue(hasOpcode(bytecode, Opcode.LDC_STRING));
        assertTrue(hasOpcode(bytecode, Opcode.LDC_FALSE));
    }
}
