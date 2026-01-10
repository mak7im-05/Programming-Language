package com.maxim.bytecode;

/**
 * Набор всех инструкций виртуальной машины.
 * Стек-ориентированная архитектура.
 */
public enum Opcode {
    // Загрузка констант в стек
    LDC_INT(1),          // LDC_INT <value(4 bytes)> - загрузить целое число
    LDC_LONG(2),         // LDC_LONG <value(8 bytes)> - загрузить long число
    LDC_STRING(3),       // LDC_STRING <index(2 bytes)> - загрузить строку из таблицы констант
    LDC_TRUE(4),         // LDC_TRUE - загрузить true
    LDC_FALSE(5),        // LDC_FALSE - загрузить false

    // Загрузка/сохранение переменных
    LOAD(6),             // LOAD <index(2 bytes)> - загрузить локальную переменную со стека вызовов
    STORE(7),            // STORE <index(2 bytes)> - сохранить локальную переменную

    // Арифметические операции
    ADD(8),              // Сложить два верхних значения в стеке
    SUB(9),              // Вычесть два верхних значения в стеке
    MUL(10),             // Умножить два верхних значения в стеке
    DIV(11),             // Разделить два верхних значения в стеке
    MOD(12),             // Остаток от деления

    // Логические операции
    NOT(13),             // Логическое НЕ
    AND(14),             // Логическое И
    OR(15),              // Логическое ИЛИ

    // Операции сравнения
    EQ(16),              // Равно
    NE(17),              // Не равно
    LT(18),              // Меньше
    LE(19),              // Меньше или равно
    GT(20),              // Больше
    GE(21),              // Больше или равно

    // Управление потоком выполнения
    JMP(22),             // JMP <offset(2 bytes)> - безусловный переход
    JMP_FALSE(23),       // JMP_FALSE <offset(2 bytes)> - переход если верхнее значение стека false
    JMP_TRUE(24),        // JMP_TRUE <offset(2 bytes)> - переход если верхнее значение стека true

    // Вызовы функций
    CALL(25),            // CALL <function_index(2 bytes)> - вызвать функцию
    RET(26),             // Вернуться из функции
    RET_VALUE(27),       // Вернуться из функции с возвращаемым значением

    // Работа со стеком
    POP(28),             // Удалить верхнее значение из стека
    DUP(29),             // Дублировать верхнее значение стека

    // Встроенные функции
    PRINT(30),           // Универсальная печать (определяет тип автоматически)
    PRINT_INT(31),       // Вывести целое число
    PRINT_LONG(32),      // Вывести long число
    PRINT_STRING(33),    // Вывести строку
    PRINT_BOOL(34),      // Вывести boolean

    // Работа с массивами
    NEW_ARRAY(37),       // NEW_ARRAY <size(2 bytes)> - создать массив заданного размера
    ARRAY_LOAD(38),      // ARRAY_LOAD - загрузить элемент: [array, index] -> [value]
    ARRAY_STORE(39),     // ARRAY_STORE - сохранить элемент: [array, index, value] -> []
    ARRAY_LENGTH(40),    // ARRAY_LENGTH - получить длину: [array] -> [length]
    NEW_ARRAY_DYN(41),   // NEW_ARRAY_DYN - создать массив динамического размера: [size] -> [array]

    // Разное
    NOP(35),             // No operation
    HALT(36);            // Остановить выполнение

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
