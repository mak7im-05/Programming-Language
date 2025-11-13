package com.maxim.parser.ast;

import java.util.List;

public class FunctionNode extends StatementNode {
    private final String name;
    private final String returnType;
    private final List<ParameterNode> params;
    private final BlockNode body;

    public FunctionNode(String name, String returnType, List<ParameterNode> params, BlockNode body) {
        this.name = name;
        this.returnType = returnType;
        this.params = params;
        this.body = body;
    }

    public String getName() {
        return name;
    }

    public String getReturnType() {
        return returnType;
    }

    public List<ParameterNode> getParams() {
        return params;
    }

    public BlockNode getBody() {
        return body;
    }
}
