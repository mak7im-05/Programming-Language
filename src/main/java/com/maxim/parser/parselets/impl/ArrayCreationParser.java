package com.maxim.parser.parselets.impl;

import com.maxim.lexer.Token;
import com.maxim.lexer.TokenType;
import com.maxim.parser.Parser;
import com.maxim.parser.ast.ArrayCreationNode;
import com.maxim.parser.ast.ExpressionNode;
import com.maxim.parser.parselets.PrefixParser;

public class ArrayCreationParser implements PrefixParser {

    @Override
    public ExpressionNode parse(Parser parser, Token token) {
        // new Type[size]
        // Expect type token (int, boolean, long, string)
        Token typeToken = parser.consumeType("Expect type after 'new'");
        String elementType = typeToken.text();

        // Expect [
        parser.consume(TokenType.LBRACKET, "Expect '[' after type in array creation");

        // Parse size expression
        ExpressionNode sizeExpr = parser.parseExpression();

        // Expect ]
        parser.consume(TokenType.RBRACKET, "Expect ']' after array size");

        return new ArrayCreationNode(elementType, sizeExpr);
    }
}
