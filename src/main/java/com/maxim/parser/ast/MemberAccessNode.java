package com.maxim.parser.ast;

/**
 * Доступ к свойству объекта: arr.length
 */
public class MemberAccessNode extends ExpressionNode {
    private final ExpressionNode object;
    private final String member;

    public MemberAccessNode(ExpressionNode object, String member) {
        this.object = object;
        this.member = member;
    }

    public ExpressionNode getObject() {
        return object;
    }

    public String getMember() {
        return member;
    }
}
