# Garbage Collector (Сборщик мусора)

## Обзор

Виртуальная машина использует автоматическое управление памятью с помощью алгоритма **Mark-and-Sweep** (Пометка и очистка). GC автоматически освобождает память от объектов, которые больше не используются программой.

## Архитектура

### Основные компоненты

1. **Heap (Куча)** - управляет динамически выделяемыми объектами
2. **HeapObject** - базовый класс для всех объектов в куче
3. **ArrayObject** - реализация массивов в куче
4. **VirtualMachine** - собирает корневые объекты (GC roots) для сборки мусора

## Алгоритм Mark-and-Sweep

### Фаза 1: Unmark (Снятие пометок)
```java
for (HeapObject obj : objects) {
    obj.unmark();
}
```
Все объекты в куче помечаются как "недостижимые".

### Фаза 2: Mark (Пометка достижимых)
```java
for (Object root : roots) {
    markObject((HeapObject) root);
}
```
**GC roots (корневые объекты)** собираются из:
- Operand Stack (стек операндов)
- Call Stack (локальные переменные всех функций)
- Global Frame (глобальные переменные)

Алгоритм рекурсивно обходит граф объектов, начиная с корней:
1. Если объект уже помечен или `null` - пропустить
2. Пометить объект как достижимый
3. Если объект - массив, рекурсивно пометить все элементы массива

### Фаза 3: Sweep (Очистка)
```java
objects.removeIf(obj -> !obj.isMarked());
```
Удаляет все объекты, которые не были помечены на этапе Mark.

## Сбор корневых объектов (GC Roots)

### Оптимизация фильтрации

GC roots собираются **только объекты типа `HeapObject`**, исключая примитивы (Integer, Boolean, String и т.д.):

```java
private void runGarbageCollector() {
    List<Object> roots = new ArrayList<>();
    
    // Только HeapObject из operand stack
    for (Object obj : operandStack) {
        if (obj instanceof HeapObject) {
            roots.add(obj);
        }
    }
    
    // Только HeapObject из локальных переменных
    for (CallFrame frame : callStack) {
        for (int i = 0; i < frame.getLocalCount(); i++) {
            Object local = frame.getLocalUnsafe(i);
            if (local instanceof HeapObject) {
                roots.add(local);
            }
        }
    }
    
    // Только HeapObject из глобального фрейма
    for (int i = 0; i < globalFrame.getLocalCount(); i++) {
        Object local = globalFrame.getLocalUnsafe(i);
        if (local instanceof HeapObject) {
            roots.add(local);
        }
    }
    
    heap.collectGarbage(roots);
}
```

**Преимущества ранней фильтрации:**
- ✅ Меньше объектов передаётся в GC
- ✅ Меньше потребление памяти для списка roots
- ✅ GC не тратит время на проверку типов

## Когда запускается GC

GC запускается автоматически после выполнения каждой инструкции, если количество объектов в куче превышает порог:

```java
if (heap.size() >= 20) {
    runGarbageCollector();
}
```

**Порог:** 20 объектов (настраивается)

## Структура данных

### HeapObject
Базовый интерфейс для всех объектов в куче:
```java
public interface HeapObject {
    void mark();           // Пометить как достижимый
    void unmark();         // Снять пометку
    boolean isMarked();    // Проверить пометку
}
```

### ArrayObject
Динамический массив с GC-поддержкой:
- Хранит элементы типа `Object[]`
- Поддерживает вложенные массивы
- Автоматически участвует в сборке мусора
- Проверка границ массива при доступе

## Пример работы

### Код
```javascript
fn createArrays() {
    let a = [1, 2, 3];      // Массив в куче
    let b = [4, 5, 6];      // Массив в куче
    return a;               // b становится недостижимым
}

let result = createArrays();
// После выхода из функции: b удаляется GC
```

### Этапы GC
1. **Roots:** `result` (массив `[1,2,3]`)
2. **Mark:** Пометить массив `[1,2,3]`
3. **Sweep:** Удалить массив `[4,5,6]` (не помечен)

## Ограничения и особенности

### Текущая реализация
- ✅ Простая и понятная
- ✅ Корректно обрабатывает циклические ссылки
- ✅ Поддерживает вложенные массивы
- ⚠️ Stop-the-world (останавливает программу на время GC)
- ⚠️ Не оптимизирована для больших куч

### Будущие улучшения
- Generational GC (поколенческая сборка)
- Инкрементальная сборка (без полной остановки)
- Compacting (уплотнение памяти)
- Параллельная сборка мусора

## Отладка GC

Для отслеживания работы GC можно добавить логирование:

```java
private void runGarbageCollector() {
    int sizeBefore = heap.size();
    // ... сборка корней и вызов GC
    int sizeAfter = heap.size();
    System.out.println("GC: " + sizeBefore + " -> " + sizeAfter + 
                       " (freed: " + (sizeBefore - sizeAfter) + ")");
}
```

## Связанные файлы

- [Heap.java](src/main/java/com/maxim/vm/Heap.java) - управление кучей и алгоритм GC
- [VirtualMachine.java](src/main/java/com/maxim/vm/VirtualMachine.java) - сбор GC roots и запуск GC
- [HeapObject.java](src/main/java/com/maxim/vm/HeapObject.java) - интерфейс объектов в куче
- [ArrayObject.java](src/main/java/com/maxim/vm/ArrayObject.java) - реализация массивов
