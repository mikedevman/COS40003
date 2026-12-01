# 04 — Semaphores & Turn-Taking Patterns (Week 8 & Lab 10 `Footy`)

> **Reference files in `programming_test/`:**
> - `Footy/Footy.java`, `Footy/Player.java`, `Lab 10-exercise.pdf`
> - `week 8/Lab 8 code/Lab 8 code/BinarySemaphore.java`
> - `week 8/Lab 8 code/Lab 8 code/BoundedIntStack.java` & `Main.java`
> - `week 8/Lab 8.pdf`

---

## 1. How `Semaphore` Works

`import java.util.concurrent.Semaphore;`

A `Semaphore` holds an integer **permit count**:
- `new Semaphore(k)` starts with `k` permits.
- **`acquire()`**:
  - If permits > `0`: decrements permits by `1` and continues immediately.
  - If permits == `0`: **blocks (sleeps)** until another thread calls `release()`.
- **`release()`**: increments permits by `1` (waking up a waiting thread if any).

---

## 2. Pattern A — Binary Semaphore (Mutual Exclusion)

See `week 8/Lab 8 code/Lab 8 code/BinarySemaphore.java`:
```java
Semaphore binary = new Semaphore(1); // 1 permit = acts like a lock

binary.acquire();
try {
    // mutual exclusive region
} finally {
    binary.release();
}
```

---

## 3. Pattern B — Strict Turn-Taking (`Footy` / Lab 10 Sample)

See `Footy/Footy.java` and `Footy/Player.java` (`Mike → Jack → Carl → Mike`):

```java
// Total initial permits MUST equal 1!
Semaphore mikePermission = new Semaphore(1); // goes FIRST
Semaphore jackPermission = new Semaphore(0); // waits
Semaphore carlPermission = new Semaphore(0); // waits

Player mike = new Player("Mike", 1, mikePermission, jackPermission);
Player jack = new Player("Jack", 2, jackPermission, carlPermission);
Player carl = new Player("Carl", 3, carlPermission, mikePermission);

mike.start();
jack.start();
carl.start();
```

Inside each `Player`'s `run()`:
```java
while (true) {
    myPermission.acquire();              // wait for my turn
    System.out.println(name + " takes the ball, runs for " + time + " seconds;");
    Thread.sleep(time * 1000);           // simulate running
    nextThreadPermission.release();      // pass turn to next thread
}
```

### Why This Pattern Is So Good for the Test
- Even if the OS starts `carl` or `jack` first, they immediately block on `acquire()` because their semaphores start at `0`.
- **Total permits check:** If you mistakenly initialize `(2, 1, 0)`, there are **3 balls at once**—Mike and Jack run concurrently, Mike runs twice in a row, and turn-taking is broken! Always make sure total initial permits match the number of allowed concurrent actors (`1` for strict turn-taking).

### Common Variations You Might See on the Test
- **Finite rounds instead of infinite:** Change `while (true)` to `for (int i = 0; i < rounds; i++)` (and call `join()` in `main` if a final summary must print at the end).
- **Non-circular / Ping-Pong order (e.g., `A → B → C → B → A`):** Either give `B` two semaphores (or a shared state variable/turn counter) or track which neighbor to release next based on direction.
- **One thread runs twice before passing (e.g., `A, A, B, A, A, B`):** Thread A simply prints/works twice inside its single turn before calling `bPerm.release()`, OR uses a `Semaphore` permit count / loop carefully.

---

## 4. Pattern C — Producer-Consumer / Bounded Buffer with 3 Semaphores (Lab 8)

Used when converting `ProducerConsumerImpl` or `BoundedIntStack` to `Semaphore`:
- `Semaphore empty = new Semaphore(CAPACITY);` — counts **free slots**
- `Semaphore full = new Semaphore(0);` — counts **available items**
- `Semaphore mutex = new Semaphore(1);` — binary semaphore protecting the shared `Queue`/`ArrayList`

```java
// Producer / push(item):
empty.acquire();    // 1. wait for a free slot FIRST
mutex.acquire();    // 2. lock the buffer SECOND
try {
    list.add(0, number);
    System.out.println(number + " pushed");
} finally {
    mutex.release(); // 3. unlock buffer
    full.release();  // 4. signal an item is ready
}

// Consumer / pop():
full.acquire();     // 1. wait for an available item FIRST
mutex.acquire();    // 2. lock the buffer SECOND
try {
    result = list.remove(0);
    System.out.println(result + " popped");
} finally {
    mutex.release(); // 3. unlock buffer
    empty.release(); // 4. signal a free slot is ready
}
```

### CRITICAL DEADLOCK TRAP
- **NEVER** call `mutex.acquire()` *before* `empty.acquire()` or `full.acquire()`!
  - If the buffer is full and a Producer grabs `mutex` first, then blocks on `empty.acquire()`, NO Consumer can acquire `mutex` to remove an item → **instant deadlock!**
- Also place `acquire()` **outside** the `try { ... } finally { release(); }` block (wrapped in an outer `try/catch (InterruptedException e)`), so `release()` is never called if `acquire()` was interrupted before acquiring a permit.
