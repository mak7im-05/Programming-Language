package com.maxim.parser.parselets.impl;

import com.maxim.lexer.Token;
import com.maxim.lexer.TokenType;
import com.maxim.parser.Parser;
import com.maxim.parser.Precedence;
import com.maxim.parser.parselets.InfixParser;
import com.maxim.parser.ast.ArrayAccessNode;
import com.maxim.parser.ast.ExpressionNode;

/**
 * Парсит доступ к элементу массива: arr[index]
 */
public class ArrayAccessParser implements InfixParser {
    @Override
    public ExpressionNode parse(Parser parser, ExpressionNode left, Token token) {
        ExpressionNode index = parser.parseExpression();
        parser.consume(TokenType.RBRACKET, "Expect ']' after array index.");
        return new ArrayAccessNode(left, index);
    }

    @Override
    public int getPrecedence() {
        return Precedence.CALL;
    }
}
