# COS40003 Master Exam Quick Index & 2-Page Cheat Sheet

> **Emergency Exam Guide**: Use this 2-page master index for instant navigation during the open-book exam.

---

## 1. Topic & Lecture Locator

| Topic / Concept | Primary Lecture File | Key Exam Items Found There |
| :--- | :--- | :--- |
| **Computing Paradigms** | `lecture-01-introduction.md` | Concurrent vs Parallel, Shared vs Distributed Memory, Cluster vs Grid vs Cloud vs Edge |
| **Processes & Context Switch** | `lecture-02-process-and-api.md` | Address Space Layout, 4-Phase Context Switch, 5 States & 7 Transitions, `fork()` $2^n$ rule, `wait()`, `exec()` |
| **CPU Scheduling I** | `lecture-03a-cpu-scheduling.md` | Formulas ($T_{\text{turnaround}}, T_{\text{response}}, T_{\text{delay}}$), 5-Job Traces (FIFO, SJF, SRTF, RR), Lottery Scheduling |
| **MLFQ Scheduling** | `lecture-03b-mlfq-scheduling.md` | The 5 Rules, 3 Execution Scenarios, Starvation (Rule 5 Boost), Anti-Gaming Accounting (Rule 4) |
| **Thread Architecture** | `lecture-04a-thread-concepts.md` | Process vs Thread, Shared vs Private State Table, Multi-stack Layout, Pthreads C API, Manager/Worker, Pipeline |
| **Java Threads & Race Conditions**| `lecture-04b-java-threads.md` | `Thread` vs `Runnable`, `start()` vs `run()`, 3-Variable Scopes (`localData`, `instanceData`, `classData`), Non-Atomic Assembly Trace |
| **Lock Fundamentals** | `lecture-05-lock-fundamentals.md` | Critical Section, Race Condition, ME, `ReentrantLock` vs `synchronized`, Constructor Trap, Happens-Before |
| **Lock Implementations** | `lecture-06-lock-implementations.md` | Hardware Primitives Matrix (TAS, CAS, Ticket, Yield, Park/Unpark), Static Var Protection, Non-Preemptive Uniprocessor Trap |
| **Condition Variables** | `lecture-07-condition-variables.md` | 6 Core Exam Q&As (Mesa vs Hoare, Lost Wakeup), Bounded Buffer (2 CVs: `empty` & `fill`), Broadcast Memory Allocator |
| **Semaphores** | `lecture-08-semaphores.md` | Dijkstra P/V Actions, Negative Invariant ($|s| = \text{waiters}$), Binary vs Ordering, Bounded Buffer Deadlock Trap & Fix, Zemaphore |
| **Concurrency Bugs & Deadlock** | `lecture-09-concurrency-bugs.md` | Atomicity & Order Violations, 4 Coffman Conditions, Deadlock Prevention Matrix, Livelock, RAG Cycle Rules |

---

## 2. Universal Formula & Value Cheat Sheet

### CPU Scheduling Metrics
* **Turnaround Time**: $T_{\text{turnaround}} = T_{\text{completion}} - T_{\text{arrival}}$
* **Response Time**: $T_{\text{response}} = T_{\text{first-run}} - T_{\text{arrival}}$
* **Delay / Waiting Time**: $T_{\text{delay}} = T_{\text{turnaround}} - T_{\text{processing}} = T_{\text{start}} - T_{\text{arrival}}$ *(if non-preemptive)*
* **Lottery Winning Probability**: $P(\text{winning}) = \frac{\text{Tickets Owned}}{\text{Total System Tickets}}$

### Semaphore Initial Value Quick-Lookup

| Semaphore Variable | Initial Value | Purpose / Meaning |
| :--- | :---: | :--- |
| **Binary Mutex (`mutex`)** | **`1`** | Mutual exclusion (simulates lock). 1 → 0 (locked), 0 → -1 (waiter sleeps). |
| **Ordering Semaphore (`s`)** | **`0`** | Enforces sequencing (A → B). Waiter decrements to -1; Signaler increments to 0. |
| **Buffer Empty Slots (`empty`)** | **`MAX`** | Tracks available free slots in bounded buffer. Producer decrements; consumer increments. |
| **Buffer Filled Slots (`full`)** | **`0`** | Tracks ready items in bounded buffer. Consumer decrements; producer increments. |

---

## 3. High-Frequency Exam Traps & "Golden Rules"

1. **`fork()` Return Values**: Returns **`0`** in child, **`> 0` (child PID)** in parent, **`< 0`** on error.
    * *Formula*: n consecutive `fork()` calls create **$2^n$ active processes**.
2. **Java `start()` vs `run()`**: `t.start()` creates OS thread. Calling `t.run()` executes synchronously on **caller's thread**.
3. **Non-Atomic Operations**: `count++` requires **3 assembly instructions** (`LOAD`, `ADD`, `STORE`). Without locks, concurrent threads cause a **Lost Update**.
4. **Variable Scopes in Java**:
    * `localData` (Stack) → **Thread-Safe** (never shared).
    * `instanceData` (Heap) → **Unsafe** if threads share object instance; Safe if instances are separate.
    * `classData` (`static`) → **Unsafe across ALL instances**; must synchronize on `ClassName.class` or static lock.
5. **Constructor Synchronization**: Can constructors be synchronized? **NO** (syntax error; creating thread has sole access).
6. **Condition Variables Golden Rule**: **Always check condition variables in a `while` loop, NEVER `if`** (Mesa semantics allow state changes before woken thread runs).
7. **Bounded Buffer Lock Order Trap**:
    * ✘ **DEADLOCK**: `sem_wait(&mutex); sem_wait(&empty);` (Sleeps holding mutex; consumer can't enter).
    * ✔ **CORRECT**: `sem_wait(&empty); sem_wait(&mutex);` (Always acquire counting semaphore **before** mutex).
8. **Resource Allocation Graph (RAG) Cycle Rules**:
    * **No Cycle** ⇒ **No Deadlock**.
    * **Cycle + 1 Instance per Resource Type** ⇒ **Definite Deadlock**.
    * **Cycle + Multiple Instances per Resource Type** ⇒ **Possibility of Deadlock** (not guaranteed; unblocked thread can break cycle).
9. **Deadlock vs. Livelock**:
    * *Deadlock*: Threads blocked/asleep, zero CPU used, no progress.
    * *Livelock*: Threads actively running, CPU at 100%, but repeatedly failing and retrying in lockstep. Fix: randomized backoff delay.
10. **4 Coffman Conditions**: Mutual Exclusion, Hold-and-Wait, No Preemption, Circular Wait. **Breaking ANY ONE prevents deadlock**.