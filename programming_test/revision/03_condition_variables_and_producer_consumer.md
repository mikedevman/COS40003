# 03 — Condition Variables & Producer-Consumer (Week 7)

> **Reference files in `programming_test/week 7/`:**
> - `Lab 7 updated 29Apr/ProducerConsumerSolutionUsingLock.java`
> - `Lab 7 updated 29Apr/BoundedIntStackSol/BoundedIntStack.java` & `Main.java`
> - `Lab 7 Solution.pdf`

---

## 1. When Do You Need `Condition` Variables?

A lock alone only stops two threads from entering at the same time. When a thread must **wait until a state condition becomes true** (e.g., *"wait until the buffer is not empty"* or *"wait until it is my turn"*), you pair a `ReentrantLock` with `Condition` objects (`lock.newCondition()`):

- **`condition.await()`**: Atomically **releases the lock** and puts the thread to sleep. When woken up, it **re-acquires the lock** before returning from `await()`.
- **`condition.signal()`**: Wakes up **one** thread waiting on that condition.
- **`condition.signalAll()`**: Wakes up **all** threads waiting on that condition *(safer when multiple threads wait on the same condition with different criteria)*.

---

## 2. Standard Bounded Buffer / Producer-Consumer Pattern

```java
import java.util.ArrayList;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class BoundedIntStack {
    private final Lock lock = new ReentrantLock();
    private final Condition notFull = lock.newCondition();
    private final Condition notEmpty = lock.newCondition();

    private final int MAXSIZE = 2;
    private final ArrayList<Integer> list = new ArrayList<Integer>();

    public boolean push(int number) {
        lock.lock();
        try {
            while (list.size() == MAXSIZE) { // ALWAYS while, NEVER if!
                notFull.await();
            }
            list.add(0, number);
            System.out.println(number + " pushed"); // inside lock!
            notEmpty.signal(); // or signalAll()
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            lock.unlock();
        }
        return true;
    }

    public Object pop() {
        Object result = null;
        lock.lock();
        try {
            while (list.size() == 0) { // ALWAYS while, NEVER if!
                notEmpty.await();
            }
            result = list.remove(0);
            System.out.println(result + " popped"); // inside lock!
            notFull.signal(); // or signalAll()
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            lock.unlock();
        }
        return result;
    }
}
```

---

## 3. Three Critical Things to Verify (Lab 7 Key Takeaways)

1. **Always use `while`, NEVER `if` around `await()`**
   - **Why:**
     1. **Spurious wakeups:** A thread can wake up without being signaled.
     2. **Multiple threads racing:** Between `signal()` and the woken thread re-acquiring `lock`, another thread might jump in and fill/empty the buffer again.
   - A `while` loop re-checks the condition and puts the thread back to sleep if it's still not safe.

2. **Put `System.out.println()` INSIDE the lock when output order matters!**
   - In `Lab 7 Solution.pdf`: If `Main.java` prints `"pushed"` / `"popped"` *after* `stack.push()` / `stack.pop()` returns, a context switch can happen right after `push()`—letting a popper call `pop()` and print `"popped"` **before** the pusher prints `"pushed"`!
   - **Fix:** Print inside the critical section (while still holding `lock`).

3. **Use two separate `Condition`s (`notFull` and `notEmpty`)**
   - Avoids a producer accidentally waking up another producer (when the buffer is full) instead of a consumer—which could cause deadlock if you only used `signal()` on a single condition!
   - *(Note: If you use a single `Condition` or `synchronized` + `wait()`/`notifyAll()`, always use `signalAll()` / `notifyAll()`.)*
