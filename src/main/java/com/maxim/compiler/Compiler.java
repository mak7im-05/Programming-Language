package com.maxim.compiler;

import com.maxim.bytecode.Bytecode;
import com.maxim.bytecode.FunctionMetadata;
import com.maxim.bytecode.Instruction;
import com.maxim.bytecode.Opcode;
import com.maxim.exception.CompilationException;
import com.maxim.lexer.TokenType;
import com.maxim.parser.ast.*;
import java.util.*;

public class Compiler {
  private final Bytecode bytecode = new Bytecode();
  private final Deque<Scope> scopes = new ArrayDeque<>();
  private int breakTarget = -1;
  private int continueTarget = -1;
  private final Map<String, BuiltinFunction> builtins = new HashMap<>();

  public Compiler() {
    registerBuiltins();
  }

  private void registerBuiltins() {
    builtins.put("print", this::compileBuiltinPrint);
  }

  public Bytecode compile(ProgramNode program) {
    int jmpPlaceholder = bytecode.emit(Instruction.jmp(0));
    for (ASTNode node : program.declaration()) {
      if (node instanceof FunctionNode func) {
        preFunctionPass(func);
      }
    }
    for (ASTNode node : program.declaration()) {
      if (node instanceof FunctionNode func) {
        compileFunction(func);
      }
    }
    int mainStart = bytecode.size();
    bytecode.patchInstruction(jmpPlaceholder, Instruction.jmp(mainStart));
    resetVariableIndex();
    enterScope();
    for (ASTNode node : program.declaration()) {
      if (node instanceof StatementNode stmt) {
        compileStatement(stmt);
      }
    }
    exitScope();
    return bytecode;
  }

  private void preFunctionPass(FunctionNode function) {
    String name = function.getName();
    String returnType = function.getReturnType();
    int paramCount = function.getParams().size();
    FunctionMetadata metadata = new FunctionMetadata(name, returnType, paramCount, -1, -1);
    bytecode.registerFunction(metadata);
  }

  private void compileFunction(FunctionNode function) {
    resetVariableIndex();
    enterScope();
    String name = function.getName();
    int startAddress = bytecode.size();
    List<ParameterNode> params = function.getParams();
    for (ParameterNode param : params) {
      declareVariable(param.name());
    }
    BlockNode body = function.getBody();
    compileBlock(body);
    if (bytecode.getInstructions().isEmpty()
        || !(bytecode.getInstruction(bytecode.size() - 1).getOpcode() == Opcode.RET
            || bytecode.getInstruction(bytecode.size() - 1).getOpcode() == Opcode.RET_VALUE)) {
      bytecode.emit(Opcode.RET);
    }
    int localVarCount = nextVariableIndex;
    exitScope();
    FunctionMetadata metadata =
        new FunctionMetadata(
            name, function.getReturnType(), params.size(), startAddress, localVarCount);
    bytecode.updateFunction(name, metadata);
  }

  private void compileBlock(BlockNode block) {
    if (block == null) return;
    for (StatementNode stmt : block.getStatements()) {
      compileStatement(stmt);
    }
  }

  private void compileStatement(StatementNode stmt) {
    if (stmt instanceof VariableNode var) {
      compileVariable(var);
    } else if (stmt instanceof ExpressionStatementNode exprStmt) {
      compileExpressionStatement(exprStmt);
    } else if (stmt instanceof IfNode ifStmt) {
      compileIf(ifStmt);
    } else if (stmt instanceof WhileNode whileStmt) {
      compileWhile(whileStmt);
    } else if (stmt instanceof ForNode forStmt) {
      compileFor(forStmt);
    } else if (stmt instanceof ReturnNode returnStmt) {
      compileReturn(returnStmt);
    } else if (stmt instanceof BlockNode block) {
      enterScope();
      compileBlock(block);
      exitScope();
    }
  }

  private void compileVariable(VariableNode var) {
    if (var.getInitializer() != null) {
      compileExpression(var.getInitializer());
    } else {
      emitDefaultValue(var.getType());
    }
    int index = declareVariable(var.getName());
    bytecode.emit(Instruction.store(index));
  }

  private void emitDefaultValue(String type) {
    if (type.endsWith("[]")) {
      bytecode.emit(Instruction.newArray(0));
      return;
    }
    switch (type) {
      case "int" -> bytecode.emit(Instruction.ldcInt(0));
      case "long" -> bytecode.emit(Instruction.ldcLong(0L));
      case "boolean" -> bytecode.emit(Opcode.LDC_FALSE);
      case "string" -> {
        int index = bytecode.addStringConstant("");
        bytecode.emit(Instruction.ldcString(index));
      }
      default -> throw new CompilationException("Unknown type: " + type);
    }
  }

  private void compileExpressionStatement(ExpressionStatementNode stmt) {
    compileExpression(stmt.getExpression());
    bytecode.emit(Opcode.POP);
  }

  private void compileIf(IfNode ifNode) {
    compileExpression(ifNode.getCondition());
    int jmpFalseAddr = bytecode.size();
    bytecode.emit(Instruction.jmpFalse(0));
    compileStatement(ifNode.getThenBranch());
    if (ifNode.getElseBranch() != null) {
      int jmpAddr = bytecode.size();
      bytecode.emit(Instruction.jmp(0));
      int elseAddr = bytecode.size();
      bytecode.patchInstruction(jmpFalseAddr, Instruction.jmpFalse(elseAddr));
      compileStatement(ifNode.getElseBranch());
      int endAddr = bytecode.size();
      bytecode.patchInstruction(jmpAddr, Instruction.jmp(endAddr));
    } else {
      bytecode.patchInstruction(jmpFalseAddr, Instruction.jmpFalse(bytecode.size()));
    }
  }

  private void compileWhile(WhileNode whileNode) {
    int loopStart = bytecode.size();
    int prevBreakTarget = breakTarget;
    int prevContinueTarget = continueTarget;
    continueTarget = loopStart;
    compileExpression(whileNode.getCondition());
    int jmpFalseAddr = bytecode.size();
    bytecode.emit(Instruction.jmpFalse(0));
    breakTarget = jmpFalseAddr;
    compileStatement(whileNode.getBody());
    bytecode.emit(Instruction.jmp(loopStart));
    bytecode.patchInstruction(jmpFalseAddr, Instruction.jmpFalse(bytecode.size()));
    breakTarget = prevBreakTarget;
    continueTarget = prevContinueTarget;
  }

  private void compileFor(ForNode forNode) {
    enterScope();
    if (forNode.getInitializer() instanceof VariableNode var) {
      compileVariable(var);
    } else if (forNode.getInitializer() instanceof ExpressionStatementNode expr) {
      compileExpression(expr.getExpression());
      bytecode.emit(Opcode.POP);
    }
    int loopStart = bytecode.size();
    int prevBreakTarget = breakTarget;
    int prevContinueTarget = continueTarget;
    continueTarget = loopStart;
    if (forNode.getCondition() != null) {
      compileExpression(forNode.getCondition());
      int jmpFalseAddr = bytecode.size();
      bytecode.emit(Instruction.jmpFalse(0));
      breakTarget = jmpFalseAddr;
      compileStatement(forNode.getBody());
      if (forNode.getUpdate() != null) {
        compileExpression(forNode.getUpdate());
        bytecode.emit(Opcode.POP);
      }
      bytecode.emit(Instruction.jmp(loopStart));
      bytecode.patchInstruction(jmpFalseAddr, Instruction.jmpFalse(bytecode.size()));
    }
    breakTarget = prevBreakTarget;
    continueTarget = prevContinueTarget;
    exitScope();
  }

  private void compileReturn(ReturnNode returnNode) {
    if (returnNode.getValue() != null) {
      compileExpression(returnNode.getValue());
      bytecode.emit(Opcode.RET_VALUE);
    } else {
      bytecode.emit(Opcode.RET);
    }
  }

  private void compileExpression(ExpressionNode expr) {
    if (expr instanceof LiteralNode literal) {
      compileLiteral(literal);
    } else if (expr instanceof IdentifierNode ident) {
      compileIdentifier(ident);
    } else if (expr instanceof BinaryNode binary) {
      compileBinary(binary);
    } else if (expr instanceof UnaryNode unary) {
      compileUnary(unary);
    } else if (expr instanceof CallNode call) {
      compileCall(call);
    } else if (expr instanceof AssignmentNode assignment) {
      compileAssignment(assignment);
    } else if (expr instanceof ArrayLiteralNode arrayLiteral) {
      compileArrayLiteral(arrayLiteral);
    } else if (expr instanceof ArrayCreationNode arrayCreation) {
      compileArrayCreation(arrayCreation);
    } else if (expr instanceof ArrayAccessNode arrayAccess) {
      compileArrayAccess(arrayAccess);
    } else if (expr instanceof MemberAccessNode memberAccess) {
      compileMemberAccess(memberAccess);
    }
  }

  private void compileLiteral(LiteralNode literal) {
    Object value = literal.getValue();
    if (value instanceof Integer) {
      bytecode.emit(Instruction.ldcInt((Integer) value));
    } else if (value instanceof Long) {
      bytecode.emit(Instruction.ldcLong((Long) value));
    } else if (value instanceof String) {
      int index = bytecode.addStringConstant((String) value);
      bytecode.emit(Instruction.ldcString(index));
    } else if (value instanceof Boolean) {
      if ((Boolean) value) {
        bytecode.emit(Opcode.LDC_TRUE);
      } else {
        bytecode.emit(Opcode.LDC_FALSE);
      }
    }
  }

  private void compileIdentifier(IdentifierNode ident) {
    String name = ident.getIdentifier();
    int index = getVariable(name);
    bytecode.emit(Instruction.load(index));
  }

  private void compileBinary(BinaryNode binary) {
    TokenType type = binary.getOperator().tokenType();
    compileExpression(binary.getLeft());
    compileExpression(binary.getRight());
    switch (type) {
      case PLUS -> bytecode.emit(Opcode.ADD);
      case MINUS -> bytecode.emit(Opcode.SUB);
      case STAR -> bytecode.emit(Opcode.MUL);
      case SLASH -> bytecode.emit(Opcode.DIV);
      case PERCENT -> bytecode.emit(Opcode.MOD);
      case EQUAL -> bytecode.emit(Opcode.EQ);
      case NOT_EQUAL -> bytecode.emit(Opcode.NE);
      case LESS -> bytecode.emit(Opcode.LT);
      case LESS_EQUAL -> bytecode.emit(Opcode.LE);
      case GREATER -> bytecode.emit(Opcode.GT);
      case GREATER_EQUAL -> bytecode.emit(Opcode.GE);
      case AND -> bytecode.emit(Opcode.AND);
      case OR -> bytecode.emit(Opcode.OR);
      default -> throw new CompilationException("Unknown binary operator: " + type);
    }
  }

  private void compileAssignment(AssignmentNode assignment) {
    ExpressionNode target = assignment.getTarget();
    if (target instanceof ArrayAccessNode arrayAccess) {
      compileExpression(arrayAccess.getArray());
      compileExpression(arrayAccess.getIndex());
      compileExpression(assignment.getValue());
      bytecode.emit(Opcode.ARRAY_STORE);
      compileExpression(assignment.getValue());
      return;
    }
    if (!(target instanceof IdentifierNode identifier)) {
      throw new CompilationException("Invalid assignment target.");
    }
    compileExpression(assignment.getValue());
    int index = getVariable(identifier.getIdentifier());
    bytecode.emit(Instruction.store(index));
    bytecode.emit(Instruction.load(index));
  }

  private void compileArrayLiteral(ArrayLiteralNode arrayLiteral) {
    List<LiteralNode> elements = arrayLiteral.getElements();
    int size = elements.size();
    bytecode.emit(Instruction.newArray(size));
    for (int i = 0; i < size; i++) {
      bytecode.emit(Opcode.DUP);
      bytecode.emit(Instruction.ldcInt(i));
      compileLiteral(elements.get(i));
      bytecode.emit(Opcode.ARRAY_STORE);
    }
  }

  private void compileArrayCreation(ArrayCreationNode arrayCreation) {
    compileExpression(arrayCreation.getSizeExpression());
    bytecode.emit(Opcode.NEW_ARRAY_DYN);
  }

  private void compileArrayAccess(ArrayAccessNode arrayAccess) {
    compileExpression(arrayAccess.getArray());
    compileExpression(arrayAccess.getIndex());
    bytecode.emit(Opcode.ARRAY_LOAD);
  }

  private void compileMemberAccess(MemberAccessNode memberAccess) {
    String member = memberAccess.getMember();
    if ("length".equals(member)) {
      compileExpression(memberAccess.getObject());
      bytecode.emit(Opcode.ARRAY_LENGTH);
    } else {
      throw new CompilationException("Unknown member: " + member);
    }
  }

  private void compileUnary(UnaryNode unary) {
    compileExpression(unary.getOperand());
    TokenType type = unary.getOperator().tokenType();
    switch (type) {
      case NOT -> bytecode.emit(Opcode.NOT);
      case MINUS -> {
        bytecode.emit(Instruction.ldcInt(-1));
        bytecode.emit(Opcode.MUL);
      }
      default -> throw new CompilationException("Unknown unary operator: " + type);
    }
  }

  private void compileCall(CallNode call) {
    if (!(call.getCallee() instanceof IdentifierNode ident)) {
      throw new CompilationException("Only identifiers can be called");
    }
    String funcName = ident.getIdentifier();
    BuiltinFunction builtin = builtins.get(funcName);
    if (builtin != null) {
      builtin.compile(call);
      return;
    }
    for (ExpressionNode arg : call.getArgs()) {
      compileExpression(arg);
    }
    int funcIndex = bytecode.getFunctionIndex(funcName);
    bytecode.emit(Instruction.call(funcIndex));
  }

  private void compileBuiltinPrint(CallNode call) {
    if (call.getArgs().size() != 1) {
      throw new CompilationException("print() expects exactly 1 argument");
    }
    ExpressionNode arg = call.getArgs().getFirst();
    compileExpression(arg);
    bytecode.emit(Opcode.PRINT);
    bytecode.emit(Instruction.ldcInt(0));
  }

  private int nextVariableIndex = 0;

  private void enterScope() {
    scopes.push(new Scope());
  }

  private Scope exitScope() {
    return scopes.pop();
  }

  private int declareVariable(String name) {
    Scope current = scopes.peek();
    int index = nextVariableIndex++;
    Objects.requireNonNull(current).declare(name, index);
    return index;
  }

  private int getVariable(String name) {
    for (Scope scope : scopes) {
      if (scope.has(name)) {
        return scope.get(name);
      }
    }
    throw new CompilationException("Undefined variable: " + name);
  }

  private void resetVariableIndex() {
    nextVariableIndex = 0;
  }

  private static class Scope {
    private final Map<String, Integer> variables = new HashMap<>();

    void declare(String name, int index) {
      if (variables.containsKey(name)) {
        throw new CompilationException("Variable already declared: " + name);
      }
      variables.put(name, index);
    }

    boolean has(String name) {
      return variables.containsKey(name);
    }

    int get(String name) {
      Integer index = variables.get(name);
      if (index == null) {
        throw new CompilationException("Variable not found: " + name);
      }
      return index;
    }
  }

  @FunctionalInterface
  public interface BuiltinFunction {
    void compile(CallNode call);
  }
}
