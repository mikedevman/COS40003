# [LEC 08] Semaphores | COS40003 Exam Reference

> **Quick Summary**:
>
> * **Semaphore**: Integer counter with atomic `sem_wait()` (decrement, sleep if <0) and `sem_post()` (increment, wake if ≤ 0).
> * **Negative Invariant**: When $s < 0$, $|s|$ equals the **exact count of blocked waiting threads**.
> * **Bounded Buffer Rule**: **Acquire counting semaphores (`empty`/`full`) BEFORE the mutex lock** to prevent deadlock!

---

## 1. Quick Reference: Core Definitions & Invariants

### Dijkstra's Semaphore Operations
```c
#include <semaphore.h>
sem_t s;
sem_init(&s, 0, initial_value); // 0 = Shared between threads of same process
```

| Operation | Standard POSIX | Java API | Internal Atomic Logic |
| :--- | :--- | :--- | :--- |
| **Wait** (P, Down) | `sem_wait(&s)` | `sem.acquire()` | Decrement count: `s->value--`. If `s->value < 0`, thread puts itself to sleep. |
| **Post** (V, Up) | `sem_post(&s)` | `sem.release()` | Increment count: `s->value++`. If `s->value <= 0`, wakes one waiting thread. |

> [!IMPORTANT]
> **The Negative Value Invariant**:
> If the semaphore counter value is **negative** ($s < 0$), its absolute value $|s|$ represents the **exact number of threads currently sleeping** on that semaphore.

### Semaphore Initial Value Quick-Lookup Table

| Usage Pattern | Initial Value | Purpose / Meaning |
| :--- | :---: | :--- |
| **Binary Semaphore (Lock)** | **`1`** | Mutual exclusion. Value oscillates between 1 (free) and 0 (held) or -1 (contended). |
| **Ordering Semaphore (Join)** | **`0`** | Sequencing (A → B). Waiter drops value to -1 and sleeps; Signaler increments to 0 and wakes. |
| **Bounded Buffer `empty`** | **`MAX`** | Counts available empty slots in the buffer. |
| **Bounded Buffer `full`** | **`0`** | Counts ready, filled data items in the buffer. |

---

## 2. Core Usage Modes: Binary vs. Ordering

### 1. Binary Semaphore (Simulating Locks)
```c
sem_t mutex;
sem_init(&mutex, 0, 1); // 1 = Initially free

sem_wait(&mutex); // 1 -> 0 (enters critical section)
balance++;        // Critical Section
sem_post(&mutex); // 0 -> 1 (releases lock)
```
* **Difference from Locks**: Semaphores allow **permission transfer**—Thread A can call `wait()`, and a completely different Thread B can call `post()`. Locks enforce strict single-thread ownership.

### 2. Ordering Semaphore (Parent-Child Join)
```c
sem_t s;
sem_init(&s, 0, 0); // 0 = Initially blocked

void *child(void *arg) {
    printf("Child finished\n");
    sem_post(&s); // Signal done (Increments: -1 -> 0 wakes parent, or 0 -> 1)
    return NULL;
}

int main() {
    pthread_t c;
    pthread_create(&c, NULL, child, NULL);
    sem_wait(&s); // Wait for child (Decrements: 0 -> -1 sleeps, or 1 -> 0 proceeds)
    printf("Parent continues\n");
    return 0;
}
```

---

## 3. Production Bounded Buffer & Zemaphore Implementation

### Correct Bounded Buffer Implementation
```c
sem_t empty; // Init = MAX
sem_t full;  // Init = 0
sem_t mutex; // Init = 1

void *producer(void *arg) {
    for (int i = 0; i < LOOPS; i++) {
        sem_wait(&empty); // 1. Wait for space (Sleeps WITHOUT holding mutex!)
        sem_wait(&mutex); // 2. Lock critical section
        put(i);
        sem_post(&mutex); // 3. Unlock critical section
        sem_post(&full);  // 4. Signal ready item
    }
}

void *consumer(void *arg) {
    for (int i = 0; i < LOOPS; i++) {
        sem_wait(&full);  // 1. Wait for item (Sleeps WITHOUT holding mutex!)
        sem_wait(&mutex); // 2. Lock critical section
        int tmp = get();
        sem_post(&mutex); // 3. Unlock critical section
        sem_post(&empty); // 4. Signal available space
    }
}
```

### The "Zemaphore" Pattern (Semaphore Built from Mutex + CV)
```c
typedef struct {
    int value;
    pthread_cond_t  cond;
    pthread_mutex_t lock;
} Zem_t;

void Zem_init(Zem_t *s, int value) {
    s->value = value;
    pthread_cond_init(&s->cond, NULL);
    pthread_mutex_init(&s->lock, NULL);
}

void Zem_wait(Zem_t *s) {
    pthread_mutex_lock(&s->lock);
    while (s->value <= 0)
        pthread_cond_wait(&s->cond, &s->lock);
    s->value--;
    pthread_mutex_unlock(&s->lock);
}

void Zem_post(Zem_t *s) {
    pthread_mutex_lock(&s->lock);
    s->value++;
    pthread_cond_signal(&s->cond);
    pthread_mutex_unlock(&s->lock);
}
```

### Java Semaphore API (Strong vs. Weak)
```java
import java.util.concurrent.Semaphore;

// Weak Semaphore: Non-deterministic wake order (faster throughput)
Semaphore weakSem = new Semaphore(5);

// Strong Semaphore: Strict FIFO queue (guarantees fairness, no starvation)
Semaphore strongSem = new Semaphore(5, true);

strongSem.acquire(); // P / Wait
try {
    // Critical Section
} finally {
    strongSem.release(); // V / Post
}
```

---

## 4. Exam Traps & Deadlock Scenarios

### ✘ The Deadlock Trap: Mutex Acquired Before Counting Semaphore
```c
// BROKEN Consumer:
sem_wait(&mutex); // 1. Grabs mutex FIRST
sem_wait(&full);  // 2. Buffer empty -> consumer sleeps WHILE HOLDING MUTEX!
get();
sem_post(&mutex);
sem_post(&empty);

// BROKEN Producer:
sem_wait(&mutex); // 3. Producer attempts to add data -> BLOCKS on held mutex!
sem_wait(&empty);
put();
sem_post(&mutex);
sem_post(&full);
```
* **Why it Deadlocks**: Consumer sleeps waiting for Producer to add data; Producer sleeps waiting for Consumer to release `mutex` → **Permanent Deadlock**.
* *Fix*: Always call `sem_wait(&empty)` or `sem_wait(&full)` **BEFORE** `sem_wait(&mutex)`.

### Why `MAX = 10` Fails Without a Mutex
* If MAX > 1 and multiple producers/consumers run without a mutex, multiple threads execute `put()` or `get()` concurrently.
* Two threads write to the same `buffer[fill]` index or corrupt `fill = (fill + 1) % MAX`, causing lost updates. Mutual exclusion is mandatory when buffer size > 1.