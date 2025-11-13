package com.maxim.parser.ast;

import com.maxim.lexer.TokenType;

public record ParameterNode(TokenType type, String name) {
}
