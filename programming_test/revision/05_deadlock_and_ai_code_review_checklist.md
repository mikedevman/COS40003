# 05 — Deadlock & Final AI Code Review Checklist (Week 9 + Test Audit)

> **Reference files in `programming_test/week 9/`:**
> - `DiningPhilosophers/DiningPhilosophers.java` & `Philosopher.java`
> - `Lab 9-Deadlock.pdf`

---

## 1. Deadlock Basics (Week 9)

A **deadlock** occurs when threads wait forever for locks held by each other. All **4 conditions** must hold simultaneously:
1. **Mutual Exclusion** — resources (locks/forks) can only be held by one thread at a time.
2. **Hold and Wait** — a thread holds one resource while waiting to acquire another.
3. **No Preemption** — a resource cannot be forcibly taken away from a thread holding it.
4. **Circular Wait** — a cycle of threads exists where each waits for a resource held by the next (`P1 → P2 → P3 → P4 → P5 → P1`).

### Dining Philosophers (`DiningPhilosophers.java` & `Philosopher.java`)
- **Setup:** 5 forks in `Object[] forks = new Object[5]`. Philosopher `i` sits between `leftFork = forks[i]` and `rightFork = forks[(i + 1) % 5]`. Each fork is shared by two neighbors.
- **Why it deadlocks:** Every philosopher runs:
  ```java
  synchronized (leftFork) {
      synchronized (rightFork) {
          // eat
      }
  }
  ```
  If all 5 pick up their `leftFork` at the same time, every `rightFork` is held by their neighbor → **circular wait** → everyone freezes forever.
- **Fix 1 — Break Circular Wait (Global Lock Ordering, used in Lab 9):**
  Make the last philosopher pick up `rightFork` first, then `leftFork`:
  ```java
  if (i == philosophers.length - 1) {
      philosophers[i] = new Philosopher(rightFork, leftFork);
  } else {
      philosophers[i] = new Philosopher(leftFork, rightFork);
  }
  ```
- **Fix 2 — Butler `Semaphore(N - 1)`:**
  Allow at most `4` out of `5` philosophers to attempt picking up forks at once (`Semaphore butler = new Semaphore(4)`). Since 4 philosophers share 5 forks, at least one is guaranteed to get both forks.

---

## 2. Final AI Code Review Checklist (Run Before Submitting!)

Because AI is permitted, your biggest risk is submitting AI-generated code that **looks fine at a glance** but has a hidden concurrency bug or fails a requirement. Check all **10 items** before submitting:

1. **Real Concurrency Used?**
   - Are threads actually started with **`.start()`** (NOT `.run()`)?
   - Does each actor/entity mentioned in the prompt run as its own thread (if required)?
2. **No Fake Synchronization Hacks?**
   - Did the AI cheat with `Thread.sleep()` or `setPriority()` to control execution order? *(Reject that! Use `Semaphore`, `ReentrantLock` + `Condition`, or `synchronized` + `wait`/`notifyAll`.)*
   - Did the AI use **busy-waiting** (e.g., `while (turn != id) {}` burning 100% CPU)? *(Replace with blocking `Semaphore.acquire()` or `Condition.await()`!)*
3. **Lock Unlocking & Same Lock Object?**
   - Every `lock.lock()` has `lock.unlock()` in a **`finally`** block.
   - Every shared variable is protected by the **same** lock object across all threads (and `static` fields use a `static` lock or `ClassName.class` if multiple instances exist).
4. **Condition Variables Safe?**
   - Every `await()` (or `wait()`) is inside a **`while`** loop, NEVER an `if`.
   - Every state change calls `signal()` / `signalAll()` (or `notifyAll()`).
5. **Semaphore Permits & Order Correct?**
   - For turn-taking: starting thread has `1` permit, all others have `0` (total permits = `1`).
   - For producer-consumer: `empty.acquire()` / `full.acquire()` happens **before** `mutex.acquire()`.
6. **Deadlock-Free?**
   - If threads acquire 2+ locks/semaphores, can they ever acquire them in opposite/circular orders?
   - Test by running the program multiple times (and if threads finish, verify it exits cleanly instead of hanging!).
7. **Output Format & Atomic Printing?**
   - Does the printed text match the **exact wording, punctuation, and order** requested on the hardcopy?
   - If two events have a strict causal order (like `push` before `pop`), is `System.out.println(...)` **inside** the lock/semaphore section?
8. **Clean & Standalone Java?**
   - No unnecessary `package` declarations unless requested.
   - Clean formatting, clear names, no leftover debug junk or unused imports.
9. **Can YOU Explain Every Line?**
   - Read through every class, field, constructor, and `run()` method yourself. Be sure you know *why* each lock/semaphore/condition is there.
10. **Canvas Submission Check:**
    - ✅ Upload **ONLY `.java` files** + **1 screenshot of successful execution output**.
    - ❌ Do **NOT** upload `.idea/`, `out/`, `bin/`, `.project`, `.classpath`, or zipped IDE projects.
    - ✅ Return the printed hardcopy to the invigilator!
