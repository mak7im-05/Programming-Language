package com.maxim.vm;

import java.util.ArrayList;
import java.util.List;

/**
 * Куча для динамически выделяемых объектов.
 * Управляет памятью и предоставляет простой Mark-and-Sweep GC.
 */
public class Heap {
    private final List<HeapObject> objects = new ArrayList<>();
    private static final int GC_THRESHOLD = 20; // Запускать GC после 20 объектов
    
    /**
     * Выделить объект в куче
     */
    public <T extends HeapObject> T allocate(T object) {
        objects.add(object);
        
        // Запустить GC если превышен порог
        if (objects.size() >= GC_THRESHOLD) {
            // GC будет вызываться извне VM, здесь просто проверяем порог
        }
        
        return object;
    }
    
    /**
     * Получить количество объектов в куче
     */
    public int size() {
        return objects.size();
    }
    
    /**
     * Mark-and-Sweep Garbage Collector
     * 
     * @param roots корневые объекты (из стека и локальных переменных)
     */
    public void collectGarbage(List<Object> roots) {
        // Phase 1: Unmark all objects
        for (HeapObject obj : objects) {
            obj.unmark();
        }
        
        // Phase 2: Mark reachable objects from roots
        for (Object root : roots) {
            if (root instanceof HeapObject) {
                markObject((HeapObject) root);
            }
        }
        
        // Phase 3: Sweep unmarked objects
        objects.removeIf(obj -> !obj.isMarked());
    }
    
    /**
     * Рекурсивно пометить объект и все его ссылки
     */
    private void markObject(HeapObject obj) {
        if (obj == null || obj.isMarked()) {
            return;
        }
        
        obj.mark();
        
        // Если это массив, пометить все объекты внутри него
        if (obj instanceof ArrayObject) {
            ArrayObject array = (ArrayObject) obj;
            for (int i = 0; i < array.getLength(); i++) {
                Object element = array.get(i);
                if (element instanceof HeapObject) {
                    markObject((HeapObject) element);
                }
            }
        }
    }
}
