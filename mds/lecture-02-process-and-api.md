# [LEC 02] Process Concepts & Process APIs | COS40003 Exam Reference

> **Quick Summary**:
>
> * **Process**: A program in execution. Owns an address space (Code, Data, Heap, Stack), CPU state (PC, SP, registers), and OS state (PCB).
> * **`fork()` Rule**: Produces **$2^n$ processes** for $n$ consecutive calls.
> * **`wait()`**: Blocks parent until child exits; reaps zombie PCB.
> * **`exec()`**: Overwrites current address space with new program; keeps same PID.

---

## 1. Quick Reference & Core Tables

### Program vs. Process

| Attribute | Program | Process |
| :--- | :--- | :--- |
| **Nature** | Passive code stored statically on disk. | Active entity currently in execution. |
| **Memory** | Consumes disk storage only. | Has its own allocated **virtual address space**. |
| **State** | Fixed, static machine instructions. | Dynamic: has PC, stack pointer, registers, open files, PCB. |
| **Multiplicity** | One executable file on disk. | Running it N times spawns **N distinct, isolated processes**. |

### The 5 Process States & 7 Transitions
```
           ┌─────────┐
           │ Created │
           └────┬────┘
                │ 1. Process entered into Ready queue
           ┌────▼────┐
      ┌───►│  Ready  │◄─────────────────────────────┐
      │    └────┬────┘                              │ 5. I/O completes
      │         │ 2. Scheduler                      │    or event occurs
      │  3. Preempted    picks process              │
      │         │                                   │
      │    ┌────▼────┐         4. I/O request    ┌──┴──────┐
      └────┤ Running ├──────────────────────────►│ Blocked │
           └────┬────┘         (waits for event) └─────────┘
                │ 6. Process exits
                │ 7. Terminated by another process
           ┌────▼────┐
           │  Final  │ (Zombie: reaped by parent wait())
           └─────────┘
```

| State | Definition | Permitted Next States |
| :--- | :--- | :--- |
| **Created** | OS is allocating resources, PCB, and address space. | `Ready` |
| **Ready** | Loaded and waiting for CPU allocation by the scheduler. | `Running` |
| **Running** | Currently occupying CPU hardware and executing instructions. | `Ready` (preempted), `Blocked` (I/O), `Final` (exits) |
| **Blocked** | Waiting for external event (disk I/O, network packet); cannot run. | `Ready` (when event completes) |
| **Final (Zombie)** | Terminated (`exit()`); holds return code until parent calls `wait()`. | Reaped / Deallocated |

---

## 2. Process Memory Layout & The 4-Phase Context Switch

### Virtual Address Space Layout
```
High Memory Address
┌───────────────────────────────┐
│             Stack             │  Grows DOWNWARD (Local variables, call frames, return addrs)
├───────────────────────────────┤
│               ↓               │
│                               │  Unallocated / Free Virtual Memory
│               ↑               │
├───────────────────────────────┤
│             Heap              │  Grows UPWARD (Dynamic allocations: malloc(), new)
├───────────────────────────────┤
│      Static / Global Data     │  Global variables, static variables
├───────────────────────────────┤
│          Code (Text)          │  Read-only compiled machine instructions
└───────────────────────────────┘
Low Memory Address
```

### The 4-Phase Context Switch Sequence
1. **Phase 1 (Active Run)**: CPU is executing Process 1 (`P1`). Process 2 (`P2`) is suspended in Ready queue.
2. **Phase 2 (Save Context)**: Timer interrupt fires or `P1` issues I/O. OS saves `P1`'s registers, Program Counter (PC), and Stack Pointer (SP) into its Process Control Block (`P1.PCB`).
3. **Phase 3 (Restore Context)**: OS scheduler selects `P2`. OS restores registers, PC, and SP from `P2.PCB` into physical CPU registers.
4. **Phase 4 (Resume Run)**: CPU begins executing `P2` instructions from its restored PC. `P1` is now suspended.
* *Cost*: Pure operating system overhead; zero application computation occurs during context switching.

---

## 3. UNIX Process Control APIs & Shell Lifecycle

```c
#include <unistd.h>
#include <sys/wait.h>
#include <stdio.h>

int main() {
    int status;
    pid_t pid = fork(); // 1. Create duplicate process

    if (pid < 0) {
        perror("fork failed"); // Error: out of memory
    } else if (pid == 0) {
        // ── Child Process ──
        char *args[] = {"ls", "-l", NULL};
        execvp(args[0], args); // 2. "Brain Transplant" - loads new binary
        perror("exec failed"); // Only reached if execvp fails
    } else {
        // ── Parent Process ──
        pid_t child_pid = wait(&status); // 3. Block until child terminates
        printf("Parent reaped child PID %d with exit status %d\n", child_pid, status);
    }
    return 0;
}
```

### API Return Code Summary
* **`fork()`**:
    * Returns **`0`** inside the **Child Process**.
    * Returns **`child PID (> 0)`** inside the **Parent Process**.
    * Returns **`-1`** on failure.
* **`wait(&status)`**:
    * Suspends calling parent until a child process terminates.
    * Returns PID of terminated child; stores exit status in integer pointer `&status`.
* **`exec()` Family**:
    * Clears current Code, Heap, and Stack; loads new executable binary into the same address space.
    * **Retains the exact same PID**. Never returns on success; returns `-1` only on failure.

### Shell Execution Lifecycle
```
User types command ──► Shell calls fork() ──► Child calls exec() ──► Child exits
                            │                                            │
                            └──► Shell calls wait() ◄────────────────────┘
                                        │
                                        ▼
                                 Prints next prompt
```

---

## 4. Exam Traps & Calculation Scenarios

### The Classic Consecutive `fork()` Calculation Trap
```c
main() {
    printf("my pid is %d\n", getpid());
    fork();
    fork();
    fork();
    printf("my pid is %d\n", getpid());
}
```
* **Question**: How many lines of output does this program print?
* **Calculation Rule**:
    * $n$ consecutive `fork()` calls produce **$2^n$ active processes**.
    * Before forks: 1 process prints → **1 line**.
    * 3 consecutive forks: $2^3 = 8$ active processes.
    * After forks: All 8 processes print → **8 lines**.
    * **Total Output Lines** = $1 + 8 = \mathbf{9\text{ lines}}$.

### What is a Zombie Process?
* A process that called `exit()`, but its parent has not yet called `wait()`.
* Its memory space is freed, but its entry in the OS process table (PCB) remains so the parent can read the return code. If parent exits without calling `wait()`, the `init`/`systemd` process (PID 1) inherits and reaps the orphan.