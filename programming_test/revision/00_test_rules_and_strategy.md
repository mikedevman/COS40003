# 00 — Test Rules, Strategy & Concurrency Picker

> Based on `Topic_ [COS40003- Update for both HCMC & HN] _ Programming Test Announcement.pdf` and `Lab 10-exercise.pdf`.

---

## 1. Official Test Details & Rules

- **Duration:** 60 minutes
- **Weighting:** 20% of final grade
- **Language:** **Java only**
- **Question Paper:** Printed **hardcopy** handed out at the start.
  - **STRICT RULE:** Do **NOT** use phones, tablets, smart watches, laptop cameras, or any recording device to photograph, scan, copy, or distribute the paper.
  - Return all hardcopy materials to the invigilator at the end.

### Permitted Tools
- ✅ **Generative AI tools** (ChatGPT, Claude, Gemini, Copilot)
- ✅ Online documentation & learning resources
- ✅ Any IDE or text editor (e.g., **IntelliJ IDEA**)

### What You Are Graded On
Even with AI allowed, high marks depend on:
1. **Correctness of the solution & output** (satisfies every requirement on the hardcopy).
2. **Appropriate use of concurrency concepts** (no fake/hacky `Thread.sleep()` ordering or busy-waiting).
3. **Code quality** (clean, readable, well-named variables/classes).
4. **Your own understanding** of all submitted code.

---

## 2. Canvas Submission Checklist (DO NOT MESS THIS UP)

- ✅ **Submit ONLY:**
  1. All required **`.java` source files**
  2. **A screenshot showing the output** of your program running successfully
- ❌ **Do NOT submit:**
  - IntelliJ IDEA project folders (`.idea/`, `out/`, `.iml`)
  - Eclipse project folders (`.project`, `.classpath`, `bin/`)
  - NetBeans project folders

> **IntelliJ Tip:** Make sure the folder containing your `.java` files is marked as **Sources Root** (blue folder) so the green Run button works, and avoid `package ...;` declarations unless the prompt asks for one (keeps `.java` files easy for the marker to compile standalone).

---

## 3. Which Concurrency Tool Should I Use?

When you read the hardcopy problem, match it to one of these patterns first:

| Problem Pattern | Best Java Mechanism | Course Reference |
| :--- | :--- | :--- |
| **Threads taking turns in a strict order** (e.g., A → B → C → A, ping-pong) | **`Semaphore` per thread** (`1, 0, 0, ...`) | `Footy/Footy.java`, `Footy/Player.java`, `Lab 10-exercise.pdf` |
| **Multiple threads updating shared variables/counters** (mutual exclusion only) | **`synchronized`** or **`ReentrantLock`** (use `static` lock / `ClassName.class` for `static` fields) | `week 5/Example3(2)/...`, `week 6/Lab 6 code/LockOtherObject.java` |
| **Producer-Consumer / Bounded Buffer / Wait until a condition is true** | **`ReentrantLock` + `Condition`** (`while` + `await`/`signalAll`) **OR** **3 `Semaphore`s** (`empty`, `full`, `mutex`) | `week 7/.../BoundedIntStackSol/`, `week 8/Lab 8 code/...` |
| **Multiple threads competing for multiple shared resources in a cycle** | **Consistent lock ordering** (reverse order for one thread) or **Butler `Semaphore(N - 1)`** | `week 9/DiningPhilosophers/` |

---

## 4. 60-Minute Time Budget (Using AI Safely)

1. **Minutes 0–10 — Read the hardcopy twice:**
   - Identify: How many threads? What is shared? What is the exact rule/order? Does it loop forever or stop after $N$ rounds? What is the **exact** required `System.out.println` format?
2. **Minutes 10–25 — Draft & run in IntelliJ:**
   - Type your requirements clearly (manually—never photograph the paper) to AI if helpful, specifying Java and the exact concurrency mechanism you want (e.g., `Semaphore` or `ReentrantLock` + `Condition`).
   - Run it in IntelliJ immediately.
3. **Minutes 25–45 — Verify & stress-test:**
   - Run through the **AI Code Review Checklist** in `05_deadlock_and_ai_code_review_checklist.md`.
   - Test edge cases (e.g., does it still work if thread start order is reversed, or if run multiple times? Does it deadlock? Does output match the prompt?).
   - Read every line yourself so you fully understand it.
4. **Minutes 45–55 — Clean up & screenshot:**
   - Clean up unused imports/comments, ensure clean formatting, run one final time, and take a clear **screenshot of the successful output**.
5. **Minutes 55–60 — Submit on Canvas & return hardcopy:**
   - Upload **only** the `.java` files + output screenshot. Double-check the uploaded files before clicking submit.
