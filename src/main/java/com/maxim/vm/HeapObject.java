package com.maxim.vm;

/**
 * Базовый класс для объектов в куче.
 * Содержит флаг для пометки объекта во время GC.
 */
public abstract class HeapObject {
    private boolean marked = false; // Флаг для Mark-and-Sweep GC
    
    public boolean isMarked() {
        return marked;
    }
    
    public void mark() {
        this.marked = true;
    }
    
    public void unmark() {
        this.marked = false;
    }
}
