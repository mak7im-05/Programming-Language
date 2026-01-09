package com.maxim.parser.parselets.impl;

import com.maxim.lexer.Token;
import com.maxim.parser.Parser;
import com.maxim.parser.parselets.PrefixParser;
import com.maxim.parser.ast.ExpressionNode;
import com.maxim.parser.ast.LiteralNode;

/**
 * Парсит литералы: числа, строки, true, false.
 */
public class LiteralParser implements PrefixParser {
    @Override
    public ExpressionNode parse(Parser parser, Token token) {
        return switch (token.tokenType()) {
            case NUMBER -> new LiteralNode(Integer.parseInt(token.text()));
            case STRING_LITERAL -> new LiteralNode(token.text());
            case LONG_LITERAL -> {
                String text = token.text();
                yield new LiteralNode(Long.parseLong(text.substring(0, text.length() - 1)));
            }
            case TRUE -> new LiteralNode(true);
            case FALSE -> new LiteralNode(false);
            case STRING_LITERAL -> new LiteralNode(token.text());
            default -> throw new IllegalStateException("Unexpected literal token: " + token.tokenType());
        };
    }
}
