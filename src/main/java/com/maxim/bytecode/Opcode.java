package com.maxim.bytecode;

/**
 * Набор всех инструкций виртуальной машины.
 * Стек-ориентированная архитектура.
 */
public enum Opcode {
    // Загрузка констант в стек
    LDC_INT(1),          // LDC_INT <value(4 bytes)> - загрузить целое число
    LDC_STRING(2),       // LDC_STRING <index(2 bytes)> - загрузить строку из таблицы констант
    LDC_TRUE(3),         // LDC_TRUE - загрузить true
    LDC_FALSE(4),        // LDC_FALSE - загрузить false

    // Загрузка/сохранение переменных
    LOAD(5),             // LOAD <index(2 bytes)> - загрузить локальную переменную со стека вызовов
    STORE(6),            // STORE <index(2 bytes)> - сохранить локальную переменную

    // Арифметические операции
    ADD(7),              // Сложить два верхних значения в стеке
    SUB(8),              // Вычесть два верхних значения в стеке
    MUL(9),              // Умножить два верхних значения в стеке
    DIV(10),             // Разделить два верхних значения в стеке
    MOD(11),             // Остаток от деления

    // Логические операции
    NOT(12),             // Логическое НЕ
    AND(13),             // Логическое И
    OR(14),              // Логическое ИЛИ

    // Операции сравнения
    EQ(15),              // Равно
    NE(16),              // Не равно
    LT(17),              // Меньше
    LE(18),              // Меньше или равно
    GT(19),              // Больше
    GE(20),              // Больше или равно

    // Управление потоком выполнения
    JMP(21),             // JMP <offset(2 bytes)> - безусловный переход
    JMP_FALSE(22),       // JMP_FALSE <offset(2 bytes)> - переход если верхнее значение стека false
    JMP_TRUE(23),        // JMP_TRUE <offset(2 bytes)> - переход если верхнее значение стека true

    // Вызовы функций
    CALL(24),            // CALL <function_index(2 bytes)> - вызвать функцию
    RET(25),             // Вернуться из функции
    RET_VALUE(26),       // Вернуться из функции с возвращаемым значением

    // Работа со стеком
    POP(27),             // Удалить верхнее значение из стека
    DUP(28),             // Дублировать верхнее значение стека

    // Встроенные функции
    PRINT_INT(29),       // Вывести целое число
    PRINT_STRING(30),    // Вывести строку
    PRINT_BOOL(31),      // Вывести boolean

    // Разное
    NOP(32),             // No operation
    HALT(33);            // Остановить выполнение

    public final int code;

    Opcode(int code) {
        this.code = code;
    }

    public static Opcode fromCode(int code) {
        for (Opcode op : values()) {
            if (op.code == code) {
                return op;
            }
        }
        throw new IllegalArgumentException("Unknown opcode: " + code);
    }
}
