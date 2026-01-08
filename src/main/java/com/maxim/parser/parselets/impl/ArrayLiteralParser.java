package com.maxim.parser.parselets.impl;

import com.maxim.lexer.Token;
import com.maxim.lexer.TokenType;
import com.maxim.parser.Parser;
import com.maxim.parser.parselets.PrefixParser;
import com.maxim.parser.ast.ArrayLiteralNode;
import com.maxim.parser.ast.ExpressionNode;

import java.util.ArrayList;
import java.util.List;

/**
 * Парсит литерал массива: [1, 2, 3]
 */
public class ArrayLiteralParser implements PrefixParser {
    @Override
    public ExpressionNode parse(Parser parser, Token token) {
        List<ExpressionNode> elements = new ArrayList<>();

        if (!parser.check(TokenType.RBRACKET)) {
            do {
                elements.add(parser.parseExpression());
            } while (parser.match(TokenType.COMMA));
        }

        parser.consume(TokenType.RBRACKET, "Expect ']' after array elements.");
        return new ArrayLiteralNode(elements);
    }
}
