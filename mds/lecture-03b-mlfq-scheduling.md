# [LEC 03b] Multi-Level Feedback Queue (MLFQ) | COS40003 Exam Reference

> **Quick Summary**:
>
> * **Goal**: Minimize turnaround time (approximating SJF without *a priori* knowledge) AND minimize response time (like RR).
> * **Key Defenses**: Rule 4 (Cumulative time allotment) eliminates gaming; Rule 5 (Priority Boost) eliminates starvation.
> * **Deployments**: Default scheduler in **BSD Unix, Solaris, Windows**.

---

## 1. Quick Reference: The 5 Formal Rules of MLFQ

```
 [ Priority 2 (Highest) ] ──► [ Process A ] ──► [ Process B ]  (Short slice: e.g., 10 ms)
           │
           ▼ (Uses up allotment)
 [ Priority 1 (Medium)  ] ──► [ Process C ]                    (Medium slice: e.g., 20 ms)
           │
           ▼ (Uses up allotment)
 [ Priority 0 (Lowest)  ] ──► [ Process D ] ──► [ Process E ]  (Long slice: e.g., 100 ms)
```

1. **Rule 1**: If Priority(A) > Priority(B), Process A runs (B does not).
2. **Rule 2**: If Priority(A) = Priority(B), Processes A and B run in **Round Robin (RR)** using the time slice of that priority queue.
3. **Rule 3**: When a new job enters the system, it is placed at the **highest priority queue (topmost level)**.
4. **Rule 4 (Anti-Gaming / Better Accounting)**: Once a job exhausts its cumulative **time allotment** at a given level (regardless of how many times it voluntarily yields the CPU via I/O), its priority is reduced by one level (it moves down one queue).
5. **Rule 5 (Priority Boost)**: After some time period S, move **all jobs** in the system back to the topmost priority queue.

---

## 2. Core Execution Mechanics (The 3 Lecture Scenarios)

### Scenario 1: A Single Long-Running Batch Job
* Job enters system at highest queue ($Q_2$) by **Rule 3**.
* Executes for one 10 ms slice → exhausts allotment → demoted to $Q_1$ by **Rule 4**.
* Executes for 10 ms at $Q_1$ → demoted to lowest queue ($Q_0$).
* Remains in $Q_0$ running in long batch time slices.

### Scenario 2: Arrival of a Short Job (B) at T = 100
* Batch job A is running in lowest queue $Q_0$.
* At T=100, short job B (duration 20 ms) arrives.
* By **Rule 3**, B enters $Q_2$. By **Rule 1**, B immediately preempts A.
* B finishes in two time slices before ever reaching the bottom queue.
* *Result*: **Approximates SJF**: System assumes new jobs are short; long jobs prove themselves by sinking.

### Scenario 3: Interactive I/O-Bound Job
* Interactive task needs only 1 ms of CPU to process user keystroke/mouse click before issuing I/O.
* Under Rule 4, it never accumulates enough CPU time to exhaust its allotment; it stays at $Q_2$, ensuring instant response.

---

## 3. Pathologies & Solutions

### Starvation vs. Gaming Vulnerability Matrix

| Pathology | Cause | Consequence | Solution |
| :--- | :--- | :--- | :--- |
| **Starvation** | Constant stream of interactive jobs in top queues. | Long-running CPU-bound batch jobs in lower queues receive 0% CPU time. | **Rule 5 (Priority Boost)**: Every S seconds, all processes reset to top queue. |
| **Gaming the Scheduler** | Legacy rules tracked individual time slices, not cumulative time. | A malicious program runs for 99% of its slice, issues dummy I/O to retain top priority indefinitely. | **Rule 4 (Cumulative Allotment)**: Accumulate CPU usage across all bursts at a level. |

### Legacy Rule 4a/4b vs. Modern Rule 4 Comparison

| Dimension | Legacy Rules 4a & 4b (Flawed) | Modern Anti-Gaming Rule 4 |
| :--- | :--- | :--- |
| **Rules** | • **Rule 4a**: If job uses full slice, demote.<br>• **Rule 4b**: If job yields CPU before slice expires, keep priority. | • **Rule 4**: Track cumulative CPU time spent at level. Once total reaches allotment, demote. |
| **Exploit** | Process executes 9.9 ms of a 10 ms slice, calls dummy I/O, yields CPU, stays in $Q_2$ forever. | Even if process yields 10 times at 1 ms each, total hits 10 ms → demoted to $Q_1$. Gaming impossible. |

---

## 4. Exam Traps & Tuning Parameters

* **Tuning Time Slices Across Queues**:
    * **Top Queues (High Priority)**: Given **short time slices** (e.g., 10 ms) → Fast interactive response.
    * **Bottom Queues (Low Priority)**: Given **long time slices** (e.g., 100 ms) → Amortizes context-switch overhead during batch compute.
* **Why Rule 5 (Priority Boost) Solves Two Problems**:
  1. Prevents starvation of batch jobs.
  2. Allows a process that transformed from CPU-bound to interactive (e.g., user started typing in a compiler) to regain top priority.
* **Why MLFQ is Ideal**: Requires zero advance knowledge of job execution times; dynamically adapts to actual process behavior.