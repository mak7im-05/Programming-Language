package com.maxim.vm;

/**
 * Исключение времени выполнения виртуальной машины
 */
public class VMException extends RuntimeException {
    public VMException(String message) {
        super(message);
    }

    public VMException(String message, Throwable cause) {
        super(message, cause);
    }
}
