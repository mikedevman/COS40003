# 01 — Threads, Lifecycle & Shared Memory (Week 4)

> **Reference files in `programming_test/week 4/`:**
> - `Example1/Thread1/src/Thread1.java` & `PrintNumbers.java`
> - `Example1b(1)/Thread1/src/Thread1.java` & `PrintNumbers.java`
> - `Example2b/Thread 15/src/A.java`, `B.java`, `Example.java`
> - `Example3/IncrementTest/src/IncrementTest.java`
> - `Example3b/Example3b/IncrementTest/src/IncrementTest.java`

---

## 1. Two Ways to Create a Thread

### Way A: `extends Thread` (simplest — used in `Footy` and `Example1`/`Example2b`)
```java
public class Worker extends Thread {
    private String label;

    public Worker(String label) { // pass arguments via constructor!
        this.label = label;
    }

    @Override
    public void run() {
        System.out.println("Running: " + label);
    }
}

// In main:
Worker w = new Worker("A");
w.start(); // starts a NEW thread
```

### Way B: `implements Runnable` (used in `IncrementTest` and `Philosopher`)
```java
public class Task implements Runnable {
    @Override
    public void run() {
        System.out.println("Running task");
    }
}

// In main:
Task task = new Task();
Thread t1 = new Thread(task, "t1"); // optional thread name
t1.start();
```

### Critical Trap: `start()` vs `run()`
- **`t.start()`** spawns a **new concurrent thread** and calls `run()` on it.
- **`t.run()`** does **NOT** create a new thread—it just executes `run()` sequentially on the `main` thread. Always check that `start()` is called!

---

## 2. Essential Thread Methods

- **`t.join()`**: Makes the calling thread (usually `main`) **wait until thread `t` finishes**. Requires `try { t.join(); } catch (InterruptedException e) {}`.
  - See: `Example1b(1)/Thread1/src/Thread1.java`, `Example2b/Thread 15/src/Example.java`.
- **`Thread.sleep(ms)`**: Pauses the current thread for `ms` milliseconds (`1000` ms = `1` second). Throws `InterruptedException`.
  - **Warning (`Example3b`):** `Thread.sleep()` is for *simulating work/delay* (like running for 1s in `Footy`), **NEVER** for synchronization or controlling thread order!
- **`t.setName("T0")` / `Thread.currentThread().getName()`**: Sets and reads the thread's name.
- **`t.setPriority(1..10)`** (`MIN_PRIORITY = 1`, `NORM_PRIORITY = 5`, `MAX_PRIORITY = 10`):
  - Only a **scheduler hint**, NOT a guarantee of execution order. Never use priority for synchronization.

---

## 3. Passing Data to Threads

`run()` takes **no parameters**. To pass data (an array, a name, a delay time, a shared object, or a `Semaphore`) into a thread, **pass it through the constructor** and store it in fields (`this.x = x;`).
- See: `Example2b/Thread 15/src/A.java` (passes `int[]`) and `Footy/Player.java` (passes `name`, `delayTime`, and two `Semaphore`s).

---

## 4. What Is Shared vs. Private in Memory? (`Example3`)

Understanding this prevents almost every locking mistake:

| Variable Type | Example | Shared Between Threads? | Needs a Lock? |
| :--- | :--- | :--- | :--- |
| **Local variable** (inside `run()`) | `int localData = 0;` | **No** — each thread has its own stack copy | **No** |
| **Instance variable** (non-static field) | `int instanceData = 0;` | **Only if** threads share the **same object instance** (`new Thread(instance)`) | **Yes**, if shared |
| **Class variable** (`static` field) | `static int classData = 0;` | **Always** — shared across **all** instances and **all** threads | **Yes** (needs a `static` / `.class` lock if multiple instances exist!) |

### Why `x++` Causes a Race Condition
`x++` is **not atomic**—at the CPU level it is 3 steps:
1. Read `x`
2. Add `1`
3. Write `x` back

If Thread 1 and Thread 2 both read `x = 10`, both add 1, and both write `11`, one increment is **lost**. That is a **race condition**.
