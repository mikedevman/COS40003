# [LEC 04b] Java Threads & Concurrency Issues | COS40003 Exam Reference

> **Quick Summary**:
>
> * **`start()` vs. `run()`**: `start()` creates an OS thread; `run()` executes synchronously on caller's thread!
> * **Non-Atomic Operations**: `count++` compiles to 3 instructions (`LOAD`, `ADD`, `STORE`) → causes Lost Updates.
> * **Variable Scopes**: `localData` (Stack, safe), `instanceData` (Heap, unsafe if instance shared), `classData` (`static`, unsafe across ALL instances).

---

## 1. Quick Reference & Core Tables

### The 3 Java Variable Scopes (Classic Exam Problem)
```java
public class CounterTest implements Runnable {
    public static int classData = 0;   // Static (Class-level)
    public int instanceData = 0;       // Instance field (Heap)

    public void run() {
        int localData = 0;             // Local variable (Stack)
        for (int i = 0; i < 10000000; i++) {
            localData++;
            instanceData++;
            classData++;
        }
    }
}
```

| Variable | Stored In | Shared Across Threads? | 2 Threads Running Result | Explanation |
| :--- | :--- | :--- | :---: | :--- |
| **`localData`** | Thread **Stack** | **Never Shared** | **`10,000,000`** | Every thread allocates its own private stack frame. Fully thread-safe. |
| **`instanceData`** | Object **Heap** | **Shared IF threads share the same instance** | **`!= 20,000,000`** | If `new Thread(inst)` shares `inst`, threads race on the memory address. *(Safe if each thread uses a separate `new CounterTest()`)*. |
| **`classData`** | Static Area | **Always Shared across ALL instances** | **`!= 20,000,000`** | Static variables belong to the Class definition. Even with separate object instances, threads race on the same static address! |

### Java Standard Library Thread Safety Rules
* **`java.lang`**: Core immutable classes (`String`, `Integer`, `Math`) are **thread-safe**.
* **`java.util` Collections**: `ArrayList`, `LinkedList`, `HashMap`, `HashSet` are **NOT thread-safe**! Concurrent modification corrupts internal structures. *(Use `ConcurrentHashMap` or `Collections.synchronizedList()`)*.
* **Java GUIs (AWT / Swing)**: **NOT thread-safe**! All UI mutations must run strictly on the Event Dispatch Thread (EDT).
* **Safe Exceptions**: `java.util.Random` and `System.out.println()` are internally synchronized and **thread-safe**.

---

## 2. Dissecting Non-Atomic Operations (Assembly Trace)

A high-level `x++` operation compiles to three separate machine assembly instructions:
```assembly
1. LOAD:   Mov Addr1, R1   ; Read value from RAM into CPU register R1
2. MODIFY: Add 1, R1       ; Increment register in ALU
3. STORE:  Mov R1, Addr1   ; Write updated value back to RAM
```

### Interleaving Failure Trace (Starting value = 50):

| Step | Thread 1 (R1) | Thread 2 (R2) | Memory (`Addr1`) | Commentary |
| :---: | :---: | :---: | :---: | :--- |
| **1** | `Mov Addr1, R1` (50) | — | 50 | Thread 1 reads 50 into register R1 |
| **2** | `Add 1, R1` (51) | — | 50 | Thread 1 increments R1 to 51 |
| **Context Switch** | *(R1 saved = 51)* | — | 50 | Timer interrupt preempts Thread 1 |
| **3** | — | `Mov Addr1, R2` (50) | 50 | Thread 2 reads original 50 from RAM |
| **4** | — | `Add 1, R2` (51) | 50 | Thread 2 increments R2 to 51 |
| **5** | — | `Mov R2, Addr1` (51) | **51** | Thread 2 writes 51 to RAM |
| **Context Switch** | *(R1 restored = 51)*| — | 51 | Thread 1 restored by scheduler |
| **6** | `Mov R1, Addr1` (51) | — | **51** | Thread 1 overwrites RAM with its saved 51! |

* **Outcome**: Two separate increments executed, but final memory value is **51 instead of 52** (a **Lost Update** caused by a race condition).

---

## 3. Production Java Code Patterns

### Spawning Threads: `Runnable` vs. `Thread`
```java
// Preferred: Implementing Runnable (permits extending another class)
public class Task implements Runnable {
    @Override
    public void run() {
        System.out.println("Running in thread: " + Thread.currentThread().getId());
    }
}

// Spawning:
Thread t = new Thread(new Task());
t.start(); // Spawns OS thread and asynchronously invokes run()
t.join();  // Blocks calling thread until t finishes
```

### Java Thread Pools (`ExecutorService`)
```java
import java.util.concurrent.*;

ExecutorService pool = Executors.newFixedThreadPool(4); // Pool of 4 worker threads

pool.execute(new TaskA()); // Submits task to internal FIFO queue
pool.execute(new TaskB());

pool.shutdown(); // Rejects new submissions; processes existing queue
pool.awaitTermination(60, TimeUnit.SECONDS); // Blocks until all complete
```

* **How Thread Pools Work Internally**:
  1. A fixed pool of worker threads is created at startup.
  2. If the task queue is empty, worker threads block on `wait()`.
  3. When a task is submitted, it enters the queue and calls `notify()`.
  4. An idle worker executes the task and returns to the pool without dying.

---

## 4. Exam Traps & Common Fallacies

* **Trap 1: `start()` vs. `run()`**:
    * `t.start()`: Instructs JVM/OS to allocate a stack and spawn an asynchronous thread.
    * Calling `t.run()` directly merely invokes a standard Java method **synchronously on the caller's thread**. No new thread is created!
* **Trap 2: Deprecated Methods**:
    * `Thread.stop()`, `suspend()`, and `resume()` are **deprecated and unsafe** because they release object monitors immediately, leaving shared data structures in inconsistent states.
* **Trap 3: Sizing Thread Pools & Request Overload**:
    * Pool too large: Excessive context switching and RAM exhaustion.
    * Pool too small: Requests queue up, causing high latency.
    * *Handling Overload*: Bound the task queue capacity. When full, reject incoming requests (e.g., HTTP 503) rather than crashing the JVM.