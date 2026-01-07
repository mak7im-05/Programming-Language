package com.maxim;

import com.maxim.lexer.Lexer;
import com.maxim.lexer.Token;
import com.maxim.lexer.TokenType;
import com.maxim.parser.Parser;
import com.maxim.parser.ast.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ParserTest {

    private Parser parserFromSource(String src) {
        Lexer lexer = new Lexer(src);
        List<Token> tokens = lexer.getTokens();
        return new Parser(tokens);
    }

    @Test
    void testVariableDeclaration() {
        Parser parser = parserFromSource("int x = 42;");
        ProgramNode program = parser.parseProgram();

        assertEquals(1, program.declaration().size());
        ASTNode stmt = program.declaration().getFirst();
        assertInstanceOf(VariableNode.class, stmt);

        VariableNode var = (VariableNode) stmt;
        assertEquals("int", var.getType());
        assertEquals("x", var.getName());
        assertInstanceOf(LiteralNode.class, var.getInitializer());

        LiteralNode getValue = (LiteralNode) var.getInitializer();
        assertEquals(42, getValue.getValue());
    }

    @Test
    void testIfElseStatement() {
        String code = """
                if (x > 5) {
                    return x;
                } else {
                    return 0;
                }
                """;
        Parser parser = parserFromSource(code);
        ProgramNode program = parser.parseProgram();

        assertEquals(1, program.declaration().size());
        ASTNode node = program.declaration().getFirst();
        assertInstanceOf(IfNode.class, node);

        IfNode ifNode = (IfNode) node;
        assertInstanceOf(BinaryNode.class, ifNode.getCondition());
        assertNotNull(ifNode.getThenBranch());
        assertNotNull(ifNode.getElseBranch());
    }

    @Test
    void testFunctionDeclaration() {
        String code = """
                int add(int a, int b) {
                    return a + b;
                }
                """;
        Parser parser = parserFromSource(code);
        ProgramNode program = parser.parseProgram();

        assertEquals(1, program.declaration().size());
        ASTNode node = program.declaration().getFirst();
        assertInstanceOf(FunctionNode.class, node);

        FunctionNode func = (FunctionNode) node;
        assertEquals("add", func.getName());

        assertEquals(2, func.getParams().size());
        assertEquals("a", func.getParams().get(0).name());
        assertEquals("b", func.getParams().get(1).name());

        assertNotNull(func.getBody());
    }

    @Test
    void testReturnStatement() {
        Parser parser = parserFromSource("return 123;");
        ProgramNode program = parser.parseProgram();

        assertEquals(1, program.declaration().size());
        ASTNode stmt = program.declaration().getFirst();
        assertInstanceOf(ReturnNode.class, stmt);

        ReturnNode ret = (ReturnNode) stmt;
        assertInstanceOf(LiteralNode.class, ret.getValue());
        assertEquals(123, ((LiteralNode) ret.getValue()).getValue());
    }

    @Test
    void testBinaryExpression() {
        Parser parser = parserFromSource("x + 2 * 3;");
        ProgramNode program = parser.parseProgram();

        assertEquals(1, program.declaration().size());
        ExpressionStatementNode exprStmt = (ExpressionStatementNode) program.declaration().getFirst();
        ExpressionNode expr = exprStmt.getExpression();

        assertInstanceOf(BinaryNode.class, expr);
        BinaryNode plus = (BinaryNode) expr;
        assertEquals(TokenType.PLUS, plus.getOperator().tokenType());

        assertInstanceOf(BinaryNode.class, plus.getRight());
        BinaryNode multiply = (BinaryNode) plus.getRight();
        assertEquals(TokenType.STAR, multiply.getOperator().tokenType());
    }

    @Test
    void testFunctionCall() {
        Parser parser = parserFromSource("add(1, 2);");
        ProgramNode program = parser.parseProgram();

        assertEquals(1, program.declaration().size());
        ExpressionStatementNode stmt = (ExpressionStatementNode) program.declaration().getFirst();
        ExpressionNode expr = stmt.getExpression();

        assertInstanceOf(CallNode.class, expr);
        CallNode call = (CallNode) expr;
        assertEquals(2, call.getArgs().size());
    }

    @Test
    void testBooleanLiteral() {
        Parser parser = parserFromSource("boolean flag = true;");
        ProgramNode program = parser.parseProgram();

        VariableNode var = (VariableNode) program.declaration().getFirst();
        assertEquals("boolean", var.getType());
        assertEquals("flag", var.getName());
        assertInstanceOf(LiteralNode.class, var.getInitializer());
        assertEquals(true, ((LiteralNode) var.getInitializer()).getValue());
    }

    @Test
    void testNestedBlocks() {
        String code = """
                    if (x > 0) {
                        if (y < 0) {
                            return x;
                        }
                    }
                """;
        Parser parser = parserFromSource(code);
        ProgramNode program = parser.parseProgram();

        IfNode outer = (IfNode) program.declaration().getFirst();
        IfNode inner = (IfNode) outer.getThenBranch().getStatements().getFirst();
        assertNotNull(inner.getThenBranch());
    }

    @Test
    void testUnaryOperators() {
        Parser parser = parserFromSource("int x = -5; boolean y = !true;");
        ProgramNode program = parser.parseProgram();

        VariableNode x = (VariableNode) program.declaration().get(0);
        assertInstanceOf(UnaryNode.class, x.getInitializer());

        VariableNode y = (VariableNode) program.declaration().get(1);
        assertInstanceOf(UnaryNode.class, y.getInitializer());
    }

    @Test
    void testLogicalExpressions() {
        Parser parser = parserFromSource("a && b || c;");
        ProgramNode program = parser.parseProgram();

        BinaryNode expr = (BinaryNode) ((ExpressionStatementNode) program.declaration().getFirst()).getExpression();
        assertEquals(TokenType.OR, expr.getOperator().tokenType());
        assertEquals(TokenType.AND, ((BinaryNode) expr.getLeft()).getOperator().tokenType());
    }

    @Test
    void testComparisonExpressions() {
        Parser parser = parserFromSource("x < y; x >= y; x == y;");
        ProgramNode program = parser.parseProgram();

        BinaryNode less = (BinaryNode) ((ExpressionStatementNode) program.declaration().get(0)).getExpression();
        assertEquals(TokenType.LESS, less.getOperator().tokenType());

        BinaryNode ge = (BinaryNode) ((ExpressionStatementNode) program.declaration().get(1)).getExpression();
        assertEquals(TokenType.GREATER_EQUAL, ge.getOperator().tokenType());

        BinaryNode eq = (BinaryNode) ((ExpressionStatementNode) program.declaration().get(2)).getExpression();
        assertEquals(TokenType.EQUAL, eq.getOperator().tokenType());
    }

    @Test
    void testFunctionNoParams() {
        String code = "int f() { return 0; }";
        Parser parser = parserFromSource(code);
        ProgramNode program = parser.parseProgram();

        FunctionNode func = (FunctionNode) program.declaration().getFirst();
        assertEquals(0, func.getParams().size());
    }

    @Test
    void testNestedFunctionCalls() {
        Parser parser = parserFromSource("foo(bar(1), baz(2, 3));");
        ProgramNode program = parser.parseProgram();

        CallNode call = (CallNode) ((ExpressionStatementNode) program.declaration().getFirst()).getExpression();
        assertEquals(2, call.getArgs().size());
        assertInstanceOf(CallNode.class, call.getArgs().getFirst());
    }

    @Test
    void testBooleanExpressions() {
        Parser parser = parserFromSource("boolean flag = !true || false && x > 0;");
        ProgramNode program = parser.parseProgram();

        VariableNode var = (VariableNode) program.declaration().getFirst();
        assertInstanceOf(UnaryNode.class, ((BinaryNode) var.getInitializer()).getLeft());
    }

    @Test
    void testExpressionWithParentheses() {
        String code = "int result = (1 + 2) * (3 - 4) / 2;";

        Parser parser = parserFromSource(code);
        ProgramNode program = parser.parseProgram();

        assertEquals(1, program.declaration().size());
        VariableNode var = (VariableNode) program.declaration().getFirst();
        assertEquals("result", var.getName());
        assertEquals("int", var.getType());

        ExpressionNode expr = var.getInitializer();
        assertInstanceOf(BinaryNode.class, expr);
        BinaryNode divide = (BinaryNode) expr;
        assertEquals(TokenType.SLASH, divide.getOperator().tokenType());

        assertInstanceOf(BinaryNode.class, divide.getLeft());
        BinaryNode multiply = (BinaryNode) divide.getLeft();
        assertEquals(TokenType.STAR, multiply.getOperator().tokenType());

        assertInstanceOf(BinaryNode.class, multiply.getLeft());
        BinaryNode add = (BinaryNode) multiply.getLeft();
        assertEquals(TokenType.PLUS, add.getOperator().tokenType());
        assertInstanceOf(LiteralNode.class, add.getLeft());
        assertEquals(1, ((LiteralNode) add.getLeft()).getValue());
        assertInstanceOf(LiteralNode.class, add.getRight());
        assertEquals(2, ((LiteralNode) add.getRight()).getValue());

        assertInstanceOf(BinaryNode.class, multiply.getRight());
        BinaryNode subtract = (BinaryNode) multiply.getRight();
        assertEquals(TokenType.MINUS, subtract.getOperator().tokenType());
        assertInstanceOf(LiteralNode.class, subtract.getLeft());
        assertEquals(3, ((LiteralNode) subtract.getLeft()).getValue());
        assertInstanceOf(LiteralNode.class, subtract.getRight());
        assertEquals(4, ((LiteralNode) subtract.getRight()).getValue());

        assertInstanceOf(LiteralNode.class, divide.getRight());
        assertEquals(2, ((LiteralNode) divide.getRight()).getValue());
    }

    @Test
    void testFactorialFunction() {
        String code = """
                    int factorial(int n) {
                        if (n <= 1) {
                            return 1;
                        } else {
                            return n * factorial(n - 1);
                        }
                    }
                """;

        Parser parser = parserFromSource(code);
        ProgramNode program = parser.parseProgram();

        assertEquals(1, program.declaration().size());

        ASTNode node = program.declaration().getFirst();
        assertInstanceOf(FunctionNode.class, node);

        FunctionNode func = (FunctionNode) node;
        assertEquals("factorial", func.getName());
        assertEquals("int", func.getReturnType());

        assertEquals(1, func.getParams().size());
        ParameterNode param = func.getParams().getFirst();
        assertEquals("n", param.name());
        assertEquals(TokenType.INT, param.type());

        BlockNode body = func.getBody();
        assertEquals(1, body.getStatements().size());

        ASTNode stmt = body.getStatements().getFirst();
        assertInstanceOf(IfNode.class, stmt);

        IfNode ifNode = (IfNode) stmt;

        assertInstanceOf(BinaryNode.class, ifNode.getCondition());
        BinaryNode condition = (BinaryNode) ifNode.getCondition();
        assertEquals(TokenType.LESS_EQUAL, condition.getOperator().tokenType());

        BlockNode thenBlock = ifNode.getThenBranch();
        assertEquals(1, thenBlock.getStatements().size());
        assertInstanceOf(ReturnNode.class, thenBlock.getStatements().getFirst());

        BlockNode elseBlock = ifNode.getElseBranch();
        assertEquals(1, elseBlock.getStatements().size());
        ReturnNode elseReturn = (ReturnNode) elseBlock.getStatements().getFirst();
        assertInstanceOf(BinaryNode.class, elseReturn.getValue());
        BinaryNode multiply = (BinaryNode) elseReturn.getValue();
        assertEquals(TokenType.STAR, multiply.getOperator().tokenType());

        assertInstanceOf(CallNode.class, multiply.getRight());
        CallNode recursiveCall = (CallNode) multiply.getRight();
        assertEquals("factorial", ((IdentifierNode) recursiveCall.getCallee()).getIdentifier());

        assertInstanceOf(BinaryNode.class, recursiveCall.getArgs().getFirst());
        BinaryNode nMinus1 = (BinaryNode) recursiveCall.getArgs().getFirst();
        assertEquals(TokenType.MINUS, nMinus1.getOperator().tokenType());
    }

    @Test
    void testLongLiteralDeclaration() {
        Parser parser = parserFromSource("long x = 123L;");
        ProgramNode program = parser.parseProgram();

        assertEquals(1, program.declaration().size());
        ASTNode stmt = program.declaration().getFirst();
        assertInstanceOf(VariableNode.class, stmt);

        VariableNode var = (VariableNode) stmt;
        assertEquals("long", var.getType());
        assertEquals("x", var.getName());
        assertInstanceOf(LiteralNode.class, var.getInitializer());

        LiteralNode literal = (LiteralNode) var.getInitializer();
        assertEquals(123L, literal.getValue());
        assertInstanceOf(Long.class, literal.getValue());
    }

    @Test
    void testLongLiteralMaxValue() {
        Parser parser = parserFromSource("long max = 9223372036854775807L;");
        ProgramNode program = parser.parseProgram();

        VariableNode var = (VariableNode) program.declaration().getFirst();
        LiteralNode literal = (LiteralNode) var.getInitializer();

        assertEquals(Long.MAX_VALUE, literal.getValue());
        assertInstanceOf(Long.class, literal.getValue());
    }

    @Test
    void testLongLiteralInExpression() {
        Parser parser = parserFromSource("long result = 100L + 200L;");
        ProgramNode program = parser.parseProgram();

        VariableNode var = (VariableNode) program.declaration().getFirst();
        assertInstanceOf(BinaryNode.class, var.getInitializer());

        BinaryNode binary = (BinaryNode) var.getInitializer();
        assertEquals(TokenType.PLUS, binary.getOperator().tokenType());

        LiteralNode left = (LiteralNode) binary.getLeft();
        LiteralNode right = (LiteralNode) binary.getRight();

        assertEquals(100L, left.getValue());
        assertEquals(200L, right.getValue());
        assertInstanceOf(Long.class, left.getValue());
        assertInstanceOf(Long.class, right.getValue());
    }

    @Test
    void testReturnLongLiteral() {
        Parser parser = parserFromSource("return 999L;");
        ProgramNode program = parser.parseProgram();

        ReturnNode ret = (ReturnNode) program.declaration().getFirst();
        LiteralNode literal = (LiteralNode) ret.getValue();

        assertEquals(999L, literal.getValue());
        assertInstanceOf(Long.class, literal.getValue());
    }
}
