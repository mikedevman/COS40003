# [LEC 07] Condition Variables & Thread Coordination | COS40003 Exam Reference

> **Quick Summary**:
>
> * **Purpose**: Thread coordination/ordering (locks handle mutual exclusion; CVs handle waiting on state).
> * **Golden Rule**: **Always check condition variables inside a `while` loop, NEVER `if`** (Mesa semantics).
> * **Bounded Buffer Rule**: Requires **two separate condition variables** (`empty` and `fill`) to prevent Wrong Wakeup deadlocks.

---

## 1. Quick Reference: Core APIs & Semantics

### POSIX C & Java Condition API Equivalents

| Action | POSIX C Primitive | Java `Condition` (`lock.newCondition()`) |
| :--- | :--- | :--- |
| **Wait (Sleep)** | `pthread_cond_wait(&cond, &mutex)` | `condition.await()` |
| **Timed Wait** | `pthread_cond_timedwait(&cond, &mutex, &ts)` | `condition.await(time, unit)` |
| **Signal (Wake 1)** | `pthread_cond_signal(&cond)` | `condition.signal()` |
| **Broadcast (Wake All)** | `pthread_cond_broadcast(&cond)` | `condition.signalAll()` |

### Hoare vs. Mesa Semantics Comparison

| Dimension | Hoare Semantics | Mesa Semantics (POSIX C, Java, Modern OS) |
| :--- | :--- | :--- |
| **Signal Action** | Signaling thread immediately yields CPU and lock directly to woken thread. | Signaling thread moves woken thread to **Ready queue**; signaling thread keeps running. |
| **State Guarantee** | Condition is guaranteed to hold when woken thread runs. | **No guarantee**: Another thread may sneak in and change state before woken thread executes. |
| **Code Pattern** | `if (!condition) wait();` | **`while (!condition) wait();` (MANDATORY)** |

---

## 2. The 6 Core Exam Questions & Answers (Essential Concepts)

### Q1: While the parent holds the lock and is waiting, how can the child acquire the lock?
* **Answer**: `pthread_cond_wait(&c, &m)` does two operations:
  1. It **atomically unlocks mutex `m`** and puts the caller to sleep on queue `c`.
  2. Upon wakeup, it **re-acquires mutex `m` before returning**. While the parent sleeps, the mutex is completely free for the child to acquire.

### Q2: Why must "unlock `m`, put thread to sleep and wait for `c`" be atomic?
* **Answer**: To prevent the **Lost Wakeup Race Condition**.
    * If non-atomic: Parent unlocks `m` → Context switch → Child runs to completion, sets `done = 1`, calls `signal(&c)` (no one waiting yet, signal discarded) → Context switch back → Parent calls sleep on `c` → **Parent sleeps forever!**

### Q3: Why is `signal()` placed inside the `lock()` and `unlock()` block?
* **Answer**: Prevents race conditions between signaling and state modification, guaranteeing that the condition change and notification occur atomically.

### Q4: Why must we use `while (done == 0)` instead of `if (done == 0)`?
* **Answer**: Because of **Mesa Semantics**. A woken thread does not run immediately; it enters the Ready queue. Before it runs and re-acquires the lock, another thread may modify the state. A `while` loop re-checks the condition.

### Q5: Can we remove the state variable `done` and just call `wait()` and `signal()`?
* **Answer**: **NO!** If the child finishes and signals *before* the parent calls `wait()`, the signal is lost (signals are not buffered). The parent then calls `wait()` and **hangs forever**. The state variable `done` records past events.

### Q6: Must a thread hold the lock in order to check state and call `wait()`?
* **Answer**: **YES!** Otherwise, a context switch could occur between checking `done == 0` and executing `wait()`, causing a lost wakeup.

---

## 3. Production Bounded Buffer (Producer-Consumer) Implementation

```c
#define MAX 10
int buffer[MAX];
int fill_ptr = 0, use_ptr = 0, count = 0;

pthread_cond_t  empty = PTHREAD_COND_INITIALIZER; // Signaled when space is made
pthread_cond_t  fill  = PTHREAD_COND_INITIALIZER; // Signaled when item is added
pthread_mutex_t mutex = PTHREAD_MUTEX_INITIALIZER;

void *producer(void *arg) {
    for (int i = 0; i < LOOPS; i++) {
        pthread_mutex_lock(&mutex);
        while (count == MAX)                   // 1. Wait if full (MANDATORY WHILE)
            pthread_cond_wait(&empty, &mutex);
        
        buffer[fill_ptr] = i;                  // 2. Put item
        fill_ptr = (fill_ptr + 1) % MAX;
        count++;

        pthread_cond_signal(&fill);            // 3. Wake a consumer
        pthread_mutex_unlock(&mutex);
    }
}

void *consumer(void *arg) {
    for (int i = 0; i < LOOPS; i++) {
        pthread_mutex_lock(&mutex);
        while (count == 0)                     // 1. Wait if empty (MANDATORY WHILE)
            pthread_cond_wait(&fill, &mutex);
        
        int item = buffer[use_ptr];            // 2. Get item
        use_ptr = (use_ptr + 1) % MAX;
        count--;

        pthread_cond_signal(&empty);           // 3. Wake a producer
        pthread_mutex_unlock(&mutex);
        printf("%d\n", item);
    }
}
```

---

## 4. Exam Traps & Common Fallacies

### Trap 1: The Spurious Wakeup Bug (Using `if` instead of `while`)
* Consumer $C_1$ finds buffer empty and sleeps. Producer P adds an item and signals.
* Consumer $C_1$ is moved to Ready queue. Before $C_1$ runs, Consumer $C_2$ runs, grabs the lock, consumes the item, and exits.
* $C_1$ finally runs. Because it used `if`, it proceeds to read an item from an **empty buffer** → **Assertion failure / Crash!**

### Trap 2: The Wrong Wakeup Bug (Using a Single Condition Variable)
* $C_1$ and $C_2$ are asleep on an empty buffer. P fills buffer, wakes $C_1$, and sleeps because buffer is full.
* $C_1$ consumes item and signals.
* **The Disaster**: $C_1$'s signal accidentally wakes fellow consumer $C_2$ instead of producer P!
* $C_2$ wakes up, sees buffer is empty (`count == 0`), and goes back to sleep.
* **Now $C_1$, $C_2$, and P are all asleep** → **Permanent Deadlock!**
* *Fix*: Always use **two separate condition variables** (`empty` and `fill`).

### Trap 3: When to Use Broadcast (`pthread_cond_broadcast`)
* In dynamic memory allocation (e.g., Thread A needs 100 bytes, Thread B needs 10 bytes).
* Thread C frees 50 bytes and calls `signal()`. If the OS arbitrarily wakes Thread A, Thread A cannot run (needs 100 bytes) and sleeps again, while Thread B (which could have run) stays asleep!
* *Fix*: Call **`broadcast()`** to wake ALL threads. Thread B claims memory; Thread A re-checks in its `while` loop and sleeps cleanly.