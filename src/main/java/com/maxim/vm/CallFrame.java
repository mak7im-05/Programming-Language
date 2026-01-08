package com.maxim.vm;

/**
 * Фрейм вызова функции.
 * Содержит адрес возврата и локальные переменные функции.
 */
public class CallFrame {
    private final int returnAddress;
    private final Object[] locals;

    public CallFrame(int returnAddress, int localCount) {
        this.returnAddress = returnAddress;
        this.locals = new Object[localCount];
    }

    public int returnAddress() {
        return returnAddress;
    }

    public void setLocal(int index, Object value) {
        if (index < 0 || index >= locals.length) {
            throw new VMException("Local variable index out of bounds: " + index);
        }
        locals[index] = value;
    }

    public Object getLocal(int index) {
        if (index < 0 || index >= locals.length) {
            throw new VMException("Local variable index out of bounds: " + index);
        }
        Object value = locals[index];
        if (value == null) {
            throw new VMException("Uninitialized local variable at index: " + index);
        }
        return value;
    }

    public int getLocalCount() {
        return locals.length;
    }
}
