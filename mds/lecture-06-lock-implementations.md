# [LEC 06] Lock II - Low-Level Implementations & Hardware Primitives | COS40003 Exam Reference

> **Quick Summary**:
>
> * **Hardware Support**: Test-And-Set (TAS), Compare-And-Swap (CAS), Fetch-And-Add (Ticket Lock).
> * **Fairness**: Ticket Lock guarantees **FIFO fairness**; TAS and CAS do not.
> * **Spin Overhead Fixes**: `yield()` (cooperative) or `park()`/`unpark()` (queue-based sleep).
> * **Static Variables**: Cannot be protected by `synchronized(this)`; must use `synchronized(Class.class)` or static lock.

---

## 1. Quick Reference: Hardware Primitives Comparison Matrix

| Locking Primitive | Mutual Exclusion | Fairness (No Starvation) | Single-CPU Overhead | Multi-Core Overhead |
| :--- | :---: | :---: | :---: | :---: |
| **Interrupt Disabling** | ✔ YES (Single CPU only) | ✔ YES | Low | ✘ FAILS on multi-core |
| **Loads/Stores (Flag)** | ✘ NO (Race Condition) | ✘ NO | High (Spinning) | High (Spinning) |
| **Test-And-Set (TAS)** | ✔ YES | ✘ NO | High (Spins full time slice) | Low (Short critical sections) |
| **Compare-And-Swap (CAS)**| ✔ YES | ✘ NO | High (Spinning) | Low (Short critical sections) |
| **Fetch-And-Add (Ticket)** | ✔ YES | **✔ YES (FIFO Guaranteed)** | High (Spinning) | Low (Short critical sections) |
| **TAS + `yield()`** | ✔ YES | ✘ NO | Moderate (O(N) context switches) | Moderate |
| **Queue-Based Sleep (`park`)**| ✔ YES | **✔ YES (FIFO Guaranteed)** | **Minimal (Optimal)** | **Minimal (Optimal)** |

---

## 2. Low-Level Implementation Mechanics

### 1. Test-And-Set (`atomic exchange`)
Atomically reads the old value at an address while setting it to a new value:
```c
int TestAndSet(int *old_ptr, int new_val) {
    int old = *old_ptr;  // 1. Fetch old value
    *old_ptr = new_val;  // 2. Set new value
    return old;          // 3. Return old value
}

// Spin Lock Implementation:
void lock(lock_t *lock) {
    while (TestAndSet(&lock->flag, 1) == 1)
        ; // Spin-wait
}
void unlock(lock_t *lock) {
    lock->flag = 0;
}
```

### 2. Compare-And-Swap (`CAS`)
Atomically updates memory only if it matches an expected value:
```c
int CompareAndSwap(int *ptr, int expected, int new_val) {
    int actual = *ptr;
    if (actual == expected)
        *ptr = new_val;
    return actual;
}

// Spin Lock Implementation:
void lock(lock_t *lock) {
    while (CompareAndSwap(&lock->flag, 0, 1) == 1)
        ; // Spin-wait
}
```

### 3. Fetch-And-Add & Ticket Lock (FIFO Fairness Guaranteed)
Atomically increments a memory counter and returns the previous value:
```c
typedef struct {
    int ticket;
    int turn;
} lock_t;

void lock_init(lock_t *lock) {
    lock->ticket = 0;
    lock->turn = 0;
}

void lock(lock_t *lock) {
    int myturn = FetchAndAdd(&lock->ticket); // Take ordered ticket
    while (lock->turn != myturn)
        ; // Spin-wait until ticket is called
}

void unlock(lock_t *lock) {
    lock->turn = lock->turn + 1; // Advance to next ticket in line
}
```
* **Why it Guarantees Fairness**: Every contending thread receives a monotonically increasing ticket number. Threads are served strictly in ticket order (FIFO); starvation is impossible.

---

## 3. Mitigating Spin Overhead via OS Primitives

### Cooperative Relinquishment (`yield()`)
```c
void lock() {
    while (TestAndSet(&flag, 1) == 1)
        yield(); // Voluntarily moves caller from Running -> Ready state
}
```
* *Limitation*: With N threads, N-1 threads repeatedly execute a run-and-yield pattern, consuming O(N) context-switch overheads before the lock holder runs.

### Queue-Based Sleeping (`park()` & `unpark()`)
* Modern OS kernels provide:
    * `park()`: Puts calling thread to sleep on an explicit queue.
    * `unpark(threadID)`: Wakes a specific thread by ID.
* When a thread fails to acquire a held lock, it enqueues its thread ID and calls `park()`.
* Upon `unlock()`, the owner calls `unpark(next_waiter_id)`. **Zero CPU cycles are wasted spinning**.

---

## 4. Protecting Shared Static Variables in Java

```java
public class SafeStaticCounter {
    private static int classCount = 0;

    // Method 1: Synchronize on the Class object
    public void inc1() {
        synchronized (SafeStaticCounter.class) {
            classCount++;
        }
    }

    // Method 2: Use a static ReentrantLock
    private static final ReentrantLock staticLock = new ReentrantLock();

    public void inc2() {
        staticLock.lock();
        try {
            classCount++;
        } finally {
            staticLock.unlock();
        }
    }
}
```

---

## 5. Exam Traps & Common Fallacies

* **Trap 1: Can Spin Locks (TAS) Work on a Non-Preemptive Uniprocessor?**
    * **NO!** The spinning thread holds the single CPU executing `while (TestAndSet() == 1)`. Because there is no preemption to interrupt it, the thread holding the lock never gets scheduled to unlock. The system hangs forever.
* **Trap 2: Why Software Flags (Loads & Stores) Fail**:
    * Testing `flag == 0` and setting `flag = 1` are two separate instructions. A context switch between them allows multiple threads to read `flag == 0` and enter the critical section simultaneously.
* **Trap 3: Disabling Interrupts**:
    * Disabling interrupts on CPU Core 0 does not prevent CPU Core 1 from running and entering the critical section simultaneously. It only works on uniprocessor systems.