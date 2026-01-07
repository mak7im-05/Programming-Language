package com.maxim.parser.parselets.impl;

import com.maxim.lexer.Token;
import com.maxim.lexer.TokenType;
import com.maxim.parser.parselets.InfixParser;
import com.maxim.parser.Parser;
import com.maxim.parser.Precedence;
import com.maxim.parser.ast.CallNode;
import com.maxim.parser.ast.ExpressionNode;

import java.util.ArrayList;
import java.util.List;

/**
 * Парсит вызовы функций: func(arg1, arg2)
 */
public class CallParser implements InfixParser {
    @Override
    public ExpressionNode parse(Parser parser, ExpressionNode callee, Token token) {
        List<ExpressionNode> arguments = new ArrayList<>();

        if (!parser.check(TokenType.RPAREN)) {
            do {
                arguments.add(parser.parseExpression());
            } while (parser.match(TokenType.COMMA));
        }

        parser.consume(TokenType.RPAREN, "Expect ')' after arguments.");
        return new CallNode(callee, arguments);
    }

    @Override
    public int getPrecedence() {
        return Precedence.CALL;
    }
}
