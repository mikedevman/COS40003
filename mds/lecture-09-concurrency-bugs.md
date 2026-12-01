# [LEC 09] Concurrency Bugs & Deadlock | COS40003 Exam Reference

> **Quick Summary**:
>
> * **Non-Deadlock (97%)**: Atomicity Violations (fix with locks) and Order Violations (fix with condition variables/semaphores).
> * **The 4 Coffman Conditions**: Mutual Exclusion, Hold-and-Wait, No Preemption, Circular Wait. **Breaking ANY ONE eliminates deadlock**.
> * **RAG Cycle Rules**: No cycle = no deadlock. Cycle + 1 instance/type = **definite deadlock**. Cycle + multi-instances = **potential deadlock**.

---

## 1. Quick Reference: Bug Types & Coffman Conditions

### Concurrency Bug Taxonomy
```
                      Concurrency Bugs
                             │
         ┌───────────────────┴───────────────────┐
         ▼                                       ▼
  Non-Deadlock Bugs                           Deadlock
  (97% of non-deadlock bugs)                  (ALL 4 Coffman conditions must hold)
   ├── Atomicity Violations
   └── Order Violations
```

### The 4 Coffman Conditions for Deadlock
Deadlock **cannot occur** unless **ALL FOUR** of these conditions hold simultaneously:
1. **Mutual Exclusion**: Threads claim exclusive, non-shareable control over resources.
2. **Hold-and-Wait**: Threads hold allocated resources while actively waiting for additional resources.
3. **No Preemption**: Resources cannot be forcibly revoked from holding threads before release.
4. **Circular Wait**: A closed circular chain of threads exists where each holds a resource needed by the next.

---

## 2. Non-Deadlock Concurrency Bugs

### 1. Atomicity Violation (MySQL Bug)
* **Definition**: A code sequence intended to execute as an indivisible unit is interrupted by another thread, violating data consistency.
* **Flawed Code**:

```c
// Thread 1:
if (thd->proc_info) {
    // ◄── CONTEXT SWITCH: Thread 2 sets thd->proc_info = NULL!
    fputs(thd->proc_info, ...); // Crashes with NULL Pointer Dereference!
}
// Thread 2:
thd->proc_info = NULL;
```

* **Correct Fix**: Enclose both access points inside the **same mutex lock**:

```c
pthread_mutex_lock(&proc_lock);
if (thd->proc_info) fputs(thd->proc_info, ...);
pthread_mutex_unlock(&proc_lock);

pthread_mutex_lock(&proc_lock);
thd->proc_info = NULL;
pthread_mutex_unlock(&proc_lock);
```

---

### 2. Order Violation (Mozilla Bug)
* **Definition**: Desired execution sequence A → B is violated because Thread 2 runs B before Thread 1 runs A.
* **Flawed Code**:

```c
// Thread 1:
void init() { mThread = PR_CreateThread(f1, ...); }

// Thread 2:
void worker() { mState = mThread->State; } // Crashes if Thread 2 runs before Thread 1!
```

* **Correct Fix**: Enforce sequencing using a **Condition Variable**:

```c
// Thread 1 (Signaler):
mThread = PR_CreateThread(f1, ...);
pthread_mutex_lock(&mtLock);
mtInit = 1;
pthread_cond_signal(&mtCond);
pthread_mutex_unlock(&mtLock);

// Thread 2 (Waiter):
pthread_mutex_lock(&mtLock);
while (mtInit == 0)
    pthread_cond_wait(&mtCond, &mtLock);
pthread_mutex_unlock(&mtLock);
mState = mThread->State; // Guaranteed safe
```

---

## 3. Deadlock Prevention Strategies Matrix

| Coffman Condition Broken | Prevention Technique | Implementation Strategy & Trade-offs |
| :--- | :--- | :--- |
| **Circular Wait**<br>*(Most Practical)* | **Total Lock Ordering** | Always acquire locks in a fixed, global order (e.g., Lock 1 before Lock 2).<br>• *Address Ordering Idiom*: Sort locks by their memory addresses:<br>`if (m1 > m2) { lock(m1); lock(m2); } else { lock(m2); lock(m1); }` |
| **Hold-and-Wait** | **Atomic Multi-Acquisition** | Acquire a master prevention lock before acquiring any worker locks:<br>`lock(prevention); lock(L1); lock(L2); unlock(prevention);`<br>• *Drawback*: Severely reduces concurrency; violates encapsulation. |
| **No Preemption** | **Non-Blocking `trylock()`** | Attempt acquisition using `pthread_mutex_trylock()`. If a secondary lock is unavailable, release all held locks and retry.<br>• *Major Risk*: **Livelock** (threads repeatedly grab, fail, release, and retry in lockstep).<br>• *Livelock Fix*: Insert a **random backoff delay** before retrying. |
| **Mutual Exclusion** | **Lock-Free Approaches** | Eliminate locks entirely using atomic hardware instructions (`CompareAndSwap`).<br>• *Example*: `AtomicIncrement` using CAS loop. Prevents deadlock entirely. |

---

## 4. Resource Allocation Graphs (RAG) & Exam Traps

### RAG Components
* **Request Edge (Pi → Rj)**: Directed edge from process to resource indicates Pi is **waiting** for Rj.
* **Assignment Edge (Rj → Pi)**: Directed edge from resource to process indicates Rj is **held** by Pi.

### The 3 Fundamental Exam Rules on Cycles & Deadlocks
1. **If the Resource Allocation Graph contains NO cycles ⇒ NO DEADLOCK exists.**
2. **If the graph contains a cycle AND every resource type has ONLY ONE instance ⇒ DEADLOCK DEFINITELY EXISTS.**
3. **If the graph contains a cycle BUT resource types contain MULTIPLE instances ⇒ POSSIBILITY OF DEADLOCK (not guaranteed).**
    * *Why?* If an unblocked thread holding an instance of that resource finishes and releases it, the cycle breaks naturally!

```
      Definite Deadlock (1 instance/type):
      [ P1 ] ──(requests)──► ( R1 )
        ▲                      │
        │                      ▼ (held by)
        └──────(held by)────── [ P2 ]
```

---

### Deadlock from Encapsulation: Java `Vector.addAll()`
* Consider two Java threads manipulating synchronized `Vector` objects:

```java
// Thread 1:
v1.addAll(v2); // Internally locks v1, then attempts to lock v2
// Thread 2:
v2.addAll(v1); // Internally locks v2, then attempts to lock v1
```
* Because synchronization is encapsulated inside the library, the caller cannot see that multiple locks are acquired in opposing orders → **Deadlock!**

### Deadlock vs. Livelock Distinction
* **Deadlock**: Threads are blocked/sleeping, CPU consumption is 0%, no forward progress is made.
* **Livelock**: Threads are actively running on the CPU (100% CPU usage), repeatedly failing and retrying the same lock acquisition sequence in lockstep.
    * *Fix for Livelock*: Add a **randomized backoff sleep** before retrying the `trylock()` sequence.