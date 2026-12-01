# [LEC 05] Lock I - Synchronization Fundamentals | COS40003 Exam Reference

> **Quick Summary**:
>
> * **Mutual Exclusion (ME)**: Only one thread inside a critical section at any instant.
> * **`ReentrantLock` Idiom**: Always release lock in a `finally` block to prevent deadlock on exceptions.
> * **Constructor Rule**: Constructors CANNOT be synchronized (syntax error in Java).
> * **`synchronized` Effects**: Provides both Mutual Exclusion AND Memory Visibility (Happens-Before).

---

## 1. Quick Reference & Core Tables

### Core Concurrency Terminology

| Term | Formal Definition | Exam Indicator |
| :--- | :--- | :--- |
| **Critical Section** | Code block accessing shared mutable resources. | Must be executed with mutual exclusion. |
| **Race Condition** | Flaw where correctness depends on timing/interleaving of threads. | Concurrent increments producing wrong numbers. |
| **Indeterminate Program** | Output varies unpredictably from run to run due to race conditions. | Multiple runs produce different output values. |
| **Mutual Exclusion (ME)** | Guarantee that only 1 thread executes in a critical section at a time. | Enforced using Locks, Mutexes, or Semaphores. |
| **Atomicity** | "All-or-nothing" execution; operation cannot be split or interrupted. | Hardware atomic instructions (TAS, CAS). |

### `ReentrantLock` vs. `synchronized` Comparison Matrix

| Feature | `synchronized` Keyword | `ReentrantLock` Class |
| :--- | :--- | :--- |
| **Acquisition Style** | Implicit; automatic entry and exit. | Explicit `lock()` and mandatory `finally { unlock(); }`. |
| **Non-blocking Polling** | ✘ No: Must block until lock is available. | ✔ **`tryLock()`**: Returns `false` immediately if held. |
| **Timed Acquisition** | ✘ No. | ✔ **`tryLock(time, unit)`**: Waits up to timeout before aborting. |
| **Interruptibility** | ✘ No: Blocked thread **cannot be interrupted**. | ✔ **`lockInterruptibly()`**: Blocked thread unblocks on interrupt. |
| **Multiple Conditions** | ✘ Only 1 implicit wait-set per object. | ✔ Supports multiple independent `Condition` objects. |

---

## 2. Theoretical Mechanics & Synchronization Effects

### The Phone Booth Lock Model
* A lock acts like a single-occupant phone booth:
    * If empty (**Lock: FREE**), the first thread enters and locks the door (**Lock: SET**).
    * Subsequent threads must wait outside until the occupant unlocks and exits (**Lock: FREE**).

### The Two Effects of Synchronized Methods
1. **Mutual Exclusion**: No two invocations of synchronized methods on the same object instance can interleave.
2. **Memory Visibility (Happens-Before Relationship)**:
    * When a synchronized block/method exits, all modified memory is flushed to main memory.
    * When another thread enters a synchronized block on the same object, it is guaranteed to see all prior writes.

---

## 3. Production Code Patterns

### POSIX C Mutex Pattern
```c
#include <pthread.h>

pthread_mutex_t lock = PTHREAD_MUTEX_INITIALIZER;

void update_balance() {
    pthread_mutex_lock(&lock);   // Acquire
    balance++;                   // Critical Section
    pthread_mutex_unlock(&lock); // Release
}
```

### Java `ReentrantLock` Production Pattern
```java
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class SafeAccount {
    private double balance = 0;
    private final Lock lock = new ReentrantLock();

    public void deposit(double amount) {
        lock.lock();
        try {
            balance += amount; // Critical Section
        } finally {
            lock.unlock(); // GUARANTEED release even if exception is thrown
        }
    }
}
```

### Java Fine-Grained Locking (`MsLunch` Pattern)
```java
public class FineGrainedExample {
    private long c1 = 0, c2 = 0;
    private final Object lock1 = new Object();
    private final Object lock2 = new Object();

    public void inc1() {
        synchronized(lock1) { c1++; } // Only blocks threads calling inc1
    }
    public void inc2() {
        synchronized(lock2) { c2++; } // Threads calling inc2 run concurrently with inc1!
    }
}
```

---

## 4. Exam Traps & Common Fallacies

* **Trap 1: Can Constructors Be Synchronized in Java?**
    * **NO!** Writing `public synchronized MyClass()` is a **syntax error**.
    * *Reason*: Only the single thread constructing the object has a reference to it during instantiation.
* **Trap 2: Forgetting the `finally` Block with `ReentrantLock`**:
    * If `unlock()` is not in a `finally` block and an exception occurs inside the critical section, the lock is **never released**, permanently deadlocking any future callers.
* **Trap 3: Uninterruptible Sleep on Intrinsic Locks**:
    * A thread blocked waiting for a `synchronized` block **cannot be interrupted** via `Thread.interrupt()`. If a deadlock occurs, that thread remains permanently stuck until the entire JVM process is terminated.
    * *Fix*: Use `ReentrantLock.lockInterruptibly()`.