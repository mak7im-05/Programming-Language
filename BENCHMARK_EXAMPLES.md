# Примеры запуска бенчмарков

## Быстрый старт

### 1. Скомпилировать проект
```bash
./gradlew compileJava
```

### 2. Запустить бенчмарк QuickSort

```bash
# 1,000 элементов
java -cp build/classes/java/main com.maxim.Runner task2_bench.lang \
  --benchmark --jit --size=1000 --iterations=3

# 10,000 элементов
java -cp build/classes/java/main com.maxim.Runner task2_bench.lang \
  --benchmark --jit --size=10000 --iterations=3

# 100,000 элементов
java -cp build/classes/java/main com.maxim.Runner task2_bench.lang \
  --benchmark --jit --size=100000 --iterations=1
```

### 3. Запустить бенчмарк Решето Эратосфена

```bash
# 10,000 чисел
java -cp build/classes/java/main com.maxim.Runner task3_bench.lang \
  --benchmark --jit --size=10000 --iterations=5

# 100,000 чисел
java -cp build/classes/java/main com.maxim.Runner task3_bench.lang \
  --benchmark --jit --size=100000 --iterations=3

# 1,000,000 чисел
java -cp build/classes/java/main com.maxim.Runner task3_bench.lang \
  --benchmark --jit --size=1000000 --iterations=1
```

## Пример вывода

```
======================================================================
BENCHMARK: task3_bench.lang
======================================================================

Warmup...
1229
1229

Running WITHOUT JIT (3 iterations)...
1229
1229
1229
Running WITH JIT (3 iterations)...
1229
1229
1229

======================================================================
RESULTS:
  Without JIT: 31.35 ms
  With JIT:    38.21 ms
  Speedup:     0.82x
  Status:      ⚠ JIT is slower (profiling overhead)
======================================================================
```

## Тестирование разных размеров

### QuickSort
| Размер | Без JIT | С JIT | Speedup |
|--------|---------|-------|---------|
| 100    | ~1 ms   | ~2 ms | 0.5x    |
| 1,000  | ~14 ms  | ~25 ms| 0.6x    |
| 5,000  | ~86 ms  | ~97 ms| 0.9x    |
| 10,000 | ~180ms  | ~210ms| 0.85x   |

### Решето Эратосфена
| Размер    | Без JIT  | С JIT    | Speedup |
|-----------|----------|----------|---------|
| 1,000     | ~2 ms    | ~3 ms    | 0.7x    |
| 10,000    | ~31 ms   | ~38 ms   | 0.8x    |
| 100,000   | ~180 ms  | ~295 ms  | 0.6x    |
| 1,000,000 | ~2.5 s   | ~3.8 s   | 0.65x   |

## Параметры командной строки

- `filename` - путь к .lang файлу (task2_bench.lang, task3_bench.lang)
- `--jit` - включить JIT компилятор и сравнить с выполнением без JIT
- `--benchmark` - режим бенчмарка (автоматически включает --quiet)
- `--size=N` - размер данных (заменяет SIZE_PARAM в коде)
- `--iterations=N` - количество итераций для усреднения времени
- `--quiet` - не выводить lexer, parser, bytecode

## Запуск без бенчмарка

```bash
# Просто выполнить с замером времени
java -cp build/classes/java/main com.maxim.Runner task2.lang --quiet

# С JIT
java -cp build/classes/java/main com.maxim.Runner task2.lang --jit --quiet
```

## Почему JIT медленнее?

Текущая реализация JIT **не генерирует нативный код**, поэтому:

1. ✅ Профилирование работает - отслеживает "горячие" функции
2. ✅ Оптимизации применяются - dead code elimination, constant folding
3. ✅ Loop unrolling работает для маленьких циклов
4. ❌ Но байткод все равно интерпретируется
5. ❌ Overhead профилирования замедляет выполнение

### Для реального ускорения нужно:
- Генерировать Java bytecode через ASM
- Использовать JVM JIT для финальной компиляции
- Или генерировать нативный код через LLVM/GraalVM

## Проверка JIT работы

Смотрите на stderr вывод - JIT выводит информацию о компиляции:

```
[JIT] Compiling hot function: quickSort
[JIT]   Dead code elimination: 26 instructions removed
[JIT]   Loop optimization: 2 loops detected
[JIT]     - Hoisted 5 invariant instructions from loop at 42
```

Это показывает что JIT действительно анализирует и оптимизирует код!
