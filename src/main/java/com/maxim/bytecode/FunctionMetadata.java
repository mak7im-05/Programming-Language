package com.maxim.bytecode;

/**
 * Метаданные скомпилированной функции.
 *
 * @param startAddress       Адрес первой инструкции функции в байт-коде
 * @param localVariableCount Количество локальных переменных
 */
public record FunctionMetadata(String name, String returnType, int parameterCount, int startAddress,
                               int localVariableCount) {

    @Override
    public String toString() {
        return String.format("%s %s(%d params, %d locals) @ %d", returnType, name, parameterCount, localVariableCount, startAddress);
    }

}
