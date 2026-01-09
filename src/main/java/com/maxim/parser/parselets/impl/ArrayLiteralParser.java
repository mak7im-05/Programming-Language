package com.maxim.parser.parselets.impl;

import com.maxim.exception.ParserException;
import com.maxim.lexer.Token;
import com.maxim.lexer.TokenType;
import com.maxim.parser.Parser;
import com.maxim.parser.parselets.PrefixParser;
import com.maxim.parser.ast.ArrayLiteralNode;
import com.maxim.parser.ast.ExpressionNode;
import com.maxim.parser.ast.LiteralNode;

import java.util.ArrayList;
import java.util.List;

/**
 * Парсит литерал массива: [1, 2, 3]
 */
public class ArrayLiteralParser implements PrefixParser {
    @Override
    public ExpressionNode parse(Parser parser, Token token) {
        List<LiteralNode> elements = new ArrayList<>();

        if (!parser.check(TokenType.RBRACKET)) {
            do {
                ExpressionNode expr = parser.parseExpression();
                if (!(expr instanceof LiteralNode)) {
                    throw new ParserException(parser.peek(), "Array elements must be literals.");
                }
                elements.add((LiteralNode) expr);
            } while (parser.match(TokenType.COMMA));
        }

        parser.consume(TokenType.RBRACKET, "Expect ']' after array elements.");
        return new ArrayLiteralNode(elements);
    }
}
