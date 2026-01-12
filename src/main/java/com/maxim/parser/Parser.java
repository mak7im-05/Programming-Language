package com.maxim.parser;

import com.maxim.exception.ParserException;
import com.maxim.lexer.Token;
import com.maxim.lexer.TokenType;
import com.maxim.parser.ast.*;
import com.maxim.parser.parselets.InfixParser;
import com.maxim.parser.parselets.PrefixParser;
import com.maxim.parser.parselets.StatementParser;
import com.maxim.parser.parselets.impl.ArrayAccessParser;
import com.maxim.parser.parselets.impl.ArrayCreationParser;
import com.maxim.parser.parselets.impl.ArrayLiteralParser;
import com.maxim.parser.parselets.impl.AssignmentParser;
import com.maxim.parser.parselets.impl.BinaryOperatorParser;
import com.maxim.parser.parselets.impl.CallParser;
import com.maxim.parser.parselets.impl.GroupParser;
import com.maxim.parser.parselets.impl.IdentifierParser;
import com.maxim.parser.parselets.impl.LiteralParser;
import com.maxim.parser.parselets.impl.MemberAccessParser;
import com.maxim.parser.parselets.impl.UnaryParser;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Реализация Pratt-парсера для разбора выражений
 * с поддержкой приоритетов операторов через {@link Precedence}.
 * Для расширяемости используем parselets - регистрируем их через {@link #registerDefaultParselets()}
 */
public class Parser {
    
    private static final TokenType[] TYPE_TOKENS = {
            TokenType.INT, TokenType.LONG, TokenType.STRING, TokenType.BOOL
    };
    
    private static final TokenType[] RETURN_TYPE_TOKENS = {
            TokenType.INT, TokenType.LONG, TokenType.STRING, TokenType.BOOL, TokenType.VOID
    };

    private static final class ErrorMessages {
        static final String EXPECT_EXPRESSION = "Expect expression.";
        static final String EXPECT_SEMICOLON_AFTER_VAR = "Expect ';' after variable declaration.";
        static final String EXPECT_SEMICOLON_AFTER_EXPR = "Expect ';' after expression.";
        static final String EXPECT_SEMICOLON_AFTER_RETURN = "Expect ';' after return.";
        static final String EXPECT_IDENTIFIER = "Expect identifier.";
        static final String EXPECT_FUNCTION_NAME = "Expect function name.";
        static final String EXPECT_VAR_NAME = "Expect variable name after type.";
        static final String EXPECT_PARAM_TYPE = "Expect parameter type.";
        static final String EXPECT_PARAM_NAME = "Expect parameter name.";
        static final String EXPECT_LPAREN_AFTER_FUNC = "Expect '(' after function name.";
        static final String EXPECT_LPAREN_AFTER_IF = "Expect '(' after 'if'.";
        static final String EXPECT_LPAREN_AFTER_WHILE = "Expect '(' after 'while'.";
        static final String EXPECT_LPAREN_AFTER_FOR = "Expect '(' after 'for'.";
        static final String EXPECT_RPAREN_AFTER_PARAMS = "Expect ')' after parameters.";
        static final String EXPECT_RPAREN_AFTER_CONDITION = "Expect ')' after if condition.";
        static final String EXPECT_RPAREN_AFTER_WHILE = "Expect ')' after while condition.";
        static final String EXPECT_RPAREN_AFTER_FOR = "Expect ')' after for clauses.";
        static final String EXPECT_RPAREN_AFTER_ARGS = "Expect ')' after arguments.";
        static final String EXPECT_SEMICOLON_AFTER_FOR_INIT = "Expect ';' after for loop initializer.";
        static final String EXPECT_SEMICOLON_AFTER_FOR_CONDITION = "Expect ';' after for loop condition.";
        static final String EXPECT_LBRACE = "Expect '{' to start block.";
        static final String EXPECT_RBRACE = "Expect '}' after block.";
        static final String UNEXPECTED_DECLARATION = "Unexpected declaration inside block.";
    }

    private final List<Token> tokens;
    private int current = 0;

    private final Map<TokenType, PrefixParser> prefixParselets = new HashMap<>();
    private final Map<TokenType, InfixParser> infixParselets = new HashMap<>();
    private final Map<TokenType, StatementParser> statementParselets = new HashMap<>();
    
    /**
     * Создает новый экземпляр парсера для заданного списка токенов.
     * Автоматически регистрирует все стандартные parselets.
     *
     * @param tokens список токенов, полученный от лексера
     */
    public Parser(List<Token> tokens) {
        this.tokens = tokens;
        registerDefaultParselets();
    }

    /**
     * Регистрирует все стандартные parselets.
     */
    private void registerDefaultParselets() {
        registerPrefixParselets();
        registerInfixParselets();
        registerStatementParselets();
    }

    private void registerPrefixParselets() {
        var literalParser = new LiteralParser();
        registerPrefix(TokenType.NUMBER, literalParser);
        registerPrefix(TokenType.STRING_LITERAL, literalParser);
        registerPrefix(TokenType.LONG_LITERAL, literalParser);
        registerPrefix(TokenType.TRUE, literalParser);
        registerPrefix(TokenType.FALSE, literalParser);
        registerPrefix(TokenType.NULL, literalParser);

        registerPrefix(TokenType.IDENTIFIER, new IdentifierParser());
        registerPrefix(TokenType.LPAREN, new GroupParser());
        registerPrefix(TokenType.LBRACKET, new ArrayLiteralParser());
        registerPrefix(TokenType.NEW, new ArrayCreationParser());

        var unaryParser = new UnaryParser();
        registerPrefix(TokenType.MINUS, unaryParser);
        registerPrefix(TokenType.NOT, unaryParser);
    }

    private void registerInfixParselets() {
        // Оператор присваивания
        registerInfix(TokenType.ASSIGN, new AssignmentParser());

        // Арифметические операторы
        registerBinaryOperators(Precedence.TERM, TokenType.PLUS, TokenType.MINUS);
        registerBinaryOperators(Precedence.FACTOR, TokenType.STAR, TokenType.SLASH, TokenType.PERCENT);

        // Операторы сравнения
        registerBinaryOperators(Precedence.EQUALITY, TokenType.EQUAL, TokenType.NOT_EQUAL);
        registerBinaryOperators(Precedence.COMPARISON,
                TokenType.LESS, TokenType.LESS_EQUAL, TokenType.GREATER, TokenType.GREATER_EQUAL);

        // Логические операторы
        registerBinaryOperators(Precedence.AND, TokenType.AND);
        registerBinaryOperators(Precedence.OR, TokenType.OR);

        // Вызов функции: identifier(args)
        registerInfix(TokenType.LPAREN, new CallParser());

        // Массивы и доступ к свойствам
        registerInfix(TokenType.LBRACKET, new ArrayAccessParser());
        registerInfix(TokenType.DOT, new MemberAccessParser());
    }

    private void registerStatementParselets() {
        registerStatement(TokenType.IF, Parser::parseIfStmt);
        registerStatement(TokenType.WHILE, Parser::parseWhileStmt);
        registerStatement(TokenType.FOR, Parser::parseForStmt);
        registerStatement(TokenType.RETURN, Parser::parseReturnStmt);
    }

    private void registerBinaryOperators(int precedence, TokenType... types) {
        var binaryOperatorParser = new BinaryOperatorParser(precedence);
        for (var tokenType : types) {
            registerInfix(tokenType, binaryOperatorParser);
        }
    }

    /**
     * Регистрирует prefix-parselet для указанного типа токена.
     * Prefix-parselets обрабатывают токены в начале выражения
     * (литералы, унарные операторы, скобки).
     *
     * @param type тип токена, для которого регистрируется parselet
     * @param parselet обработчик для данного типа токена
     */
    public void registerPrefix(TokenType type, PrefixParser parselet) {
        prefixParselets.put(type, parselet);
    }

    /**
     * Регистрирует infix-parselet для указанного типа токена.
     * Infix-parselets обрабатывают бинарные операторы и постфиксные конструкции
     * (например, вызов функции).
     *
     * @param type тип токена, для которого регистрируется parselet
     * @param parselet обработчик для данного типа токена
     */
    public void registerInfix(TokenType type, InfixParser parselet) {
        infixParselets.put(type, parselet);
    }

    /**
     * Регистрирует statement-parselet для указанного ключевого слова.
     * Позволяет расширять парсер новыми типами инструкций (if, while, for и т.д.).
     *
     * @param type тип токена ключевого слова (IF, WHILE, FOR, ...)
     * @param parselet обработчик для данного типа инструкции
     */
    public void registerStatement(TokenType type, StatementParser parselet) {
        statementParselets.put(type, parselet);
    }

    /**
     * Парсит всю входную последовательность токенов и строит AST-дерево.
     * Метод последовательно читает декларации верхнего уровня
     * (функции, объявления переменных и statements) до достижения токена EOF.
     *
     * @return корневой узел AST
     */
    public ProgramNode parseProgram() {
        var nodes = new ArrayList<ASTNode>();
        while (!isAtEnd()) {
            ASTNode node = parseDeclaration();
            if (node != null) {
                nodes.add(node);
            }
        }
        return new ProgramNode(nodes);
    }

    /**
     * Парсит декларацию.
     * Метод определяет тип синтаксической конструкции по текущему токену
     * и выбирает соответствующий способ разбора (функция, переменная, statement).
     *
     * @return AST-узел декларации или null при ошибке
     */
    private ASTNode parseDeclaration() {
        if (checkReturnType()) {
            var typeToken = advance();
            
            // Проверяем на массив: type[]
            String typeString = typeToken.text();
            if (match(TokenType.LBRACKET)) {
                consume(TokenType.RBRACKET, "Expect ']' after '[' in array type.");
                typeString += "[]";
            }
            
            if (check(TokenType.IDENTIFIER) && peekNext().tokenType() == TokenType.LPAREN) {
                try {
                    return parseFunction(typeString);
                } catch (ParserException e) {
                    synchronize();
                    return null;
                }
            }
            // void можно использовать только для функций
            if (typeToken.tokenType() == TokenType.VOID) {
                throw error(typeToken, "Cannot declare variable with type 'void'.");
            }
            try {
                return parseVarDecl(typeString);
            } catch (ParserException e) {
                synchronize();
                return null;
            }
        }
        try {
            return parseStatement();
        } catch (ParserException e) {
            synchronize();
            return null;
        }
    }

    /**
     * Парсит строку типа, включая массивы.
     * Формат: type | type[]
     *
     * @return строка типа (например "int", "int[]", "boolean[]")
     */
    private String parseTypeString() {
        Token typeToken = consumeType(ErrorMessages.EXPECT_PARAM_TYPE);
        String typeString = typeToken.text();

        // Проверяем на массив: type[]
        if (match(TokenType.LBRACKET)) {
            consume(TokenType.RBRACKET, "Expect ']' after '[' in array type.");
            typeString += "[]";
        }

        return typeString;
    }

    /**
     * Парсит объявление функции.
     * Формат: returnType name(params) { body }
     *
     * @param returnType строка типа возвращаемого значения
     * @return AST-узел объявления функции
     */
    private FunctionNode parseFunction(String returnType) {
        Token name = consume(TokenType.IDENTIFIER, ErrorMessages.EXPECT_FUNCTION_NAME);
        consume(TokenType.LPAREN, ErrorMessages.EXPECT_LPAREN_AFTER_FUNC);
        List<ParameterNode> params = parseParameters();
        consume(TokenType.RPAREN, ErrorMessages.EXPECT_RPAREN_AFTER_PARAMS);
        BlockNode body = parseBlock();
        return new FunctionNode(name.text(), returnType, params, body);
    }

    /**
     * Парсит список параметров функции.
     * Формат: [type name (, type name)*]
     *
     * @return список параметров (может быть пустым)
     */
    private List<ParameterNode> parseParameters() {
        List<ParameterNode> params = new ArrayList<>();
        if (!check(TokenType.RPAREN)) {
            do {
                String paramType = parseTypeString();
                Token paramName = consume(TokenType.IDENTIFIER, ErrorMessages.EXPECT_PARAM_NAME);
                params.add(new ParameterNode(paramType, paramName.text()));
            } while (match(TokenType.COMMA));
        }
        return params;
    }

    /**
     * Парсит блок инструкций, ограниченный фигурными скобками.
     *
     * @return AST-узел блока
     */
    private BlockNode parseBlock() {
        consume(TokenType.LBRACE, ErrorMessages.EXPECT_LBRACE);
        List<StatementNode> statements = new ArrayList<>();
        while (!check(TokenType.RBRACE) && !isAtEnd()) {
            ASTNode node = parseDeclaration();
            if (node instanceof StatementNode stmt) {
                statements.add(stmt);
            } else if (node != null) {
                throw error(peek(), ErrorMessages.UNEXPECTED_DECLARATION);
            }
        }
        consume(TokenType.RBRACE, ErrorMessages.EXPECT_RBRACE);
        return new BlockNode(statements);
    }

    // ==================== Парсинг statements ====================

    /**
     * Парсит statement (инструкцию).
     * Сначала проверяет зарегистрированные statement-parselets,
     * затем пробует распознать объявление переменной,
     * иначе парсит expression statement.
     *
     * @return AST-узел инструкции
     */
    private StatementNode parseStatement() {
        StatementParser parselet = statementParselets.get(peek().tokenType());
        if (parselet != null) {
            advance();
            return parselet.parse(this);
        }

        if (checkType()) {
            return parseVarDecl(parseTypeString());
        }

        return parseExprStatement();
    }

    /**
     * Парсит объявление переменной.
     * Формат: type name [= expression];
     *
     * @param typeString строка типа переменной
     * @return AST-узел объявления переменной
     */
    private VariableNode parseVarDecl(String typeString) {
        Token name = consume(TokenType.IDENTIFIER, ErrorMessages.EXPECT_VAR_NAME);
        ExpressionNode initializer = null;
        if (match(TokenType.ASSIGN)) {
            initializer = parseExpression();
        }
        consume(TokenType.SEMICOLON, ErrorMessages.EXPECT_SEMICOLON_AFTER_VAR);
        return new VariableNode(typeString, name.text(), initializer);
    }

    /**
     * Парсит условную инструкцию if.
     * Формат: if (condition) { ... } [else { ... }]
     *
     * @return AST-узел условной инструкции
     */
    public IfNode parseIfStmt() {
        consume(TokenType.LPAREN, ErrorMessages.EXPECT_LPAREN_AFTER_IF);
        ExpressionNode condition = parseExpression();
        consume(TokenType.RPAREN, ErrorMessages.EXPECT_RPAREN_AFTER_CONDITION);
        BlockNode thenBranch = parseBlock();
        BlockNode elseBranch = null;
        if (match(TokenType.ELSE)) {
            elseBranch = parseBlock();
        }
        return new IfNode(condition, thenBranch, elseBranch);
    }

    /**
     * Парсит инструкцию return.
     * Формат: return [expression];
     *
     * @return AST-узел инструкции возврата
     */
    public ReturnNode parseReturnStmt() {
        ExpressionNode value = null;
        if (!check(TokenType.SEMICOLON)) {
            value = parseExpression();
        }
        consume(TokenType.SEMICOLON, ErrorMessages.EXPECT_SEMICOLON_AFTER_RETURN);
        return new ReturnNode(value);
    }

    /**
     * Парсит цикл while.
     * Формат: while (condition) { body }
     *
     * @return AST-узел цикла while
     */
    public WhileNode parseWhileStmt() {
        consume(TokenType.LPAREN, ErrorMessages.EXPECT_LPAREN_AFTER_WHILE);
        ExpressionNode condition = parseExpression();
        consume(TokenType.RPAREN, ErrorMessages.EXPECT_RPAREN_AFTER_WHILE);
        BlockNode body = parseBlock();
        return new WhileNode(condition, body);
    }

    /**
     * Парсит цикл for.
     * Формат: for (initializer; condition; increment) { body }
     *
     * @return AST-узел цикла for
     */
    public ForNode parseForStmt() {
        consume(TokenType.LPAREN, ErrorMessages.EXPECT_LPAREN_AFTER_FOR);

        ASTNode initializer = null;
        if (match(TokenType.SEMICOLON)) {
            initializer = null;
        } else if (checkType()) {
            Token typeToken = advance();
            
            // Проверяем на массив: type[]
            String typeString = typeToken.text();
            if (match(TokenType.LBRACKET)) {
                consume(TokenType.RBRACKET, "Expect ']' after '[' in array type.");
                typeString += "[]";
            }
            
            initializer = parseVarDeclWithoutSemicolon(typeString);
            consume(TokenType.SEMICOLON, ErrorMessages.EXPECT_SEMICOLON_AFTER_FOR_INIT);
        } else {
            ExpressionNode expr = parseExpression();
            consume(TokenType.SEMICOLON, ErrorMessages.EXPECT_SEMICOLON_AFTER_FOR_INIT);
            initializer = new ExpressionStatementNode(expr);
        }

        ExpressionNode condition = null;
        if (!check(TokenType.SEMICOLON)) {
            condition = parseExpression();
        }
        consume(TokenType.SEMICOLON, ErrorMessages.EXPECT_SEMICOLON_AFTER_FOR_CONDITION);

        ExpressionNode increment = null;
        if (!check(TokenType.RPAREN)) {
            increment = parseExpression();
        }
        consume(TokenType.RPAREN, ErrorMessages.EXPECT_RPAREN_AFTER_FOR);

        BlockNode body = parseBlock();

        return new ForNode(initializer, condition, increment, body);
    }

    /**
     * Парсит объявление переменной без точки с запятой.
     * Используется в инициализаторе цикла for.
     * Формат: type name [= expression]
     *
     * @param typeString строка типа переменной
     * @return AST-узел объявления переменной
     */
    private VariableNode parseVarDeclWithoutSemicolon(String typeString) {
        Token name = consume(TokenType.IDENTIFIER, ErrorMessages.EXPECT_VAR_NAME);
        ExpressionNode initializer = null;
        if (match(TokenType.ASSIGN)) {
            initializer = parseExpression();
        }
        return new VariableNode(typeString, name.text(), initializer);
    }

    /**
     * Парсит expression statement — выражение, используемое как инструкция.
     * Формат: expression;
     *
     * @return AST-узел expression statement
     */
    private StatementNode parseExprStatement() {
        ExpressionNode expr = parseExpression();
        consume(TokenType.SEMICOLON, ErrorMessages.EXPECT_SEMICOLON_AFTER_EXPR);
        return new ExpressionStatementNode(expr);
    }


    /**
     * Парсит выражение с минимальным приоритетом 0.
     *
     * @return AST-узел выражения
     */
    public ExpressionNode parseExpression() {
        return parseExpression(Precedence.NONE);
    }

    /**
     * Ядро Pratt Parser.
     * Парсит выражение с заданным минимальным приоритетом.
     * Алгоритм: сначала парсит prefix-часть, затем в цикле
     * присоединяет infix-операторы, пока их приоритет выше заданного.
     *
     * @param precedence минимальный приоритет для продолжения парсинга
     * @return AST-узел выражения
     * @see Precedence
     */
    public ExpressionNode parseExpression(int precedence) {
        Token token = advance();

        PrefixParser prefix = prefixParselets.get(token.tokenType());
        if (prefix == null) {
            throw error(token, ErrorMessages.EXPECT_EXPRESSION);
        }

        ExpressionNode left = prefix.parse(this, token);

        while (precedence < getInfixPrecedence()) {
            token = advance();
            InfixParser infix = infixParselets.get(token.tokenType());
            left = infix.parse(this, left, token);
        }

        return left;
    }

    /**
     * Возвращает приоритет infix-оператора для текущего токена.
     *
     * @return приоритет оператора или {@link Precedence#NONE}
     */
    private int getInfixPrecedence() {
        InfixParser parselet = infixParselets.get(peek().tokenType());
        return parselet != null ? parselet.getPrecedence() : Precedence.NONE;
    }

    /**
     * Проверяет, совпадает ли текущий токен с одним из указанных типов.
     * Если да — продвигает позицию и возвращает true.
     *
     * @param types типы токенов для проверки
     * @return true, если токен совпал и был поглощен
     */
    public boolean match(TokenType... types) {
        for (TokenType t : types) {
            if (check(t)) {
                advance();
                return true;
            }
        }
        return false;
    }

    /**
     * Проверяет, совпадает ли текущий токен с указанным типом.
     * Не продвигает позицию.
     *
     * @param type тип токена для проверки
     * @return true, если текущий токен имеет указанный тип
     */
    public boolean check(TokenType type) {
        if (isAtEnd()) return false;
        return peek().tokenType() == type;
    }

    /**
     * Проверяет, является ли текущий токен типом данных (int, long, string, bool).
     *
     * @return true, если текущий токен — тип данных
     */
    public boolean checkType() {
        return check(TYPE_TOKENS);
    }
    
    /**
     * Проверяет, является ли текущий токен типом возврата функции (int, long, string, bool, void).
     *
     * @return true, если текущий токен — тип возврата
     */
    public boolean checkReturnType() {
        return check(RETURN_TYPE_TOKENS);
    }

    /**
     * Проверяет, совпадает ли текущий токен с одним из указанных типов.
     * Не продвигает позицию.
     *
     * @param types типы токенов для проверки
     * @return true, если текущий токен совпадает с одним из типов
     */
    private boolean check(TokenType... types) {
        if (isAtEnd()) return false;
        for (TokenType type : types) {
            if (peek().tokenType() == type) return true;
        }
        return false;
    }

    /**
     * Продвигает позицию на следующий токен и возвращает предыдущий.
     *
     * @return токен, который был текущим до продвижения
     */
    public Token advance() {
        if (!isAtEnd()) current++;
        return previous();
    }

    /**
     * Проверяет, достигнут ли конец потока токенов (токен EOF).
     *
     * @return true, если текущий токен — EOF
     */
    public boolean isAtEnd() {
        return peek().tokenType() == TokenType.EOF;
    }

    /**
     * Возвращает текущий токен без продвижения позиции.
     *
     * @return текущий токен
     */
    public Token peek() {
        return tokens.get(current);
    }

    /**
     * Возвращает следующий токен без продвижения позиции (lookahead на 1).
     *
     * @return следующий токен или последний, если достигнут конец
     */
    public Token peekNext() {
        if (current + 1 >= tokens.size()) return tokens.getLast();
        return tokens.get(current + 1);
    }

    /**
     * Возвращает предыдущий токен (последний поглощенный).
     *
     * @return предыдущий токен
     */
    public Token previous() {
        return tokens.get(current - 1);
    }

    /**
     * Поглощает токен указанного типа или выбрасывает исключение.
     *
     * @param type ожидаемый тип токена
     * @param message сообщение об ошибке, если токен не совпал
     * @return поглощенный токен
     */
    public Token consume(TokenType type, String message) {
        if (check(type)) return advance();
        throw error(peek(), message);
    }

    /**
     * Поглощает токен типа данных или выбрасывает исключение.
     *
     * @param message сообщение об ошибке
     * @return поглощенный токен типа
     */
    public Token consumeType(String message) {
        for (TokenType type : TYPE_TOKENS) {
            if (check(type)) return advance();
        }
        throw error(peek(), message);
    }

    /**
     * Создает исключение парсера с указанным сообщением.
     *
     * @param token токен, на котором произошла ошибка
     * @param message описание ошибки
     */
    public ParserException error(Token token, String message) {
        return new ParserException(token, message);
    }

    /**
     * Синхронизирует парсер после ошибки.
     * Пропускает токены до точки синхронизации (;) или начала нового statement.
     */
    private void synchronize() {
        advance();
        while (!isAtEnd()) {
            if (previous().tokenType() == TokenType.SEMICOLON) return;
            switch (peek().tokenType()) {
                case INT, STRING, LONG, WHILE, FOR, BOOL, IF, RETURN -> {
                    return;
                }
            }
            advance();
        }
    }
}