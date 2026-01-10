package com.maxim.vm;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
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
    
    public void collectGarbage(List<HeapObject> roots) {
        for (HeapObject obj : objects) {
            obj.unmark();
        }

        for (HeapObject root : roots) {
            markObject(root);
        }
        
        objects.removeIf(obj -> !obj.isMarked());
    }

    private void markObject(HeapObject obj) {
        Deque<HeapObject> stack = new ArrayDeque<>();
        stack.push(obj);

        while (!stack.isEmpty()) {
            HeapObject current = stack.pop();
            if (current.isMarked()) continue;

            current.mark();

            if (current instanceof ArrayObject arr) {
                for (int i = 0; i < arr.getLength(); i++) {
                    if (arr.get(i) instanceof HeapObject ho) {
                        stack.push(ho);
                    }
                }
            }
        }
    }
}
