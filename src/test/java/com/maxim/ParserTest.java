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

    @Test
    void testArrayLiteral() {
        Parser parser = parserFromSource("[1, 2, 3];");
        ProgramNode program = parser.parseProgram();

        assertEquals(1, program.declaration().size());
        ExpressionStatementNode stmt = (ExpressionStatementNode) program.declaration().getFirst();
        assertInstanceOf(ArrayLiteralNode.class, stmt.getExpression());

        ArrayLiteralNode arr = (ArrayLiteralNode) stmt.getExpression();
        assertEquals(3, arr.getElements().size());

        assertEquals(1, arr.getElements().get(0).getValue());
        assertEquals(2, arr.getElements().get(1).getValue());
        assertEquals(3, arr.getElements().get(2).getValue());
    }

    @Test
    void testEmptyArrayLiteral() {
        Parser parser = parserFromSource("[];");
        ProgramNode program = parser.parseProgram();

        ExpressionStatementNode stmt = (ExpressionStatementNode) program.declaration().getFirst();
        ArrayLiteralNode arr = (ArrayLiteralNode) stmt.getExpression();
        assertEquals(0, arr.getElements().size());
    }

    @Test
    void testArrayAccess() {
        Parser parser = parserFromSource("arr[0];");
        ProgramNode program = parser.parseProgram();

        ExpressionStatementNode stmt = (ExpressionStatementNode) program.declaration().getFirst();
        assertInstanceOf(ArrayAccessNode.class, stmt.getExpression());

        ArrayAccessNode access = (ArrayAccessNode) stmt.getExpression();
        assertInstanceOf(IdentifierNode.class, access.getArray());
        assertEquals("arr", ((IdentifierNode) access.getArray()).getIdentifier());

        assertInstanceOf(LiteralNode.class, access.getIndex());
        assertEquals(0, ((LiteralNode) access.getIndex()).getValue());
    }

    @Test
    void testNestedArrayAccess() {
        Parser parser = parserFromSource("arr[arr[0]];");
        ProgramNode program = parser.parseProgram();

        ExpressionStatementNode stmt = (ExpressionStatementNode) program.declaration().getFirst();
        ArrayAccessNode outer = (ArrayAccessNode) stmt.getExpression();

        assertInstanceOf(ArrayAccessNode.class, outer.getIndex());
        ArrayAccessNode inner = (ArrayAccessNode) outer.getIndex();
        assertEquals("arr", ((IdentifierNode) inner.getArray()).getIdentifier());
    }

    @Test
    void testMemberAccess() {
        Parser parser = parserFromSource("arr.length;");
        ProgramNode program = parser.parseProgram();

        ExpressionStatementNode stmt = (ExpressionStatementNode) program.declaration().getFirst();
        assertInstanceOf(MemberAccessNode.class, stmt.getExpression());

        MemberAccessNode member = (MemberAccessNode) stmt.getExpression();
        assertEquals("arr", ((IdentifierNode) member.getObject()).getIdentifier());
        assertEquals("length", member.getMember());
    }

    @Test
    void testArrayTypeDeclaration() {
        Parser parser = parserFromSource("int[] arr = [1, 2];");
        ProgramNode program = parser.parseProgram();

        assertEquals(1, program.declaration().size());
        VariableNode var = (VariableNode) program.declaration().getFirst();

        assertEquals("int[]", var.getType());
        assertEquals("arr", var.getName());
        assertInstanceOf(ArrayLiteralNode.class, var.getInitializer());

        ArrayLiteralNode arr = (ArrayLiteralNode) var.getInitializer();
        assertEquals(2, arr.getElements().size());
    }

    @Test
    void testArrayAccessInExpression() {
        Parser parser = parserFromSource("int x = arr[0] + arr[1];");
        ProgramNode program = parser.parseProgram();

        VariableNode var = (VariableNode) program.declaration().getFirst();
        assertInstanceOf(BinaryNode.class, var.getInitializer());

        BinaryNode binary = (BinaryNode) var.getInitializer();
        assertInstanceOf(ArrayAccessNode.class, binary.getLeft());
        assertInstanceOf(ArrayAccessNode.class, binary.getRight());
    }

    @Test
    void testBooleanArrayDeclaration() {
        Parser parser = parserFromSource("boolean[] flags = [true, false];");
        ProgramNode program = parser.parseProgram();

        VariableNode var = (VariableNode) program.declaration().getFirst();
        assertEquals("boolean[]", var.getType());
        assertEquals("flags", var.getName());

        ArrayLiteralNode arr = (ArrayLiteralNode) var.getInitializer();
        assertEquals(2, arr.getElements().size());
        assertEquals(true, arr.getElements().get(0).getValue());
        assertEquals(false, arr.getElements().get(1).getValue());
    }

    @Test
    void testStringArrayDeclaration() {
        Parser parser = parserFromSource("string[] names;");
        ProgramNode program = parser.parseProgram();

        VariableNode var = (VariableNode) program.declaration().getFirst();
        assertEquals("string[]", var.getType());
        assertEquals("names", var.getName());
    }

    @Test
    void testStringArrayWithInitializer() {
        Parser parser = parserFromSource("string[] names = [\"Artem\", \"Semen\"];");
        ProgramNode program = parser.parseProgram();

        VariableNode var = (VariableNode) program.declaration().getFirst();
        assertEquals("string[]", var.getType());
        assertEquals("names", var.getName());

        ArrayLiteralNode arr = (ArrayLiteralNode) var.getInitializer();
        assertEquals(2, arr.getElements().size());
        assertEquals("Artem", arr.getElements().get(0).getValue());
        assertEquals("Semen", arr.getElements().get(1).getValue());
    }

    @Test
    void testStringLiteral() {
        Parser parser = parserFromSource("string s = \"hello\";");
        ProgramNode program = parser.parseProgram();

        VariableNode var = (VariableNode) program.declaration().getFirst();
        assertEquals("string", var.getType());
        LiteralNode literal = (LiteralNode) var.getInitializer();
        assertEquals("hello", literal.getValue());
    }

    @Test
    void testLongLiteral() {
        Parser parser = parserFromSource("long x = 123L;");
        ProgramNode program = parser.parseProgram();

        VariableNode var = (VariableNode) program.declaration().getFirst();
        assertEquals("long", var.getType());
        LiteralNode literal = (LiteralNode) var.getInitializer();
        assertEquals(123L, literal.getValue());
    }

    @Test
    void testLongArrayDeclaration() {
        Parser parser = parserFromSource("long[] nums = [1L, 2L, 3L];");
        ProgramNode program = parser.parseProgram();

        VariableNode var = (VariableNode) program.declaration().getFirst();
        assertEquals("long[]", var.getType());
        assertEquals("nums", var.getName());

        ArrayLiteralNode arr = (ArrayLiteralNode) var.getInitializer();
        assertEquals(3, arr.getElements().size());
        assertEquals(1L, arr.getElements().get(0).getValue());
        assertEquals(2L, arr.getElements().get(1).getValue());
        assertEquals(3L, arr.getElements().get(2).getValue());
    }

    @Test
    void testArrayAccessInVariableDeclaration() {
        Parser parser = parserFromSource("int x = arr[1];");
        ProgramNode program = parser.parseProgram();

        assertEquals(1, program.declaration().size());
        VariableNode var = (VariableNode) program.declaration().getFirst();
        assertEquals("int", var.getType());
        assertEquals("x", var.getName());
        
        assertInstanceOf(ArrayAccessNode.class, var.getInitializer());
        ArrayAccessNode access = (ArrayAccessNode) var.getInitializer();
        assertEquals("arr", ((IdentifierNode) access.getArray()).getIdentifier());
        assertEquals(1, ((LiteralNode) access.getIndex()).getValue());
    }

    @Test
    void testArrayElementAssignment() {
        Parser parser = parserFromSource("arr[0] = 1;");
        ProgramNode program = parser.parseProgram();

        assertEquals(1, program.declaration().size());
        ExpressionStatementNode stmt = (ExpressionStatementNode) program.declaration().getFirst();
        AssignmentNode assignment = (AssignmentNode) stmt.getExpression();
        
        assertInstanceOf(ArrayAccessNode.class, assignment.getTarget());
        ArrayAccessNode target = (ArrayAccessNode) assignment.getTarget();
        assertEquals("arr", ((IdentifierNode) target.getArray()).getIdentifier());
        assertEquals(0, ((LiteralNode) target.getIndex()).getValue());
        
        assertInstanceOf(LiteralNode.class, assignment.getValue());
        assertEquals(1, ((LiteralNode) assignment.getValue()).getValue());
    }

    @Test
    void testVariableAssignmentFromArrayElement() {
        Parser parser = parserFromSource("x = arr[1];");
        ProgramNode program = parser.parseProgram();

        assertEquals(1, program.declaration().size());
        ExpressionStatementNode stmt = (ExpressionStatementNode) program.declaration().getFirst();
        AssignmentNode assignment = (AssignmentNode) stmt.getExpression();
        
        assertInstanceOf(IdentifierNode.class, assignment.getTarget());
        assertEquals("x", ((IdentifierNode) assignment.getTarget()).getIdentifier());
        
        assertInstanceOf(ArrayAccessNode.class, assignment.getValue());
        ArrayAccessNode value = (ArrayAccessNode) assignment.getValue();
        assertEquals("arr", ((IdentifierNode) value.getArray()).getIdentifier());
        assertEquals(1, ((LiteralNode) value.getIndex()).getValue());
    }

    @Test
    void testWhileLoop() {
        String code = """
                while (x > 0) {
                    x = x - 1;
                }
                """;
        Parser parser = parserFromSource(code);
        ProgramNode program = parser.parseProgram();

        assertEquals(1, program.declaration().size());
        ASTNode node = program.declaration().getFirst();
        assertInstanceOf(WhileNode.class, node);

        WhileNode whileNode = (WhileNode) node;
        assertInstanceOf(BinaryNode.class, whileNode.getCondition());
        BinaryNode condition = (BinaryNode) whileNode.getCondition();
        assertEquals(TokenType.GREATER, condition.getOperator().tokenType());

        assertNotNull(whileNode.getBody());
        assertEquals(1, whileNode.getBody().getStatements().size());
    }

    @Test
    void testForLoop() {
        String code = """
                for (int i = 0; i < 10; i = i + 1) {
                    print(i);
                }
                """;
        Parser parser = parserFromSource(code);
        ProgramNode program = parser.parseProgram();

        ASTNode node = program.declaration().getFirst();
        assertInstanceOf(ForNode.class, node);

        ForNode forNode = (ForNode) node;

        assertInstanceOf(VariableNode.class, forNode.getInitializer());
        VariableNode init = (VariableNode) forNode.getInitializer();
        assertEquals("i", init.getName());
        assertEquals("int", init.getType());

        assertInstanceOf(BinaryNode.class, forNode.getCondition());
        BinaryNode condition = (BinaryNode) forNode.getCondition();
        assertEquals(TokenType.LESS, condition.getOperator().tokenType());

        assertNotNull(forNode.getUpdate());

        assertNotNull(forNode.getBody());
        assertEquals(1, forNode.getBody().getStatements().size());
    }

    @Test
    void testForLoopWithoutInitializer() {
        String code = """
                for (; i < 10; i = i + 1) {
                    print(i);
                }
                """;
        Parser parser = parserFromSource(code);
        ProgramNode program = parser.parseProgram();

        ForNode forNode = (ForNode) program.declaration().getFirst();
        assertNull(forNode.getInitializer());
        assertNotNull(forNode.getCondition());
        assertNotNull(forNode.getUpdate());
    }

    @Test
    void testForLoopWithoutCondition() {
        String code = """
                for (int i = 0; ; i = i + 1) {
                    print(i);
                }
                """;
        Parser parser = parserFromSource(code);
        ProgramNode program = parser.parseProgram();

        ForNode forNode = (ForNode) program.declaration().getFirst();
        assertNotNull(forNode.getInitializer());
        assertNull(forNode.getCondition());
        assertNotNull(forNode.getUpdate());
    }

    @Test
    void testForLoopWithoutIncrement() {
        String code = """
                for (int i = 0; i < 10; ) {
                    print(i);
                }
                """;
        Parser parser = parserFromSource(code);
        ProgramNode program = parser.parseProgram();

        assertEquals(1, program.declaration().size());
        ForNode forNode = (ForNode) program.declaration().getFirst();
        assertNotNull(forNode.getInitializer());
        assertNotNull(forNode.getCondition());
        assertNull(forNode.getUpdate());
    }

    @Test
    void testForLoopInfinite() {
        String code = """
                for (;;) {
                    print(x);
                }
                """;
        Parser parser = parserFromSource(code);
        ProgramNode program = parser.parseProgram();

        assertEquals(1, program.declaration().size());
        ForNode forNode = (ForNode) program.declaration().getFirst();
        assertNull(forNode.getInitializer());
        assertNull(forNode.getCondition());
        assertNull(forNode.getUpdate());
        assertNotNull(forNode.getBody());
    }

    @Test
    void testForLoopWithExpressionInitializer() {
        String code = """
                for (i = 0; i < 10; i = i + 1) {
                    print(i);
                }
                """;
        Parser parser = parserFromSource(code);
        ProgramNode program = parser.parseProgram();

        ForNode forNode = (ForNode) program.declaration().getFirst();
        assertInstanceOf(ExpressionStatementNode.class, forNode.getInitializer());
        assertNotNull(forNode.getCondition());
        assertNotNull(forNode.getUpdate());
    }

    @Test
    void testForLoopOnlyCondition() {
        String code = """
                for (; i < 10; ) {
                    i = i + 1;
                }
                """;
        Parser parser = parserFromSource(code);
        ProgramNode program = parser.parseProgram();

        assertEquals(1, program.declaration().size());
        ForNode forNode = (ForNode) program.declaration().getFirst();
        assertNull(forNode.getInitializer());
        assertNotNull(forNode.getCondition());
        assertNull(forNode.getUpdate());
    }

    @Test
    void testForLoopComplexExpressions() {
        String code = """
                for (int i = 0; i < 10 && x > 0; i = i + 1) {
                    print(i);
                }
                """;
        Parser parser = parserFromSource(code);
        ProgramNode program = parser.parseProgram();

        ForNode forNode = (ForNode) program.declaration().getFirst();
        assertNotNull(forNode.getInitializer());

        assertInstanceOf(BinaryNode.class, forNode.getCondition());
        BinaryNode condition = (BinaryNode) forNode.getCondition();
        assertEquals(TokenType.AND, condition.getOperator().tokenType());
    }

    @Test
    void testNestedLoops() {
        String code = """
                for (int i = 0; i < 10; i = i + 1) {
                    while (x > 0) {
                        x = x - 1;
                    }
                }
                """;
        Parser parser = parserFromSource(code);
        ProgramNode program = parser.parseProgram();

        ForNode forNode = (ForNode) program.declaration().getFirst();
        assertEquals(1, forNode.getBody().getStatements().size());
        assertInstanceOf(WhileNode.class, forNode.getBody().getStatements().getFirst());
    }

    @Test
    void testVoidFunctionDeclaration() {
        String code = """
                void printNumber(int x) {
                    return;
                }
                """;
        Parser parser = parserFromSource(code);
        ProgramNode program = parser.parseProgram();

        assertEquals(1, program.declaration().size());
        ASTNode node = program.declaration().getFirst();
        assertInstanceOf(FunctionNode.class, node);

        FunctionNode func = (FunctionNode) node;
        assertEquals("printNumber", func.getName());
        assertEquals("void", func.getReturnType());
        assertEquals(1, func.getParams().size());
    }

    @Test
    void testVoidVariableDeclarationShouldFail() {
        String code = "void x = 5;";
        Parser parser = parserFromSource(code);

        assertThrows(Exception.class, parser::parseProgram);
    }

    @Test
    void testNullLiteral() {
        Parser parser = parserFromSource("string s = null;");
        ProgramNode program = parser.parseProgram();

        VariableNode var = (VariableNode) program.declaration().getFirst();
        assertEquals("string", var.getType());
        assertEquals("s", var.getName());

        LiteralNode literal = (LiteralNode) var.getInitializer();
        assertNull(literal.getValue());
    }

    @Test
    void testNullInExpression() {
        Parser parser = parserFromSource("boolean b = x == null;");
        ProgramNode program = parser.parseProgram();

        VariableNode var = (VariableNode) program.declaration().getFirst();
        assertEquals("boolean", var.getType());

        BinaryNode binary = (BinaryNode) var.getInitializer();
        assertEquals(TokenType.EQUAL, binary.getOperator().tokenType());
        assertInstanceOf(IdentifierNode.class, binary.getLeft());
        assertInstanceOf(LiteralNode.class, binary.getRight());
        assertNull(((LiteralNode) binary.getRight()).getValue());
    }

}
