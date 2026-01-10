# JIT Compiler Benchmark

## Описание

JIT (Just-In-Time) компилятор с профилированием и оптимизацией байткода.

### Реализованные оптимизации:
- **Constant Folding** - вычисление константных выражений на этапе компиляции
- **Dead Code Elimination** - удаление недостижимого кода
- **Loop Unrolling** - развертка небольших циклов с известными границами (≤8 итераций)
- **Loop Invariant Detection** - обнаружение инвариантов цикла

## Использование

### Простой запуск с замером времени

```bash
# Без JIT
java -cp build/classes/java/main com.maxim.Runner task2.lang --quiet

# С JIT
java -cp build/classes/java/main com.maxim.Runner task2.lang --jit --quiet
```

### Режим бенчмарка

```bash
# Сравнение с JIT и без JIT
java -cp build/classes/java/main com.maxim.Runner task2_bench.lang \
  --benchmark --jit --size=10000 --iterations=5
```

## Параметры

- `--jit` - включить JIT компилятор
- `--benchmark` - режим бенчмарка (автоматически включает --quiet)
- `--quiet` - не выводить промежуточные стадии (lexer, parser, bytecode)
- `--size=N` - размер данных для параметризованных алгоритмов
- `--iterations=N` - количество итераций для усреднения (по умолчанию 1)

## Бенчмарк алгоритмов

### QuickSort

```bash
# 100 элементов
java -cp build/classes/java/main com.maxim.Runner task2_bench.lang \
  --benchmark --jit --size=100 --iterations=10

# 1,000 элементов
java -cp build/classes/java/main com.maxim.Runner task2_bench.lang \
  --benchmark --jit --size=1000 --iterations=5

# 10,000 элементов
java -cp build/classes/java/main com.maxim.Runner task2_bench.lang \
  --benchmark --jit --size=10000 --iterations=3

# 100,000 элементов
java -cp build/classes/java/main com.maxim.Runner task2_bench.lang \
  --benchmark --jit --size=100000 --iterations=1
```

### Решето Эратосфена

```bash
# 1,000 простых чисел
java -cp build/classes/java/main com.maxim.Runner task3_bench.lang \
  --benchmark --jit --size=1000 --iterations=10

# 10,000 простых чисел
java -cp build/classes/java/main com.maxim.Runner task3_bench.lang \
  --benchmark --jit --size=10000 --iterations=5

# 100,000 простых чисел
java -cp build/classes/java/main com.maxim.Runner task3_bench.lang \
  --benchmark --jit --size=100000 --iterations=3

# 1,000,000 простых чисел
java -cp build/classes/java/main com.maxim.Runner task3_bench.lang \
  --benchmark --jit --size=1000000 --iterations=1
```

## Пример вывода

```
======================================================================
BENCHMARK: task2_bench.lang
======================================================================

Warmup...

Running WITHOUT JIT (3 iterations)...
Running WITH JIT (3 iterations)...
[JIT] Compiling hot function: quickSort
[JIT]   Dead code elimination: 26 instructions removed
[JIT] Compiling hot function: partition
[JIT]   Dead code elimination: 31 instructions removed

======================================================================
RESULTS:
  Without JIT: 14.34 ms
  With JIT:    25.17 ms
  Speedup:     0.57x
  Status:      ⚠ JIT is slower (profiling overhead)
======================================================================
```

## Результаты

### Текущая реализация JIT

**Почему JIT медленнее?**

Текущая реализация JIT компилятора оптимизирует байткод, но не генерирует нативный код:

1. **Профилирование** добавляет overhead:
   - Замер времени выполнения каждой функции
   - Подсчет вызовов
   - Проверка "горячести" функций

2. **Оптимизация байткода** ограничена:
   - Constant folding уже выполнен компилятором
   - Dead code elimination находит мало кода
   - Байткод все равно интерпретируется

3. **Отсутствие нативной компиляции**:
   - JIT не генерирует Java bytecode через ASM
   - Не использует JVM JIT для финальной оптимизации
   - Оптимизированный байткод выполняется в том же интерпретаторе

### Для реального ускорения нужно:

1. **Генерация Java bytecode** - через ASM или ByteBuddy
2. **Мемоизация** - кеширование результатов чистых функций
3. **Специализация типов** - генерация версий без boxing/unboxing
4. **Inline кеширование** - встраивание часто используемых значений

## Настройка JIT

Параметры можно изменить в коде:

```java
// VirtualMachine.java, строка 45
this.profiler = new Profiler(50); // Порог "горячести": 50 вызовов

// JITCompiler.java, строка 173
if (loop.iterationCount() <= 8) // Развертка циклов до 8 итераций
```

## Архитектура JIT

```
┌─────────────┐
│  Bytecode   │
└──────┬──────┘
       │
       ▼
┌─────────────┐       Hot?        ┌──────────────┐
│  Profiler   │──────Yes───────────▶│ JIT Compiler │
│  (50 calls) │                     └──────┬───────┘
└─────────────┘                            │
                                           ▼
                                  ┌────────────────┐
                                  │ Optimized Code │
                                  └────────────────┘
```

1. **Profiler** отслеживает вызовы функций
2. После 50 вызовов функция становится "горячей"
3. **JIT Compiler** оптимизирует байткод
4. **OptimizedCode** сохраняется в кеше

## Файлы

- `task2.lang` - QuickSort с фиксированным массивом
- `task2_bench.lang` - Параметризованный QuickSort для бенчмарка
- `task3.lang` - Решето Эратосфена для 10,000 чисел
- `task3_bench.lang` - Параметризованное решето для бенчмарка
- `Runner.java` - Главный класс для запуска с поддержкой бенчмарка
