package com.maxim.vm;

import java.util.ArrayList;
import java.util.List;

public class Heap {
    private final List<HeapObject> objects = new ArrayList<>();
    
    public <T extends HeapObject> T allocate(T object) {
        objects.add(object);
        return object;
    }

    public int size() {
        return objects.size();
    }
    
    public void collectGarbage(List<Object> roots) {
        for (HeapObject obj : objects) {
            obj.unmark();
        }

        for (Object root : roots) {
            markObject((HeapObject) root);
        }
        
        objects.removeIf(obj -> !obj.isMarked());
    }
    
    private void markObject(HeapObject obj) {
        if (obj == null || obj.isMarked()) {
            return;
        }
        
        obj.mark();
        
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
