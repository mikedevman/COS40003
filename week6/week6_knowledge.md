# Lecture 6 — Lock (II)

> **Course**: COS40003 Concurrent Programming  
> **Topic**: Lock (II) — Review of Lock and How Lock is Implemented  

---

## Outline
1. [Review of Lock](#review-of-lock)
   - [Review basic idea of Lock](#review-basic-idea-of-lock)
   - [Review lock struct](#review-lock-struct)
   - [Review C Implementation of Lock](#review-c-implementation-of-lock)
   - [Review Java Implementation of Lock](#review-java-implementation-of-lock)
     - [Using ReentrantLock](#using-reentrantlock)
     - [Using Synchronized methods](#using-synchronized-methods)
     - [Using Synchronized statements](#using-synchronized-statements)
   - [Discuss when to use which lock](#discuss-when-to-use-which-lock)
     - [When to use intrinsic lock vs. object's lock](#when-to-use-intrinsic-lock-vs-objects-lock)
     - [How to protect static variables](#how-to-protect-static-variables)
2. [How lock is implemented](#how-lock-is-implemented)
   - [To build a lock (Criteria for a good lock)](#to-build-a-lock-criteria-for-a-good-lock)
   - [Controlling interrupts](#controlling-interrupts)
   - [Loads/Stores](#loadsstores)
   - [Test-and-Set](#test-and-set)
   - [Compare-and-Swap](#compare-and-swap)
   - [Fetch-and-Add](#fetch-and-add)
   - [Yield()](#yield)
   - [Using queues](#using-queues)

---

## Review of Lock

### Review basic idea of Lock

A lock provides mutual exclusion around a critical section: only one thread can hold the lock and execute the protected code at any time.

```mermaid
flowchart LR
    A["Thread approaches Critical Section"] --> B{"Is Lock Free?"}
    B -- Yes --> C["Acquire Lock (State: SET)"]
    C --> D["Execute Critical Section"]
    D --> E["Release Lock (State: FREE)"]
    B -- No --> F["Wait / Block / Spin"]
    F --> B
```

A lock is represented by a lock variable (often a `struct`) associated with fields and methods:

```c
1 lock_t mutex;           // lock_t: lock type, a struct; mutex: lock variable
2 lock(&mutex);           // lock: acquire lock method
3 balance = balance + 1;  // critical section
4 unlock(&mutex);         // unlock: release lock method
```

- When the lock is **Free**, the first thread to call `lock(&mutex)` acquires it and enters the critical section.
- While the lock is held, any other threads calling `lock(&mutex)` are blocked or wait.
- When the holder finishes, it calls `unlock(&mutex)`, returning the lock to **Free** so another thread can proceed.

---

### Review lock struct

The lock data structure (`lock_t`) stores the runtime state required to govern access and manage waiting threads:

```c
lock_t mutex;
```

#### Information stored in Lock struct `lock_t`:
1. **Lock State**: Indicates whether the lock is currently available (`0 = FREE`) or held (`1 = HELD / SET`).
2. **Current Holder**: Tracks **which thread holds the lock** (thread identifier `tid`).
3. **Wait Queue**: A queue data structure for **ordering lock acquisition in the future** when threads contend.
4. **Guard/Synchronization Primitives**: Internal control bits used by OS-level routines to synchronize queue manipulation.

```
┌───────────────────────────────────────────────────┐
│               lock_t Data Structure               │
├───────────────────────────────────────────────────┤
│  flag      : int (0 = available, 1 = held)        │
│  holder    : thread_t (ID of thread holding lock) │
│  wait_q    : queue_t (threads waiting for lock)   │
│  guard     : int (internal spinlock for queue)    │
└───────────────────────────────────────────────────┘
```

---

### Review C Implementation of Lock

In C, the POSIX Threads library (`pthread.h`) provides mutual exclusion via `pthread_mutex_t`:

```c
#include <pthread.h>

// 1. Initialize mutex lock
pthread_mutex_t lock = PTHREAD_MUTEX_INITIALIZER;

// In thread execution:
pthread_mutex_lock(&lock);    // 2. Acquire lock

balance = balance + 1;        // 3. Critical section

pthread_mutex_unlock(&lock);  // 4. Release lock
```

- `pthread_mutex_lock(&lock)`: Blocks until the lock becomes available, then atomically acquires it.
- `pthread_mutex_unlock(&lock)`: Releases the lock, waking waiting threads.

---

### Review Java Implementation of Lock

Java provides two primary synchronization paradigms:
1. **Using Lock object** (`java.util.concurrent.locks.Lock` interface / `ReentrantLock` class).
2. **Using "Synchronized" keyword**:
   - Synchronized methods
   - Synchronized statements (blocks)

---

#### Using ReentrantLock

`ReentrantLock` is an explicit lock class implementing the `Lock` interface. Because explicit locks are not automatically released when scope exits, the `try ... finally` idiom is **mandatory**:

```java
import java.util.concurrent.locks.ReentrantLock;

public class MyClass {
    private int shared_variable;
    private ReentrantLock lock = new ReentrantLock(); 
    // ReentrantLock class implements Lock interface

    public void myFunction() {
        lock.lock();           // Acquire lock
        try {
            shared_variable++; // Critical section
        } finally {
            lock.unlock();     // Always release lock in finally!
        }
    }
}
```

> [!IMPORTANT] Always Release in `finally`
> Placing `lock.unlock()` in the `finally` block guarantees that the lock is released even if an unhandled runtime exception occurs within the critical section.

---

#### Using Synchronized methods

The `synchronized` keyword uses Java's built-in **intrinsic lock** (monitor lock) associated with every object instance:

```java
public synchronized void MyFunction() {
    // critical section
}
```

```
Thread arrives ──► [LOCK "this"] ──► Critical Section ──► [UNLOCK "this"] ──► Done
```

- When a thread invokes a synchronized instance method, it automatically acquires the intrinsic lock for that instance (`this`).
- When the method finishes (normally or via exception), the lock is automatically released.
- Other threads attempting to invoke any synchronized method on the **same instance** will block.

---

#### Using Synchronized statements

Synchronized statements (blocks) allow fine-grained synchronization restricted only to the critical operations:

```java
public void addName(String name) {
    // Other non-critical work goes here (runs concurrently)

    synchronized(this) {
        lastName = name;
        nameCount++;       // Critical section protected by "this" lock
    }

    // Other non-critical work goes here (runs concurrently)
}
```

You can also synchronize on any explicit shared object:

```java
synchronized(shared_object) {
    // critical section protected by "shared_object" lock
}
```

```
synchronized(shared_object) ──► [LOCK "shared_object"] ──► Critical Section ──► [UNLOCK "shared_object"]
```

> [!NOTE] Equivalence
> A synchronized method `public synchronized void MyFunction() { ... }` is strictly equivalent to `public void MyFunction() { synchronized(this) { ... } }`.

---

### Discuss when to use which lock

#### When to use intrinsic lock vs. object's lock

| Scenario | Recommended Approach | Reason |
|---|---|---|
| **One critical section in one instance** | `synchronized(this)` | Simple; protecting the single critical state of the instance. |
| **More than one independent critical section** | `synchronized(object1)`<br>`synchronized(object2)` | Enables concurrent execution on disjoint variables; avoids unnecessary contention. |

```
Coarse-Grained (One big lock):          Fine-Grained (Independent object locks):
┌──────────────────────────────┐        ┌──────────────┐  ┌──────────────┐
│       synchronized(this)     │        │    lock1     │  │    lock2     │
│  ┌────────────┬────────────┐ │        │  ┌────────┐  │  │  ┌────────┐  │
│  │     c1     │     c2     │ │        │  │   c1   │  │  │  │   c2   │  │
│  └────────────┴────────────┘ │        │  └────────┘  │  │  └────────┘  │
└──────────────────────────────┘        └──────────────┘  └──────────────┘
 (Blocks all, even if updating c1 vs c2)   (Thread 1 modifies c1, Thread 2 modifies c2 concurrently!)
```

#### Example: Fine-Grained Locking with `MsLunch`

```java
public class MsLunch {
    private long c1 = 0;
    private long c2 = 0;
    
    // Dedicated objects providing independent intrinsic locks
    private Object lock1 = new Object();
    private Object lock2 = new Object();

    public void inc1() {
        synchronized(lock1) {
            c1++;
        }
    }

    public void inc2() {
        synchronized(lock2) {
            c2++;
        }
    }
}
```

> [!TIP] Guideline
> Instead of one big lock that is used at any time in any critical section, protect different data and data structures with **different locks** to maximize concurrency.

---

#### How to protect static variables

A `static` variable belongs to the **class itself**, not to any specific object instance.

```mermaid
flowchart TD
    subgraph MultiInstanceTrap["The Multi-Instance Trap"]
        Inst1["instance (Object 1 Intrinsic Lock)"]
        Inst2["instance2 (Object 2 Intrinsic Lock)"]
        Stat["static int classData = 0 (Shared across JVM)"]
        
        T1["Thread t1: synchronized(this)"] -->|Locks| Inst1
        T2["Thread t2: synchronized(this)"] -->|Locks| Inst2
        
        T1 -->|Updates concurrently!| Stat
        T2 -->|Updates concurrently!| Stat
    end
```

#### The Problem
Recall `IncrementTest`:
```java
public class IncrementTest implements Runnable {
    static int classData = 0; // is shared between all instances of this class
    int instanceData = 0;
    ...
}
```
If we instantiate two separate instances:
```java
IncrementTest instance = new IncrementTest();
IncrementTest instance2 = new IncrementTest();
Thread t1 = new Thread(instance);
Thread t2 = new Thread(instance2);
```
- `t1` synchronizes on `instance`'s intrinsic lock.
- `t2` synchronizes on `instance2`'s intrinsic lock.
- **Using the intrinsic lock of the instance does NOT guard mutually exclusive accesses to a static variable!** Both threads execute the critical section simultaneously, corrupting `classData`.

#### Solutions

##### Method 1: Synchronize on the Class Object
```java
// Method 1: Class-level intrinsic lock
synchronized (IncrementTest.class) {
    classData++;
}
```

##### Method 2: Use a Static ReentrantLock
```java
// Method 2: Static ReentrantLock shared across all instances
static ReentrantLock data_lock = new ReentrantLock();

data_lock.lock();
try {
    classData++;
} finally {
    data_lock.unlock();
}
```

---

## How lock is implemented

> **Requirement**: Be able to read and understand the C code. Not required to write.

```
Who will get lock next?
             Thread B       Thread C
                 \            /
                  \  Lock    / Lock
                   ▼        ▼
Thread A ────────► ( Locked Boundary ) ◄──────── Thread D
                           │
                           ▼
                    [ FREE LOCK ]
```

---

### To build a lock (Criteria for a good lock)

Building an effective lock requires coordination between:
- **Hardware Support**: Atomic CPU instructions (e.g., Test-and-Set, Compare-and-Swap, Fetch-and-Add).
- **Operating System Support**: Kernel primitives for thread state scheduling and queues (e.g., `yield()`, `park()`, `unpark()`).

```mermaid
flowchart TD
    Crit["Good Lock Criteria"]
    Crit --> C1["1. Mutual Exclusion<br>Preventing multiple threads from entering a critical section"]
    Crit --> C2["2. Fairness<br>Each thread contending gets a fair shot once free (never starve)"]
    Crit --> C3["3. Performance<br>Low time overhead added by using the lock"]
```

1. **Mutual Exclusion**: Does it prevent multiple threads from concurrently executing in the critical section?
2. **Fairness**: Does each thread contending for the lock get a fair shot at acquiring it once it is free (i.e., **never starve**)?
3. **Performance**: Does the lock introduce low time overhead across uncontended, single-CPU contended, and multi-core contended workloads?

---

### Controlling interrupts

In early single-processor systems, mutual exclusion was attempted by turning off hardware interrupts upon entering `lock()`:

```c
void lock() {
    DisableInterrupts();
}

void unlock() {
    EnableInterrupts();
}
```

#### Why Controlling Interrupts Is a Bad Implementation:

```mermaid
flowchart TD
    BAD["Controlling Interrupts (Disabling Interrupts)"]
    BAD --> B1["1. Requires too much trust in applications<br>Greedy monopolization or malicious infinite loop freezes OS"]
    BAD --> B2["2. Does not work on multiprocessors<br>Interrupts disabled on CPU 1 do not stop threads on CPU 2"]
    BAD --> B3["3. Serious system problems from lost interrupts<br>Missed disk I/O completions, missed timer ticks"]
    BAD --> B4["4. Inefficient<br>Executing interrupt masking instructions is slow"]
```

1. **Requires too much trust in applications**:
   - A greedy program could call `lock()` at the beginning of execution and monopolize the processor.
   - Worse, a malicious or buggy program could call `lock()` and enter an endless loop, freezing the entire machine.
2. **Does not work on multiprocessors**:
   - It does not matter whether interrupts are disabled on the current processor; threads running on other processors can still access the critical section.
3. **Turning off interrupts for extended periods leads to serious systems problems**:
   - E.g., if the CPU misses the signal that a disk device has finished a read request, how will the OS know to wake the process waiting for the read?
4. **This approach can be inefficient** (least important):
   - Masking and unmasking CPU interrupt lines involves slow hardware register operations.

> [!NOTE] Valid Kernel-Level Context
> Turning off interrupts is **only used in limited contexts inside the operating system itself** (e.g., interrupt masking to guarantee atomicity when updating internal kernel data structures or preventing re-entrant interrupt handlers). This is safe because the OS trusts its own code.

---

### Loads/Stores

A software-only attempt using a simple integer variable (`flag`) to indicate possession of a lock (`0 = available`, `1 = held`):

```c
1 typedef struct __lock_t { int flag; } lock_t;
2
3 void init(lock_t *mutex) {
4     // 0 -> lock is available, 1 -> held
5     mutex->flag = 0;
6 }
7
8 void lock(lock_t *mutex) {
9     while (mutex->flag == 1); // TEST the flag
10    // spin-wait (do nothing)
11    mutex->flag = 1;          // now SET it!
12 }
13
14 void unlock(lock_t *mutex) {
15    mutex->flag = 0;
16 }
```

#### Why It Fails:

##### Problem 1: Incorrect — No Mutual Exclusion
The **test** (line 9: `flag == 1`) and the **set** (line 11: `flag = 1`) are not atomic! A context switch can occur right between testing and setting:

```mermaid
sequenceDiagram
    participant T1 as Thread 1
    participant Mem as Memory (flag = 0)
    participant T2 as Thread 2

    T1->>Mem: call lock(): while (flag == 1) -> 0 (test passes)
    rect rgb(255, 235, 235)
    Note over T1,T2: Context switch: interrupt switches to Thread 2!
    end
    T2->>Mem: call lock(): while (flag == 1) -> 0 (test passes)
    T2->>Mem: flag = 1 (Thread 2 acquires lock)
    rect rgb(255, 235, 235)
    Note over T1,T2: Context switch: interrupt switches to Thread 1!
    end
    T1->>Mem: flag = 1 (too!)
    Note over T1,T2: VIOLATION: Both Thread 1 and Thread 2 enter critical section!
```

| Step | Thread 1 | Thread 2 | `flag` Value | Concurrency Result |
|:---:|---|---|:---:|---|
| 1 | `call lock()` | — | 0 | Thread 1 begins |
| 2 | `while (flag == 1)` evaluates to `false` | — | 0 | Exits while loop |
| — | *(Interrupt: switch to Thread 2)* | — | 0 | Thread 1 paused before setting flag! |
| 3 | — | `call lock()` | 0 | Thread 2 begins |
| 4 | — | `while (flag == 1)` evaluates to `false` | 0 | Exits while loop |
| 5 | — | `flag = 1;` | **1** | **Thread 2 enters critical section** |
| — | — | *(Interrupt: switch to Thread 1)* | 1 | Thread 2 paused |
| 6 | `flag = 1; // set flag to 1 (too!)` | — | **1** | **Thread 1 enters critical section** |

##### Problem 2: The Performance Problem
- Contending threads endlessly check `flag` in a loop, a technique called **spin-waiting**.
- Spin-waiting wastes CPU cycles waiting for another thread to release the lock. This waste is **exceptionally high on a uniprocessor**, burning entire time slices doing zero useful work.

---

### Test-and-Set

To make the test and set operation indivisible, hardware designers created the **atomic Test-and-Set instruction** (also known as *Atomic Exchange*).

#### Hardware Support (Atomic Instruction)
The CPU guarantees that `TestAndSet` executes as an indivisible step:

```c
1 int TestAndSet(int *old_ptr, int new) {
2     int old = *old_ptr; // fetch old value at old_ptr
3     *old_ptr = new;     // store 'new' into old_ptr
4     return old;         // return the old value
5 }
```

> [!NOTE] Why It Is Called "Test-and-Set"
> It enables you to **"test" the old value** (which is returned) while simultaneously **"setting" the memory location to a new value**.

#### Building Working Spin Locks with `TestAndSet`

```c
1 typedef struct __lock_t {
2     int flag;
3 } lock_t;
4
5 void init(lock_t *lock) {
6     // 0 indicates that lock is available, 1 that it is held
7     lock->flag = 0;
8 }
9
10 void lock(lock_t *lock) {
11    while (TestAndSet(&lock->flag, 1) == 1)
12        ; // spin-wait (do nothing)
13 }
14
15 void unlock(lock_t *lock) {
16    lock->flag = 0;
17 }
```

```
Comparison:
Loads/Stores (Broken):                      Test-and-Set (Working):
while (mutex->flag == 1); // non-atomic     while (TestAndSet(&lock->flag, 1) == 1)
mutex->flag = 1;                            ; // atomic test-and-set!
```

#### How Mutual Exclusion Is Guaranteed
- If `lock->flag` is `0` (free):
  - `TestAndSet` sets `flag = 1` and returns `0`.
  - The loop condition `(0 == 1)` evaluates to `false`.
  - The calling thread **acquires the lock immediately**.
- If `lock->flag` is already `1` (held):
  - `TestAndSet` overwrites `1` with `1` and returns `1`.
  - The loop condition `(1 == 1)` evaluates to `true`.
  - The thread spins in the loop until `unlock()` sets `flag = 0`.

> [!IMPORTANT] Non-Preemptive Uniprocessor Limitation
> Can a spinlock work on a **non-preemptive processor**?
> **Answer: NO!** The spinning thread will loop forever. Because it never voluntarily yields and the OS cannot preempt it, the thread holding the lock will never be scheduled to release it.

#### Evaluating Test-And-Set Spin Locks
- **Correctness**: ✅ **Yes**. Guarantees mutual exclusion.
- **Fairness**: ❌ **No fairness guarantee**. A thread can spin indefinitely while other threads repeatedly acquire the lock (starvation is possible).
- **Performance**:
  - *Single processor*: ❌ **Bad**. If there are $N-1$ contending threads, each thread will spin for the duration of a full time slice before giving up the CPU, wasting CPU cycles.
  - *Multiple processor*: ✅ **All right**. Spinlocks work reasonably well if the number of threads roughly equals the number of CPUs. While Thread A runs on CPU 1, Thread B spins on CPU 2. Assuming the critical section is short, the lock becomes available quickly, avoiding the overhead of an OS context switch.

---

### Compare-and-Swap

Another hardware instruction used to build locks is **Compare-and-Swap** (on x86: `cmpxchg` / Compare-and-Exchange).

#### Hardware Support (Atomic Instruction)

```c
1 int CompareAndSwap(int *ptr, int expected, int new) {
2     int actual = *ptr;
3     if (actual == expected)
4         *ptr = new;
5     return actual;
6 }
```

#### Comparing the Two Hardware Primitives

```c
// Test-and-Set
int TestAndSet(int *old_ptr, int new) {
    int old = *old_ptr; 
    *old_ptr = new;
    return old; 
}

// Compare-and-Swap
int CompareAndSwap(int *ptr, int expected, int new) {
    int actual = *ptr;
    if (actual == expected)
        *ptr = new;
    return actual;
}
```

#### Building Working Spin Locks with `CompareAndSwap`

```c
1 void lock(lock_t *lock) {
2     while (CompareAndSwap(&lock->flag, 0, 1) == 1)
3         ; // spin
4 }
```

- If `flag == 0` (expected): sets `flag = 1` and returns `actual = 0`. The loop `(0 == 1)` terminates, acquiring the lock.
- If `flag == 1`: does not write, returns `actual = 1`. The loop `(1 == 1)` continues spinning.

> [!TIP] Why Compare-and-Swap Is More Powerful
> Compare-and-swap is a **more powerful instruction than test-and-set**. Beyond spinlocks, it allows checking whether a shared variable has changed before applying an update, enabling **lock-free and wait-free concurrent data structures** and optimistic atomic operations.

---

### Fetch-and-Add

To solve the fairness problem, hardware provides the atomic **Fetch-and-Add** instruction.

#### Hardware Support (Atomic Instruction)

```c
1 int FetchAndAdd(int *ptr) {
2     int old = *ptr;
3     *ptr = old + 1;
4     return old;
5 }
```

#### Building Working Spin Ticket Locks with `FetchAndAdd`
Instead of a single value, this solution uses a **ticket** and **turn** variable in combination:

```c
1 typedef struct __lock_t {
2     int ticket;
3     int turn;
4 } lock_t;
5
6 void lock_init(lock_t *lock) {
7     lock->ticket = 0;
8     lock->turn = 0;
9 }
10
11 void lock(lock_t *lock) {
12    int myturn = FetchAndAdd(&lock->ticket);
13    while (lock->turn != myturn)
14        ; // spin
15 }
16
17 void unlock(lock_t *lock) {
18    lock->turn = lock->turn + 1;
19 }
```

```
Ticket Lock Mechanism:
Global ticket counter ──► FetchAndAdd generates unique sequential myturn
                          Thread spins until: lock->turn == myturn
Holder finishes      ──► lock->turn = lock->turn + 1 (calls the next ticket!)
```

#### Evaluating Fetch-And-Add Ticket Locks
- **Correctness**: ✅ **Yes**. Mutual exclusion is guaranteed.
- **Fairness**: ✅ **Yes!** Every thread receives a unique increasing ticket. Progress is guaranteed for all threads in strict **First-Come, First-Served (FIFO)** order. **No thread starves**.
- **Performance**: ❌ **Still bad on single processor**. Contending threads still burn CPU cycles spinning while waiting for their turn.

---

### Yield()

#### Too Much Spinning: What Now?
Hardware support provides working locks and fairness (ticket lock), but spinning remains inefficient:
- **The Problem**: What to do when a context switch occurs in a critical section, and other threads start to spin endlessly, waiting for the interrupted (lock-holding) thread to run again?

#### A Simple Approach: "Just Yield, Baby"
Use an operating system primitive: `yield()`.

```
                    ┌─────────────────────────┐
                    │      Running State      │
                    └─────────────────────────┘
                       │                     ▲
            yield()    │                     │  Scheduler
           system call │                     │  dispatches
                       ▼                     │
                    ┌─────────────────────────┐
                    │       Ready State       │
                    └─────────────────────────┘
```

- A thread can be in one of three states: **Running**, **Ready**, or **Blocked**.
- `yield()` is a system call that moves the caller from the **running state** to the **ready state**, essentially **descheduling itself** and promoting another thread to running.

#### Implementation Code

```c
1 void init() {
2     flag = 0;
3 }
4
5 void lock() {
6     while (TestAndSet(&flag, 1) == 1)
7         yield(); // give up the CPU
8 }
9
10 void unlock() {
11    flag = 0;
12 }
```

#### Still a Problem with `yield()`:
- Consider 100 threads contending for a lock repeatedly:
  - If one thread acquires the lock and is preempted before releasing it, the other 99 will each call `lock()`, find the lock held, and call `yield()`.
  - Under a Round-Robin scheduler, each of the 99 threads will execute this **run-and-yield pattern** before the lock-holding thread gets to run again.
  - While better than spinning for 99 full time slices, the **cost of 99 context switches** is substantial and causes significant waste.
  - Starvation also remains possible (threads can continually yield while others re-acquire the lock).

---

### Using queues

To eliminate spin and context-switch waste, threads should **sleep instead of spinning**.

#### Core Requirements:
1. Control over which thread next gets to acquire the lock after the holder releases it.
2. **OS support**:
   - `park()`: Puts the calling thread to sleep (moves it to **Blocked** state).
   - `unpark(threadID)`: Wakes a particular thread designated by `threadID` (moves it to **Ready** state).
3. **A queue** to keep track of which threads are waiting to acquire the lock.

```mermaid
sequenceDiagram
    participant T1 as Thread 1 (Holder)
    participant Q as Wait Queue
    participant T2 as Thread 2 (Contender)
    participant OS as Kernel

    T2->>T2: lock() -> finds lock held
    T2->>Q: Enqueue self (T2 ID)
    T2->>OS: park()
    Note over T2,OS: Thread 2 sleeps (Blocked) — zero CPU wasted!
    T1->>T1: unlock() -> critical section finished
    T1->>Q: Dequeue waiting thread (T2 ID)
    T1->>OS: unpark(T2)
    Note over T2,OS: Thread 2 wakes up (Ready -> Running) and holds lock
```

#### Implementation Code with Queues (from OSTEP Chapter 28)

To prevent race conditions when updating the queue, an internal `guard` spinlock is used:

```c
typedef struct __lock_t {
    int flag;       // 0 = lock is free, 1 = lock is held
    int guard;      // 0 = guard free, 1 = guard held (protects queue)
    queue_t *q;     // queue of waiting thread IDs
} lock_t;

void lock_init(lock_t *m) {
    m->flag = 0;
    m->guard = 0;
    queue_init(m->q);
}

void lock(lock_t *m) {
    while (TestAndSet(&m->guard, 1) == 1)
        ; // acquire guard lock by spinning briefly

    if (m->flag == 0) {
        m->flag = 1;     // acquire main lock
        m->guard = 0;    // release guard
    } else {
        queue_add(m->q, gettid()); // add self to queue
        m->guard = 0;    // release guard
        park();          // sleep until unparked!
    }
}

void unlock(lock_t *m) {
    while (TestAndSet(&m->guard, 1) == 1)
        ; // acquire guard lock

    if (queue_empty(m->q)) {
        m->flag = 0;     // no waiting threads; release lock
    } else {
        unpark(queue_remove(m->q)); // pass lock directly to next thread!
    }
    m->guard = 0;        // release guard
}
```

> [!NOTE] The Guard Spinlock
> The `guard` spinlock is held only for a tiny number of instructions (enqueueing/dequeueing a thread ID), not across the user critical section. Contention on `guard` is negligible.

#### The Wakeup Race Condition (Lost Wakeup)
A subtle race condition exists in the queue implementation:
- If Thread A releases `guard` and is about to call `park()`, a context switch occurs to Thread B.
- Thread B calls `unlock()`, dequeues Thread A, and calls `unpark(A)`.
- When Thread A runs again, it executes `park()` and goes to sleep **forever**, because the `unpark()` happened before `park()`.

#### Real-World OS Solutions:
- **Solaris `setpark()`**: Informs the kernel of an imminent `park()`. If an `unpark()` arrives first, the subsequent `park()` returns immediately instead of sleeping.
- **Linux `futex` (Fast Userspace Mutex)**:
  - `futex_wait(addr, val)`: Puts the thread to sleep **only if** the value at `addr` equals `val`. If another thread changed `addr` in between, it aborts sleeping, eliminating the lost wakeup race.
  - `futex_wake(addr, num)`: Wakes `num` waiting threads.

---

#concurrent-programming #locks #test-and-set #compare-and-swap #fetch-and-add #ticket-lock #yield #park-unpark #queue-locks #week6
