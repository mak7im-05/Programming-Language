package com.maxim.compiler;

import com.maxim.bytecode.Bytecode;
import com.maxim.bytecode.FunctionMetadata;
import com.maxim.bytecode.Instruction;
import com.maxim.bytecode.Opcode;
import com.maxim.exception.CompilationException;
import com.maxim.lexer.TokenType;
import com.maxim.parser.ast.*;

import java.util.*;

/**
 * Компилятор, который переводит AST в байт-код.
 * Использует проход для компиляции и управления символами.
 */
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

    /**
     * Скомпилировать программу
     */
    public Bytecode compile(ProgramNode program) {
        // Зарезервировать место для JMP в начале (перепрыгнуть через функции)
        int jmpPlaceholder = bytecode.emit(Instruction.jmp(0));
        
        // Первый проход: собрать информацию о функциях
        for (ASTNode node : program.declaration()) {
            if (node instanceof FunctionNode func) {
                preFunctionPass(func);
            }
        }

        // Второй проход: скомпилировать функции
        for (ASTNode node : program.declaration()) {
            if (node instanceof FunctionNode func) {
                compileFunction(func);
            }
        }
        
        // Запомнить адрес начала main code
        int mainStart = bytecode.size();
        
        // Патчить JMP чтобы прыгнуть к main code
        bytecode.patchInstruction(jmpPlaceholder, Instruction.jmp(mainStart));
        
        // Третий проход: скомпилировать глобальные statements
        enterScope(); // Глобальный scope
        for (ASTNode node : program.declaration()) {
            if (node instanceof StatementNode stmt) {
                compileStatement(stmt);
            }
        }
        exitScope(); // Глобальный scope

        return bytecode;
    }

    /**
     * Первый проход для функции - зарегистрировать её
     */
    private void preFunctionPass(FunctionNode function) {
        String name = function.getName();
        String returnType = function.getReturnType();
        int paramCount = function.getParams().size();

        FunctionMetadata metadata = new FunctionMetadata(
                name,
                returnType,
                paramCount,
                -1, // Будет обновлено при компиляции
                -1  // Будет обновлено при компиляции
        );

        bytecode.registerFunction(metadata);
    }

    /**
     * Скомпилировать функцию
     */
    private void compileFunction(FunctionNode function) {
        enterScope();

        String name = function.getName();
        int startAddress = bytecode.size();

        // Зарегистрировать параметры как локальные переменные
        List<ParameterNode> params = function.getParams();
        for (ParameterNode param : params) {
            declareVariable(param.name());
        }

        // Скомпилировать тело функции
        BlockNode body = function.getBody();
        compileBlock(body);

        // Если это функция с типом возврата void (или нет return), добавить RET
        if (bytecode.getInstructions().isEmpty() || 
            !(bytecode.getInstruction(bytecode.size() - 1).getOpcode() == Opcode.RET ||
              bytecode.getInstruction(bytecode.size() - 1).getOpcode() == Opcode.RET_VALUE)) {
            bytecode.emit(Opcode.RET);
        }

        Scope currentScope = exitScope();
        int localVarCount = currentScope.getVariableCount();

        // Обновить метаданные функции
        FunctionMetadata metadata = new FunctionMetadata(
                name,
                function.getReturnType(),
                params.size(),
                startAddress,
                localVarCount
        );
        bytecode.updateFunction(name, metadata);
    }

    /**
     * Скомпилировать блок
     */
    private void compileBlock(BlockNode block) {
        if (block == null) return;

        for (StatementNode stmt : block.getStatements()) {
            compileStatement(stmt);
        }
    }

    /**
     * Скомпилировать выражение-заявление
     */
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

    /**
     * Скомпилировать объявление переменной
     */
    private void compileVariable(VariableNode var) {
        // Скомпилировать инициализатор
        if (var.getInitializer() != null) {
            compileExpression(var.getInitializer());
        } else {
            // Если нет инициализатора, загрузить значение по умолчанию
            emitDefaultValue(var.getType());
        }

        // Объявить переменную и сохранить её
        int index = declareVariable(var.getName());
        bytecode.emit(Instruction.store(index));
    }

    private void emitDefaultValue(String type) {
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


    /**
     * Скомпилировать выражение-заявление
     */
    private void compileExpressionStatement(ExpressionStatementNode stmt) {
        compileExpression(stmt.getExpression());
        bytecode.emit(Opcode.POP); // Удалить значение со стека
    }

    /**
     * Скомпилировать if
     */
    private void compileIf(IfNode ifNode) {
        compileExpression(ifNode.getCondition());

        int jmpFalseAddr = bytecode.size();
        bytecode.emit(Instruction.jmpFalse(0)); // Плейсхолдер - адрес else или конца

        compileBlock(ifNode.getThenBranch());

        if (ifNode.getElseBranch() != null) {
            // После then-блока нужен прыжок в конец
            int jmpAddr = bytecode.size();
            bytecode.emit(Instruction.jmp(0)); // Плейсхолдер - адрес конца

            // Вычислить адрес else ветки (текущий размер = начало else)
            int elseAddr = bytecode.size();
            
            // Теперь патчить jmpFalse на else адрес
            bytecode.patchInstruction(jmpFalseAddr, Instruction.jmpFalse(elseAddr));

            compileBlock(ifNode.getElseBranch());

            // Вычислить адрес конца всей if-else конструкции
            int endAddr = bytecode.size();
            
            // Патчить jmp на конец (пропускаем весь else блок)
            bytecode.patchInstruction(jmpAddr, Instruction.jmp(endAddr));
        } else {
            // Нет else блока - jmpFalse прыгает прямо в конец
            bytecode.patchInstruction(jmpFalseAddr, Instruction.jmpFalse(bytecode.size()));
        }
    }

    /**
     * Скомпилировать while
     */
    private void compileWhile(WhileNode whileNode) {
        int loopStart = bytecode.size();
        int prevBreakTarget = breakTarget;
        int prevContinueTarget = continueTarget;
        continueTarget = loopStart;

        compileExpression(whileNode.getCondition());
        int jmpFalseAddr = bytecode.size();
        bytecode.emit(Instruction.jmpFalse(0)); // Патчить позже
        breakTarget = jmpFalseAddr;

        compileBlock(whileNode.getBody());

        bytecode.emit(Instruction.jmp(loopStart));

        bytecode.patchInstruction(jmpFalseAddr, Instruction.jmpFalse(bytecode.size()));

        breakTarget = prevBreakTarget;
        continueTarget = prevContinueTarget;
    }

    /**
     * Скомпилировать for
     */
    private void compileFor(ForNode forNode) {
        enterScope();

        // Инициализатор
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

        // Условие
        if (forNode.getCondition() != null) {
            compileExpression(forNode.getCondition());
            int jmpFalseAddr = bytecode.size();
            bytecode.emit(Instruction.jmpFalse(0));
            breakTarget = jmpFalseAddr;

            // Тело
            compileBlock(forNode.getBody());

            // Обновление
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

    /**
     * Скомпилировать return
     */
    private void compileReturn(ReturnNode returnNode) {
        if (returnNode.getValue() != null) {
            compileExpression(returnNode.getValue());
            bytecode.emit(Opcode.RET_VALUE);
        } else {
            bytecode.emit(Opcode.RET);
        }
    }

    /**
     * Скомпилировать выражение
     */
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
        } else if (expr instanceof ArrayAccessNode arrayAccess) {
            compileArrayAccess(arrayAccess);
        } else if (expr instanceof MemberAccessNode memberAccess) {
            compileMemberAccess(memberAccess);
        }
    }

    /**
     * Скомпилировать литерал
     */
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

    /**
     * Скомпилировать идентификатор (переменную)
     */
    private void compileIdentifier(IdentifierNode ident) {
        String name = ident.getIdentifier();
        int index = getVariable(name);
        bytecode.emit(Instruction.load(index));
    }

    /**
     * Скомпилировать бинарную операцию
     */
    private void compileBinary(BinaryNode binary) {
        TokenType type = binary.getOperator().tokenType();
        
        // Все бинарные операции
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

    /**
     * Скомпилировать присваивание
     */
    private void compileAssignment(AssignmentNode assignment) {
        ExpressionNode target = assignment.getTarget();
        
        // Присваивание элементу массива: arr[index] = value
        if (target instanceof ArrayAccessNode arrayAccess) {
            // Загружаем массив
            compileExpression(arrayAccess.getArray());
            // Загружаем индекс
            compileExpression(arrayAccess.getIndex());
            // Загружаем значение
            compileExpression(assignment.getValue());
            // ARRAY_STORE: стек (array, index, value) -> ()
            bytecode.emit(Opcode.ARRAY_STORE);
            return;
        }
        
        // Присваивание переменной: x = value
        if (target instanceof IdentifierNode identifier) {
            compileExpression(assignment.getValue());
            int index = getVariable(identifier.getIdentifier());
            bytecode.emit(Instruction.store(index));
            return;
        }
        
        throw new CompilationException("Invalid assignment target: " + target.getClass().getSimpleName());
    }

    /**
     * Скомпилировать унарную операцию
     */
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

    /**
     * Скомпилировать вызов функции
     */
    private void compileCall(CallNode call) {
        // Получить имя функции
        if (!(call.getCallee() instanceof IdentifierNode ident)) {
            throw new CompilationException("Only identifiers can be called");
        }

        String funcName = ident.getIdentifier();

        // Проверить встроенные функции
        BuiltinFunction builtin = builtins.get(funcName);
        if (builtin != null) {
            builtin.compile(call);
            return;
        }

        // Обычный вызов функции
        // Скомпилировать аргументы
        for (ExpressionNode arg : call.getArgs()) {
            compileExpression(arg);
        }

        int funcIndex = bytecode.getFunctionIndex(funcName);
        bytecode.emit(Instruction.call(funcIndex));
    }

    /**
     * Скомпилировать встроенную функцию print()
     */
    private void compileBuiltinPrint(CallNode call) {
        if (call.getArgs().size() != 1) {
            throw new CompilationException("print() expects exactly 1 argument");
        }

        ExpressionNode arg = call.getArgs().getFirst();
        compileExpression(arg);

        // Используем универсальный PRINT который определит тип в рантайме
        bytecode.emit(Opcode.PRINT);
        
        // Положить dummy значение в стек, чтобы ExpressionStatement мог сделать POP
        bytecode.emit(Instruction.ldcInt(0));
    }

    /**
     * Скомпилировать литерал массива: [1, 2, 3]
     */
    private void compileArrayLiteral(ArrayLiteralNode arrayLiteral) {
        List<LiteralNode> elements = arrayLiteral.getElements();
        int size = elements.size();
        
        // Загружаем размер массива на стек
        bytecode.emit(Instruction.ldcInt(size));
        // Создаём массив нужного размера (размер берется из стека)
        bytecode.emit(Opcode.NEW_ARRAY);
        
        // Заполняем элементы массива
        for (int i = 0; i < size; i++) {
            // Дублируем ссылку на массив для следующей операции ARRAY_STORE
            bytecode.emit(Opcode.DUP);
            // Загружаем индекс
            bytecode.emit(Instruction.ldcInt(i));
            // Загружаем значение элемента
            compileExpression(elements.get(i));
            // Сохраняем: стек (array, index, value) -> (array)
            bytecode.emit(Opcode.ARRAY_STORE);
        }
        // В стеке остаётся ссылка на массив
    }

    /**
     * Скомпилировать доступ к элементу массива: arr[index]
     */
    private void compileArrayAccess(ArrayAccessNode arrayAccess) {
        // Загружаем массив
        compileExpression(arrayAccess.getArray());
        // Загружаем индекс
        compileExpression(arrayAccess.getIndex());
        // ARRAY_LOAD: стек (array, index) -> (value)
        bytecode.emit(Opcode.ARRAY_LOAD);
    }

    /**
     * Скомпилировать доступ к свойству: arr.length
     */
    private void compileMemberAccess(MemberAccessNode memberAccess) {
        String member = memberAccess.getMember();
        
        // Пока поддерживаем только .length для массивов
        if ("length".equals(member)) {
            // Загружаем объект (массив)
            compileExpression(memberAccess.getObject());
            // Получаем длину массива
            bytecode.emit(Opcode.ARRAY_LENGTH);
        } else {
            throw new CompilationException("Unknown member: " + member);
        }
    }

    // ============ Управление областью видимости ============

    private void enterScope() {
        scopes.push(new Scope());
    }

    private Scope exitScope() {
        return scopes.pop();
    }

    private Scope getCurrentScope() {
        return Objects.requireNonNull(scopes.peek());
    }

    private int declareVariable(String name) {
        Scope current = scopes.peek();
        return Objects.requireNonNull(current).declare(name);
    }

    private int getVariable(String name) {
        for (Scope scope : scopes) {
            if (scope.has(name)) {
                return scope.get(name);
            }
        }
        throw new CompilationException("Undefined variable: " + name);
    }

    // ============ Вспомогательный класс для управления областями видимости ============

    private static class Scope {
        private final Map<String, Integer> variables = new HashMap<>();
        private int nextIndex = 0;

        int declare(String name) {
            if (variables.containsKey(name)) {
                throw new CompilationException("Variable already declared: " + name);
            }
            int index = nextIndex++;
            variables.put(name, index);
            return index;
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

        int getVariableCount() {
            return nextIndex;
        }
    }

    @FunctionalInterface
    public interface BuiltinFunction {
        void compile(CallNode call);
    }
}
