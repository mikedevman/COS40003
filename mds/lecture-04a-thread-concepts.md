# [LEC 04a] Thread Concepts & Architecture | COS40003 Exam Reference

> **Quick Summary**:
>
> * **Process**: Basic unit of **resource allocation** (isolated address space).
> * **Thread**: Basic unit of **CPU scheduling** (shared address space, private CPU context + stack).
> * **Context Switch**: Thread switch is much cheaper than process switch (no TLB flush or page table reload).

---

## 1. Quick Reference: Shared vs. Private Thread State

```
  Multi-Threaded Process Address Space
  ┌───────────────────────────────────┐
  │          Stack (Thread 1)         │  (Private local variables, call frames)
  ├───────────────────────────────────┤
  │                 ↓                 │
  │          Stack (Thread 2)         │  (Private local variables, call frames)
  ├───────────────────────────────────┤
  │                 ↓                 │
  │          Stack (Thread 3)         │  (Private local variables, call frames)
  ├───────────────────────────────────┤
  │            Free Space             │
  ├───────────────────────────────────┤
  │               Heap                │  (SHARED across all threads: malloc/new)
  ├───────────────────────────────────┤
  │       Static / Global Data        │  (SHARED across all threads: global vars)
  ├───────────────────────────────────┤
  │            Code (Text)            │  (SHARED across all threads: instructions)
  └───────────────────────────────────┘
```

| State Category | Components | Shared or Private? |
| :--- | :--- | :---: |
| **CPU Context** | Program Counter (PC), Stack Pointer (SP), General-Purpose Registers | **Private** per thread |
| **Execution Stack** | Local variables, function parameters, stack frames, return addresses | **Private** per thread |
| **Scheduling Control** | Thread Control Block (TCB), scheduling priority, execution state | **Private** per thread |
| **Memory Address Space**| Code (instructions), Static/Global variables, Heap (`malloc`/`new`) | **SHARED** across all threads |
| **OS Resources** | Process ID (PID), User ID (UID), Open files, Network sockets, Locks | **SHARED** across all threads |

---

## 2. Process vs. Thread Comparison Matrix

| Dimension | Process | Thread (Lightweight Process) |
| :--- | :--- | :--- |
| **Multitasking Role** | Makes the **operating system** multitasking. | Makes an individual **process** multitasking. |
| **Address Space** | **Isolated / Independent**: Process A cannot read Process B. | **Shared**: All threads share the same address space. |
| **Creation Cost** | High (allocates new address space, page tables, PCB). | Low (allocates new stack and TCB only). |
| **Context Switch Cost** | High: Saves CPU state + flushes TLB + reloads page tables. | Low: Saves CPU registers (PC, SP) only; memory stays mapped. |
| **Communication** | Expensive IPC: Pipes, sockets, shared memory setup. | Cheap: Direct memory reads/writes to shared variables. |
| **Fault Isolation** | High: A crash in Process A does not affect Process B. | **Zero**: A segfault in Thread 1 **kills the entire process**. |

---

## 3. POSIX Pthreads C API Reference

```c
#include <pthread.h>
#include <stdio.h>

void *worker(void *arg) {
    int id = *(int *)arg;
    printf("Worker %d running\n", id);
    pthread_exit(NULL); // Terminate thread and return status
}

int main() {
    pthread_t thread;
    int id = 1;

    // 1. Thread Creation: pthread_create(thread, attr, start_routine, arg)
    pthread_create(&thread, NULL, worker, &id);

    // 2. Thread Relinquish: Give up CPU voluntarily
    pthread_yield();

    // 3. Thread Synchronization: pthread_join(thread, retval)
    pthread_join(thread, NULL); // Blocks caller until 'thread' terminates
    return 0;
}
```

### Thread Architectural Strategies
* **Manager / Worker Pattern**:
    * Manager thread handles incoming I/O (e.g., listening on HTTP socket).
    * Manager assigns work to worker threads (created dynamically or pooled).
* **Pipeline Pattern**:
    * Assembly line model: Thread 1 processes stage 1, hands off to Thread 2 via queue, Thread 2 processes stage 2.

---

## 4. Exam Traps & Real-World Case Studies

* **Trap 1: Multi-Threaded Stack Overflows**:
    * In single-threaded programs, the stack has an entire free memory space to grow.
    * In multi-threaded programs, free memory is divided across **multiple thread stacks**. A deep recursion or large local buffer can silently overflow into an adjacent thread's stack.
* **Case Study 1: The Word Processor (3 Threads)**:
    * Thread 1: UI Keystroke listener (instant responsiveness).
    * Thread 2: Document layout / spellchecker (background compute).
    * Thread 3: Periodic disk autosave (overlaps slow disk I/O with editing).
* **Case Study 2: Web Server Request Handling**:
    * Without threads, a single slow disk read freezes all other clients. With threads, worker threads block on I/O while the main thread accepts new connections.