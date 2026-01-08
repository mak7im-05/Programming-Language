package com.maxim.bytecode;

import java.util.*;

/**
 * Представляет полный скомпилированный модуль.
 * Содержит инструкции, таблицу констант и метаданные функций.
 */
public class Bytecode {
    private final List<Instruction> instructions = new ArrayList<>();
    private final List<String> stringConstants = new ArrayList<>();
    private final List<FunctionMetadata> functions = new ArrayList<>();
    private final Map<String, Integer> functionIndexMap = new HashMap<>();

    /**
     * Добавить инструкцию в байт-код
     */
    public int emit(Instruction instruction) {
        int address = instructions.size();
        instructions.add(instruction);
        return address;
    }

    /**
     * Добавить инструкцию без параметров
     */
    public int emit(Opcode opcode) {
        return emit(new Instruction(opcode));
    }

    /**
     * Зарегистрировать константную строку и вернуть её индекс
     */
    public int addStringConstant(String value) {
        // Проверить, есть ли уже такая строка
        int index = stringConstants.indexOf(value);
        if (index != -1) {
            return index;
        }
        stringConstants.add(value);
        return stringConstants.size() - 1;
    }

    /**
     * Получить строковую константу по индексу
     */
    public String getStringConstant(int index) {
        if (index < 0 || index >= stringConstants.size()) {
            throw new IndexOutOfBoundsException("String constant index out of bounds: " + index);
        }
        return stringConstants.get(index);
    }

    /**
     * Зарегистрировать функцию
     */
    public void registerFunction(FunctionMetadata metadata) {
        int index = functions.size();
        functions.add(metadata);
        functionIndexMap.put(metadata.name(), index);
    }

    /**
     * Обновить метаданные функции по имени
     */
    public void updateFunction(String name, FunctionMetadata metadata) {
        Integer index = functionIndexMap.get(name);
        if (index == null) {
            throw new IllegalArgumentException("Function not found: " + name);
        }
        functions.set(index, metadata);
    }

    /**
     * Получить метаданные функции по имени
     */
    public FunctionMetadata getFunction(String name) {
        Integer index = functionIndexMap.get(name);
        if (index == null) {
            return null;
        }
        return functions.get(index);
    }

    /**
     * Получить метаданные функции по индексу
     */
    public FunctionMetadata getFunctionByIndex(int index) {
        if (index < 0 || index >= functions.size()) {
            throw new IndexOutOfBoundsException("Function index out of bounds: " + index);
        }
        return functions.get(index);
    }

    /**
     * Получить индекс функции по имени
     */
    public int getFunctionIndex(String name) {
        Integer index = functionIndexMap.get(name);
        if (index == null) {
            throw new IllegalArgumentException("Function not found: " + name);
        }
        return index;
    }

    /**
     * Получить количество функций
     */
    public int getFunctionCount() {
        return functions.size();
    }

    /**
     * Получить инструкцию по адресу
     */
    public Instruction getInstruction(int address) {
        if (address < 0 || address >= instructions.size()) {
            throw new IndexOutOfBoundsException("Instruction address out of bounds: " + address);
        }
        return instructions.get(address);
    }

    /**
     * Обновить инструкцию по адресу (для патчинга переходов)
     */
    public void patchInstruction(int address, Instruction instruction) {
        if (address < 0 || address >= instructions.size()) {
            throw new IndexOutOfBoundsException("Instruction address out of bounds: " + address);
        }
        instructions.set(address, instruction);
    }

    /**
     * Получить текущий размер байт-кода
     */
    public int size() {
        return instructions.size();
    }

    /**
     * Получить все инструкции
     */
    public List<Instruction> getInstructions() {
        return instructions;
    }

    /**
     * Получить все строковые константы
     */
    public List<String> getStringConstants() {
        return stringConstants;
    }

    /**
     * Получить все функции
     */
    public Collection<FunctionMetadata> getFunctions() {
        return functions;
    }

    /**
     * Получить красивое представление байт-кода для отладки
     */
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== BYTECODE ===\n");

        sb.append("\n--- Functions ---\n");
        for (int i = 0; i < functions.size(); i++) {
            FunctionMetadata func = functions.get(i);
            sb.append(String.format("  [%d] %s\n", i, func));
        }

        sb.append("\n--- String Constants ---\n");
        for (int i = 0; i < stringConstants.size(); i++) {
            sb.append(String.format("  [%d] \"%s\"\n", i, stringConstants.get(i)));
        }

        sb.append("\n--- Instructions ---\n");
        for (int i = 0; i < instructions.size(); i++) {
            sb.append(String.format("  %04d: %s\n", i, instructions.get(i)));
        }

        return sb.toString();
    }
}
