package com.maxim.vm;

/**
 * Объект массива в куче.
 * Хранит массив значений любого типа.
 */
public class ArrayObject extends HeapObject {
    private final Object[] elements;
    
    public ArrayObject(int size) {
        if (size < 0) {
            throw new IllegalArgumentException("Array size cannot be negative: " + size);
        }
        this.elements = new Object[size];
    }
    
    public int getLength() {
        return elements.length;
    }
    
    public Object get(int index) {
        if (index < 0 || index >= elements.length) {
            throw new ArrayIndexOutOfBoundsException("Index " + index + " out of bounds for array length " + elements.length);
        }
        return elements[index];
    }
    
    public void set(int index, Object value) {
        if (index < 0 || index >= elements.length) {
            throw new ArrayIndexOutOfBoundsException("Index " + index + " out of bounds for array length " + elements.length);
        }
        elements[index] = value;
    }
    
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < elements.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(elements[i]);
        }
        sb.append("]");
        return sb.toString();
    }
}
