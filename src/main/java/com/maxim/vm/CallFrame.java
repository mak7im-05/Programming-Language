package com.maxim.vm;

import com.maxim.exception.VMException;

/**
 * Фрейм вызова функции.
 * Содержит адрес возврата и локальные переменные функции.
 */
public class CallFrame {
    private final int returnAddress;
    private final Object[] localVariables;

    public CallFrame(int returnAddress, int localCount) {
        this.returnAddress = returnAddress;
        this.localVariables = new Object[localCount];
    }

    public int getReturnAddress() {
        return returnAddress;
    }

    public void setLocal(int index, Object value) {
        if (index < 0 || index >= localVariables.length) {
            throw new VMException("Local variable index out of bounds: " + index);
        }
        localVariables[index] = value;
    }

    public Object getLocal(int index) {
        if (index < 0 || index >= localVariables.length) {
            throw new VMException("Local variable index out of bounds: " + index);
        }
        Object value = localVariables[index];
        if (value == null) {
            throw new VMException("Uninitialized local variable at index: " + index);
        }
        return value;
    }
    
    public Object getLocalUnsafe(int index) {
        // Для GC - возвращать null если не инициализирована
        if (index < 0 || index >= localVariables.length) {
            return null;
        }
        return localVariables[index];
    }

    public int getLocalCount() {
        return localVariables.length;
    }
}
