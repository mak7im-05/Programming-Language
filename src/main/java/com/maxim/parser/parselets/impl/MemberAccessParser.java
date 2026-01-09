package com.maxim.parser.parselets.impl;

import com.maxim.lexer.Token;
import com.maxim.lexer.TokenType;
import com.maxim.parser.Parser;
import com.maxim.parser.Precedence;
import com.maxim.parser.parselets.InfixParser;
import com.maxim.parser.ast.ExpressionNode;
import com.maxim.parser.ast.MemberAccessNode;

/**
 * Парсит доступ к свойству: obj.member (например arr.length)
 */
public class MemberAccessParser implements InfixParser {
    @Override
    public ExpressionNode parse(Parser parser, ExpressionNode left, Token token) {
        Token member = parser.consume(TokenType.IDENTIFIER, "Expect property name after '.'.");
        return new MemberAccessNode(left, member.text());
    }

    @Override
    public int getPrecedence() {
        return Precedence.CALL;
    }
}
