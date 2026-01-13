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
    static final String EXPECT_SEMICOLON_AFTER_FOR_INIT = "Expect ';' after for loop initializer.";
    static final String EXPECT_SEMICOLON_AFTER_FOR_CONDITION =
        "Expect ';' after for loop condition.";
    static final String EXPECT_LBRACE = "Expect '{' to start block.";
    static final String EXPECT_RBRACE = "Expect '}' after block.";
    static final String UNEXPECTED_DECLARATION = "Unexpected declaration inside block.";
  }

  private final List<Token> tokens;
  private int current = 0;
  private final Map<TokenType, PrefixParser> prefixParselets = new HashMap<>();
  private final Map<TokenType, InfixParser> infixParselets = new HashMap<>();
  private final Map<TokenType, StatementParser> statementParselets = new HashMap<>();

  public Parser(List<Token> tokens) {
    this.tokens = tokens;
    registerDefaultParselets();
  }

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
    registerPrefix(TokenType.IDENTIFIER, new IdentifierParser());
    registerPrefix(TokenType.LPAREN, new GroupParser());
    registerPrefix(TokenType.LBRACKET, new ArrayLiteralParser());
    registerPrefix(TokenType.NEW, new ArrayCreationParser());
    var unaryParser = new UnaryParser();
    registerPrefix(TokenType.MINUS, unaryParser);
    registerPrefix(TokenType.NOT, unaryParser);
  }

  private void registerInfixParselets() {
    registerInfix(TokenType.ASSIGN, new AssignmentParser());
    registerBinaryOperators(Precedence.TERM, TokenType.PLUS, TokenType.MINUS);
    registerBinaryOperators(Precedence.FACTOR, TokenType.STAR, TokenType.SLASH, TokenType.PERCENT);
    registerBinaryOperators(Precedence.EQUALITY, TokenType.EQUAL, TokenType.NOT_EQUAL);
    registerBinaryOperators(
        Precedence.COMPARISON,
        TokenType.LESS,
        TokenType.LESS_EQUAL,
        TokenType.GREATER,
        TokenType.GREATER_EQUAL);
    registerBinaryOperators(Precedence.AND, TokenType.AND);
    registerBinaryOperators(Precedence.OR, TokenType.OR);
    registerInfix(TokenType.LPAREN, new CallParser());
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

  public void registerPrefix(TokenType type, PrefixParser parselet) {
    prefixParselets.put(type, parselet);
  }

  public void registerInfix(TokenType type, InfixParser parselet) {
    infixParselets.put(type, parselet);
  }

  public void registerStatement(TokenType type, StatementParser parselet) {
    statementParselets.put(type, parselet);
  }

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

  private ASTNode parseDeclaration() {
    if (checkReturnType()) {
      var typeToken = advance();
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

  private String parseTypeString() {
    Token typeToken = consumeType(ErrorMessages.EXPECT_PARAM_TYPE);
    String typeString = typeToken.text();
    if (match(TokenType.LBRACKET)) {
      consume(TokenType.RBRACKET, "Expect ']' after '[' in array type.");
      typeString += "[]";
    }
    return typeString;
  }

  private FunctionNode parseFunction(String returnType) {
    Token name = consume(TokenType.IDENTIFIER, ErrorMessages.EXPECT_FUNCTION_NAME);
    consume(TokenType.LPAREN, ErrorMessages.EXPECT_LPAREN_AFTER_FUNC);
    List<ParameterNode> params = parseParameters();
    consume(TokenType.RPAREN, ErrorMessages.EXPECT_RPAREN_AFTER_PARAMS);
    BlockNode body = parseBlock();
    return new FunctionNode(name.text(), returnType, params, body);
  }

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

  private VariableNode parseVarDecl(String typeString) {
    Token name = consume(TokenType.IDENTIFIER, ErrorMessages.EXPECT_VAR_NAME);
    ExpressionNode initializer = null;
    if (match(TokenType.ASSIGN)) {
      initializer = parseExpression();
    }
    consume(TokenType.SEMICOLON, ErrorMessages.EXPECT_SEMICOLON_AFTER_VAR);
    return new VariableNode(typeString, name.text(), initializer);
  }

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

  public ReturnNode parseReturnStmt() {
    ExpressionNode value = null;
    if (!check(TokenType.SEMICOLON)) {
      value = parseExpression();
    }
    consume(TokenType.SEMICOLON, ErrorMessages.EXPECT_SEMICOLON_AFTER_RETURN);
    return new ReturnNode(value);
  }

  public WhileNode parseWhileStmt() {
    consume(TokenType.LPAREN, ErrorMessages.EXPECT_LPAREN_AFTER_WHILE);
    ExpressionNode condition = parseExpression();
    consume(TokenType.RPAREN, ErrorMessages.EXPECT_RPAREN_AFTER_WHILE);
    BlockNode body = parseBlock();
    return new WhileNode(condition, body);
  }

  public ForNode parseForStmt() {
    consume(TokenType.LPAREN, ErrorMessages.EXPECT_LPAREN_AFTER_FOR);
    ASTNode initializer;
    if (match(TokenType.SEMICOLON)) {
      initializer = null;
    } else if (checkType()) {
      Token typeToken = advance();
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

  private VariableNode parseVarDeclWithoutSemicolon(String typeString) {
    Token name = consume(TokenType.IDENTIFIER, ErrorMessages.EXPECT_VAR_NAME);
    ExpressionNode initializer = null;
    if (match(TokenType.ASSIGN)) {
      initializer = parseExpression();
    }
    return new VariableNode(typeString, name.text(), initializer);
  }

  private StatementNode parseExprStatement() {
    ExpressionNode expr = parseExpression();
    consume(TokenType.SEMICOLON, ErrorMessages.EXPECT_SEMICOLON_AFTER_EXPR);
    return new ExpressionStatementNode(expr);
  }

  public ExpressionNode parseExpression() {
    return parseExpression(Precedence.NONE);
  }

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

  private int getInfixPrecedence() {
    InfixParser parselet = infixParselets.get(peek().tokenType());
    return parselet != null ? parselet.getPrecedence() : Precedence.NONE;
  }

  public boolean match(TokenType... types) {
    for (TokenType t : types) {
      if (check(t)) {
        advance();
        return true;
      }
    }
    return false;
  }

  public boolean check(TokenType type) {
    if (isAtEnd()) return false;
    return peek().tokenType() == type;
  }

  public boolean checkType() {
    return check(TYPE_TOKENS);
  }

  public boolean checkReturnType() {
    return check(RETURN_TYPE_TOKENS);
  }

  private boolean check(TokenType... types) {
    if (isAtEnd()) return false;
    for (TokenType type : types) {
      if (peek().tokenType() == type) return true;
    }
    return false;
  }

  public Token advance() {
    if (!isAtEnd()) current++;
    return previous();
  }

  public boolean isAtEnd() {
    return peek().tokenType() == TokenType.EOF;
  }

  public Token peek() {
    return tokens.get(current);
  }

  public Token peekNext() {
    if (current + 1 >= tokens.size()) return tokens.getLast();
    return tokens.get(current + 1);
  }

  public Token previous() {
    return tokens.get(current - 1);
  }

  public Token consume(TokenType type, String message) {
    if (check(type)) return advance();
    throw error(peek(), message);
  }

  public Token consumeType(String message) {
    for (TokenType type : TYPE_TOKENS) {
      if (check(type)) return advance();
    }
    throw error(peek(), message);
  }

  public ParserException error(Token token, String message) {
    return new ParserException(token, message);
  }

  private void synchronize() {
    advance();
    while (!isAtEnd()) {
      if (previous().tokenType() == TokenType.SEMICOLON) return;
      switch (peek().tokenType()) {
        case INT, STRING, LONG, WHILE, FOR, BOOL, IF, RETURN -> {
          return;
        }
        default -> {}
      }
      advance();
    }
  }
}
