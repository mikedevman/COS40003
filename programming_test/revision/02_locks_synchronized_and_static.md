# 02 — Locks, `synchronized`, `ReentrantLock` & Static Variables (Weeks 5–6)

> **Reference files in `programming_test/week 5/` & `week 6/`:**
> - `week 5/Example3(2)/IncrementTest/src/IncrementTest.java` & `Lab 5 solutions.pdf`
> - `week 6/Lecture 6 code/IncrementTestLock.java`, `IncrementTestLockTwoInstances.java`, `IncrementTestSynMethod.java`, `IncrementTestSynMethodTwoInstances.java`, `IncrementTestSynStatement.java`
> - `week 6/Lab 6 code/LockOtherObject.java` & `Lab 6-Lock II solution.pdf`

---

## 1. Critical Section & Mutual Exclusion

A **critical section** is any block of code that accesses **shared mutable data** (like `instanceData++`, `classData++`, `Another.i++`, or a shared `ArrayList`/`Queue`).
- Only **one thread at a time** may enter a critical section protected by the **same lock**.
- Keep non-shared work (like `localData++`) **outside** the lock when possible.
- **Printing trap (Lab 5 & Lab 7):** If `System.out.println(...)` reads shared variables (or must print in exact action order), put `System.out.println(...)` **inside the same lock** too! Otherwise another thread can modify the shared variable between reading two fields or print out of order.

---

## 2. Three Ways to Lock in Java

### A. `synchronized` Method (locks `this` for instance methods, or `ClassName.class` for `static` methods)
```java
public synchronized void increment() {
    instanceData++;
}
```
- Acquires the lock on entry; releases automatically on exit.

### B. `synchronized` Statement / Block (finer-grained — locks a specific object)
```java
private final Object lockObj = new Object();

synchronized (lockObj) { // or synchronized (this)
    instanceData++;
}
```
- Lets you lock only the critical section (not the whole method).

### C. `ReentrantLock` (explicit lock from `java.util.concurrent.locks.ReentrantLock`)
```java
import java.util.concurrent.locks.ReentrantLock;

private final ReentrantLock lock = new ReentrantLock();

lock.lock();
try {
    instanceData++;
} finally {
    lock.unlock(); // ALWAYS put unlock() in finally!
}
```
- **Why `finally`?** Even if an exception occurs inside `try`, `finally` guarantees the lock is released so other threads don't hang forever.
- **Common crash (`IllegalMonitorStateException`):** Calling `lock.unlock()` without having called `lock.lock()` first!

---

## 3. The #1 Locking Bug: Locking Two Different Objects

Two threads are only mutually excluded if they acquire the **EXACT SAME lock object**.

### Trap 1 — Instance Lock vs. `static` Variable Across Two Instances
In `week 6/Lecture 6 code/IncrementTestLock.java`, `IncrementTestSynMethod.java`, and `IncrementTestSynStatement.java`:
- `t1` runs on `instance`, `t2` runs on `instance2`.
- Locking `this`, a non-static `Object o`, or a non-static `ReentrantLock lock` means `t1` locks `instance`'s lock while `t2` locks `instance2`'s lock → **race condition on `static int classData`!**

**Fix for `static` variables** (see `IncrementTestSynMethodTwoInstances.java`, `IncrementTestLockTwoInstances.java`, `Lab 6-Lock II solution.pdf`):
- Option 1 (`synchronized`):
  ```java
  synchronized (Another.class) {
      Another.i++;
  }
  ```
- Option 2 (`static ReentrantLock`):
  ```java
  private static final ReentrantLock classLock = new ReentrantLock();
  classLock.lock();
  try {
      Another.i++;
  } finally {
      classLock.unlock();
  }
  ```

### Trap 2 — Separate Locks (`lock1` vs `lock2`) for One Shared Variable
In `week 6/Lab 6 code/LockOtherObject.java`:
- `inc1()` locks `lock1` and does `Another.i++`.
- `inc2()` locks `lock2` and does `Another.i++`.
- Because `lock1` and `lock2` are **different objects**, `t1` and `t2` both modify `Another.i` simultaneously!
- **Fix:** Protect `Another.i++` with a shared lock (`synchronized (Another.class)` or a `static ReentrantLock`) in **both** `inc1()` and `inc2()`.

---

## 4. Quick Theory Notes (Lab 6 Part III)
- **Can a lock be implemented with just a plain boolean flag in memory?** No — testing and setting a flag isn't atomic (correctness bug) and spinning wastes CPU (performance bug).
- **Block vs. Spin:**
  - **Uniprocessor (1 CPU):** Better to **block** (sleep) so the thread holding the lock actually gets the CPU to finish and release it.
  - **Multiprocessor:** Short **spinning** can be faster if the critical section is very short and the lock holder is running on another CPU core (avoids context-switch overhead).
