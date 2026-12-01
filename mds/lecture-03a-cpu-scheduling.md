# [LEC 03a] CPU Scheduling I | COS40003 Exam Reference

> **Quick Summary**:
>
> * **Formulas**: $T_{\text{turnaround}} = T_{\text{completion}} - T_{\text{arrival}}$ | $T_{\text{response}} = T_{\text{first-run}} - T_{\text{arrival}}$ | $T_{\text{delay}} = T_{\text{turnaround}} - T_{\text{burst}}$
> * **FIFO**: Suffers from Convoy Effect. Non-preemptive.
> * **SJF**: Optimal turnaround only if all jobs arrive at t=0. Non-preemptive.
> * **SRTF / STCF**: Optimal turnaround time under all arrival schedules. Preemptive.
> * **Round Robin (RR)**: Optimal response time; poor turnaround for equal-length jobs. Preemptive.

---

## 1. Quick Reference & Core Formulas

### Quantitative Metric Formulas
* **Turnaround Time ($T_{\text{turnaround}}$)**: Total wall-clock time from arrival to completion:
  $$T_{\text{turnaround}} = T_{\text{completion}} - T_{\text{arrival}}$$
* **Response Time ($T_{\text{response}}$)**: Time from arrival to first time process gets scheduled:
  $$T_{\text{response}} = T_{\text{first-run}} - T_{\text{arrival}}$$
* **Delay / Waiting Time ($T_{\text{delay}}$)**: Total time spent waiting in ready queue without executing:
  $$T_{\text{delay}} = T_{\text{turnaround}} - T_{\text{burst}} = T_{\text{start}} - T_{\text{arrival}} \quad (\text{if non-preemptive})$$

### Scheduling Policies Overview Matrix

| Policy | Preemptive? | Core Decision Rule | Best Metric | Primary Failure Mode |
| :--- | :---: | :--- | :--- | :--- |
| **FIFO** | No | Run jobs in arrival order. | Simplicity. | **Convoy Effect**: Short jobs stuck behind long jobs. |
| **SJF** | No | Select ready job with shortest burst. | Turnaround (if $t_{\text{arr}} = 0$). | Long jobs arriving first block shorter new arrivals. |
| **SRTF / STCF**| **Yes** | Preempt if new job has shorter remaining time. | **Optimal Turnaround**. | Starvation of long jobs under high load. |
| **Round Robin**| **Yes** | Each process runs for 1 time quantum (Q). | **Optimal Response**. | Terrible turnaround for equal-length jobs. |

---

## 2. The 5-Job Numerical Benchmark & Calculations

Workload evaluated across all algorithms: P1(0, 3), P2(2, 6), P3(4, 4), P4(6, 5), P5(8, 2).

### 1. FIFO (First-Come, First-Served)
<div style="background: #f8fafc; border: 1px solid #cbd5e1; border-left: 3px solid #0284c7; border-radius: 4px; padding: 6px 12px 4px 12px; margin: 6px 0;">
<div style="font-size: 8pt; font-weight: 700; color: #475569; text-transform: uppercase; letter-spacing: 0.5px;">Gantt Chart: FIFO Execution (t = 0 to 20)</div>
<svg width="100%" height="44" viewBox="0 0 540 44" xmlns="http://www.w3.org/2000/svg" style="display:block; margin: 4px 0;"><rect x="0.0" y="1" width="81.0" height="24" fill="#e0f2fe" stroke="#0284c7" stroke-width="1.2" rx="2" ry="2"/><text x="40.5" y="16.5" font-family="Segoe UI, sans-serif" font-size="10.5" font-weight="700" fill="#0369a1" text-anchor="middle">P1</text><rect x="81.0" y="1" width="162.0" height="24" fill="#dcfce7" stroke="#16a34a" stroke-width="1.2" rx="2" ry="2"/><text x="162.0" y="16.5" font-family="Segoe UI, sans-serif" font-size="10.5" font-weight="700" fill="#15803d" text-anchor="middle">P2</text><rect x="243.0" y="1" width="108.0" height="24" fill="#fef3c7" stroke="#d97706" stroke-width="1.2" rx="2" ry="2"/><text x="297.0" y="16.5" font-family="Segoe UI, sans-serif" font-size="10.5" font-weight="700" fill="#b45309" text-anchor="middle">P3</text><rect x="351.0" y="1" width="135.0" height="24" fill="#f3e8ff" stroke="#9333ea" stroke-width="1.2" rx="2" ry="2"/><text x="418.5" y="16.5" font-family="Segoe UI, sans-serif" font-size="10.5" font-weight="700" fill="#7e22ce" text-anchor="middle">P4</text><rect x="486.0" y="1" width="54.0" height="24" fill="#ffe4e6" stroke="#e11d48" stroke-width="1.2" rx="2" ry="2"/><text x="513.0" y="16.5" font-family="Segoe UI, sans-serif" font-size="10.5" font-weight="700" fill="#be123c" text-anchor="middle">P5</text><line x1="0.0" y1="25" x2="0.0" y2="29" stroke="#64748b" stroke-width="1.2"/><text x="0.0" y="39" font-family="Cascadia Code, Consolas, monospace" font-size="9" font-weight="600" fill="#334155" text-anchor="start">0</text><line x1="81.0" y1="25" x2="81.0" y2="29" stroke="#64748b" stroke-width="1.2"/><text x="81.0" y="39" font-family="Cascadia Code, Consolas, monospace" font-size="9" font-weight="600" fill="#334155" text-anchor="middle">3</text><line x1="243.0" y1="25" x2="243.0" y2="29" stroke="#64748b" stroke-width="1.2"/><text x="243.0" y="39" font-family="Cascadia Code, Consolas, monospace" font-size="9" font-weight="600" fill="#334155" text-anchor="middle">9</text><line x1="351.0" y1="25" x2="351.0" y2="29" stroke="#64748b" stroke-width="1.2"/><text x="351.0" y="39" font-family="Cascadia Code, Consolas, monospace" font-size="9" font-weight="600" fill="#334155" text-anchor="middle">13</text><line x1="486.0" y1="25" x2="486.0" y2="29" stroke="#64748b" stroke-width="1.2"/><text x="486.0" y="39" font-family="Cascadia Code, Consolas, monospace" font-size="9" font-weight="600" fill="#334155" text-anchor="middle">18</text><line x1="540.0" y1="25" x2="540.0" y2="29" stroke="#64748b" stroke-width="1.2"/><text x="540.0" y="39" font-family="Cascadia Code, Consolas, monospace" font-size="9" font-weight="600" fill="#334155" text-anchor="end">20</text></svg>
</div>

| Job | Arrival | Burst | Start | Completion | Delay Time ($T_{\text{start}} - T_{\text{arrival}}$) | Turnaround Time ($T_{\text{completion}} - T_{\text{arrival}}$) |
| :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **P1** | 0 | 3 | 0 | 3 | 0 - 0 = **0** | 3 - 0 = **3** |
| **P2** | 2 | 6 | 3 | 9 | 3 - 2 = **1** | 9 - 2 = **7** |
| **P3** | 4 | 4 | 9 | 13 | 9 - 4 = **5** | 13 - 4 = **9** |
| **P4** | 6 | 5 | 13 | 18 | 13 - 6 = **7** | 18 - 6 = **12** |
| **P5** | 8 | 2 | 18 | 20 | 18 - 8 = **10** | 20 - 8 = **12** |
| **Total** | | | | | **23** (Avg: 4.6) | **43** (Avg: 8.6) |

---

### 2. SJF (Shortest Job First — Non-Preemptive)
<div style="background: #f8fafc; border: 1px solid #cbd5e1; border-left: 3px solid #0284c7; border-radius: 4px; padding: 6px 12px 4px 12px; margin: 6px 0;">
<div style="font-size: 8pt; font-weight: 700; color: #475569; text-transform: uppercase; letter-spacing: 0.5px;">Gantt Chart: SJF Non-Preemptive Execution (t = 0 to 20)</div>
<svg width="100%" height="44" viewBox="0 0 540 44" xmlns="http://www.w3.org/2000/svg" style="display:block; margin: 4px 0;"><rect x="0.0" y="1" width="81.0" height="24" fill="#e0f2fe" stroke="#0284c7" stroke-width="1.2" rx="2" ry="2"/><text x="40.5" y="16.5" font-family="Segoe UI, sans-serif" font-size="10.5" font-weight="700" fill="#0369a1" text-anchor="middle">P1</text><rect x="81.0" y="1" width="162.0" height="24" fill="#dcfce7" stroke="#16a34a" stroke-width="1.2" rx="2" ry="2"/><text x="162.0" y="16.5" font-family="Segoe UI, sans-serif" font-size="10.5" font-weight="700" fill="#15803d" text-anchor="middle">P2</text><rect x="243.0" y="1" width="54.0" height="24" fill="#ffe4e6" stroke="#e11d48" stroke-width="1.2" rx="2" ry="2"/><text x="270.0" y="16.5" font-family="Segoe UI, sans-serif" font-size="10.5" font-weight="700" fill="#be123c" text-anchor="middle">P5</text><rect x="297.0" y="1" width="108.0" height="24" fill="#fef3c7" stroke="#d97706" stroke-width="1.2" rx="2" ry="2"/><text x="351.0" y="16.5" font-family="Segoe UI, sans-serif" font-size="10.5" font-weight="700" fill="#b45309" text-anchor="middle">P3</text><rect x="405.0" y="1" width="135.0" height="24" fill="#f3e8ff" stroke="#9333ea" stroke-width="1.2" rx="2" ry="2"/><text x="472.5" y="16.5" font-family="Segoe UI, sans-serif" font-size="10.5" font-weight="700" fill="#7e22ce" text-anchor="middle">P4</text><line x1="0.0" y1="25" x2="0.0" y2="29" stroke="#64748b" stroke-width="1.2"/><text x="0.0" y="39" font-family="Cascadia Code, Consolas, monospace" font-size="9" font-weight="600" fill="#334155" text-anchor="start">0</text><line x1="81.0" y1="25" x2="81.0" y2="29" stroke="#64748b" stroke-width="1.2"/><text x="81.0" y="39" font-family="Cascadia Code, Consolas, monospace" font-size="9" font-weight="600" fill="#334155" text-anchor="middle">3</text><line x1="243.0" y1="25" x2="243.0" y2="29" stroke="#64748b" stroke-width="1.2"/><text x="243.0" y="39" font-family="Cascadia Code, Consolas, monospace" font-size="9" font-weight="600" fill="#334155" text-anchor="middle">9</text><line x1="297.0" y1="25" x2="297.0" y2="29" stroke="#64748b" stroke-width="1.2"/><text x="297.0" y="39" font-family="Cascadia Code, Consolas, monospace" font-size="9" font-weight="600" fill="#334155" text-anchor="middle">11</text><line x1="405.0" y1="25" x2="405.0" y2="29" stroke="#64748b" stroke-width="1.2"/><text x="405.0" y="39" font-family="Cascadia Code, Consolas, monospace" font-size="9" font-weight="600" fill="#334155" text-anchor="middle">15</text><line x1="540.0" y1="25" x2="540.0" y2="29" stroke="#64748b" stroke-width="1.2"/><text x="540.0" y="39" font-family="Cascadia Code, Consolas, monospace" font-size="9" font-weight="600" fill="#334155" text-anchor="end">20</text></svg>
</div>
* **Decision Trace**:
    * t=0: Only P1 ready → runs 0 → 3.
    * t=3: Only P2 arrived (at t=2) → runs to completion 3 → 9.
    * t=9: Ready queue has P3(4), P4(5), P5(2). Shortest is P5(2) → runs 9 → 11.
    * t=11: Ready: P3(4), P4(5). Shortest is P3(4) → runs 11 → 15.
    * t=15: P4(5) runs 15 → 20.

| Job | Arrival | Burst | Start | Completion | Delay Time | Turnaround Time |
| :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **P1** | 0 | 3 | 0 | 3 | 0 - 0 = **0** | 3 - 0 = **3** |
| **P2** | 2 | 6 | 3 | 9 | 3 - 2 = **1** | 9 - 2 = **7** |
| **P3** | 4 | 4 | 11 | 15 | 11 - 4 = **7** | 15 - 4 = **11** |
| **P4** | 6 | 5 | 15 | 20 | 15 - 6 = **9** | 20 - 6 = **14** |
| **P5** | 8 | 2 | 9 | 11 | 9 - 8 = **1** | 11 - 8 = **3** |
| **Total** | | | | | **18** (Avg: 3.6) | **38** (Avg: 7.6) |

---

### 3. SRTF / STCF (Shortest Remaining Time First — Preemptive)
<div style="background: #f8fafc; border: 1px solid #cbd5e1; border-left: 3px solid #0284c7; border-radius: 4px; padding: 6px 12px 4px 12px; margin: 6px 0;">
<div style="font-size: 8pt; font-weight: 700; color: #475569; text-transform: uppercase; letter-spacing: 0.5px;">Gantt Chart: SRTF Preemptive Execution (t = 0 to 20)</div>
<svg width="100%" height="44" viewBox="0 0 540 44" xmlns="http://www.w3.org/2000/svg" style="display:block; margin: 4px 0;"><rect x="0.0" y="1" width="81.0" height="24" fill="#e0f2fe" stroke="#0284c7" stroke-width="1.2" rx="2" ry="2"/><text x="40.5" y="16.5" font-family="Segoe UI, sans-serif" font-size="10.5" font-weight="700" fill="#0369a1" text-anchor="middle">P1</text><rect x="81.0" y="1" width="27.0" height="24" fill="#dcfce7" stroke="#16a34a" stroke-width="1.2" rx="2" ry="2"/><text x="94.5" y="16.5" font-family="Segoe UI, sans-serif" font-size="10.5" font-weight="700" fill="#15803d" text-anchor="middle">P2</text><rect x="108.0" y="1" width="108.0" height="24" fill="#fef3c7" stroke="#d97706" stroke-width="1.2" rx="2" ry="2"/><text x="162.0" y="16.5" font-family="Segoe UI, sans-serif" font-size="10.5" font-weight="700" fill="#b45309" text-anchor="middle">P3</text><rect x="216.0" y="1" width="54.0" height="24" fill="#ffe4e6" stroke="#e11d48" stroke-width="1.2" rx="2" ry="2"/><text x="243.0" y="16.5" font-family="Segoe UI, sans-serif" font-size="10.5" font-weight="700" fill="#be123c" text-anchor="middle">P5</text><rect x="270.0" y="1" width="135.0" height="24" fill="#dcfce7" stroke="#16a34a" stroke-width="1.2" rx="2" ry="2"/><text x="337.5" y="16.5" font-family="Segoe UI, sans-serif" font-size="10.5" font-weight="700" fill="#15803d" text-anchor="middle">P2</text><rect x="405.0" y="1" width="135.0" height="24" fill="#f3e8ff" stroke="#9333ea" stroke-width="1.2" rx="2" ry="2"/><text x="472.5" y="16.5" font-family="Segoe UI, sans-serif" font-size="10.5" font-weight="700" fill="#7e22ce" text-anchor="middle">P4</text><line x1="0.0" y1="25" x2="0.0" y2="29" stroke="#64748b" stroke-width="1.2"/><text x="0.0" y="39" font-family="Cascadia Code, Consolas, monospace" font-size="9" font-weight="600" fill="#334155" text-anchor="start">0</text><line x1="81.0" y1="25" x2="81.0" y2="29" stroke="#64748b" stroke-width="1.2"/><text x="81.0" y="39" font-family="Cascadia Code, Consolas, monospace" font-size="9" font-weight="600" fill="#334155" text-anchor="middle">3</text><line x1="108.0" y1="25" x2="108.0" y2="29" stroke="#64748b" stroke-width="1.2"/><text x="108.0" y="39" font-family="Cascadia Code, Consolas, monospace" font-size="9" font-weight="600" fill="#334155" text-anchor="middle">4</text><line x1="216.0" y1="25" x2="216.0" y2="29" stroke="#64748b" stroke-width="1.2"/><text x="216.0" y="39" font-family="Cascadia Code, Consolas, monospace" font-size="9" font-weight="600" fill="#334155" text-anchor="middle">8</text><line x1="270.0" y1="25" x2="270.0" y2="29" stroke="#64748b" stroke-width="1.2"/><text x="270.0" y="39" font-family="Cascadia Code, Consolas, monospace" font-size="9" font-weight="600" fill="#334155" text-anchor="middle">10</text><line x1="405.0" y1="25" x2="405.0" y2="29" stroke="#64748b" stroke-width="1.2"/><text x="405.0" y="39" font-family="Cascadia Code, Consolas, monospace" font-size="9" font-weight="600" fill="#334155" text-anchor="middle">15</text><line x1="540.0" y1="25" x2="540.0" y2="29" stroke="#64748b" stroke-width="1.2"/><text x="540.0" y="39" font-family="Cascadia Code, Consolas, monospace" font-size="9" font-weight="600" fill="#334155" text-anchor="end">20</text></svg>
</div>
* **Decision Trace**:
    * t=0 → 2: P1 runs (1 remaining). At t=2, P2 arrives (needs 6). P1(1) < P2(6) → P1 finishes at t=3.
    * t=3: P2 runs 3 → 4 (remaining: 6 → 5).
    * t=4: P3 arrives (needs 4). P3(4) < P2 remaining (5) → **PREEMPT P2!** P3 runs 4 → 6 (remaining: 2).
    * t=6: P4 arrives (needs 5). P3 remaining (2) is shortest → P3 finishes at t=8.
    * t=8: P5 arrives (needs 2). P5(2) < P2(5) and P4(5) → P5 runs 8 → 10 and finishes.
    * t=10: P2 and P4 both need 5. Tie-break: P2 arrived earlier → P2 runs 10 → 15.
    * t=15: P4 runs 15 → 20.

| Job | Arrival | Burst | Completion | Delay Time ($T_{\text{turnaround}} - T_{\text{burst}}$) | Turnaround Time ($T_{\text{completion}} - T_{\text{arrival}}$) |
| :---: | :---: | :---: | :---: | :---: | :---: |
| **P1** | 0 | 3 | 3 | 3 - 3 = **0** | 3 - 0 = **3** |
| **P2** | 2 | 6 | 15 | (15 - 2) - 6 = **7** | 15 - 2 = **13** |
| **P3** | 4 | 4 | 8 | (8 - 4) - 4 = **0** | 8 - 4 = **4** |
| **P4** | 6 | 5 | 20 | (20 - 6) - 5 = **9** | 20 - 6 = **14** |
| **P5** | 8 | 2 | 10 | (10 - 8) - 2 = **0** | 10 - 8 = **2** |
| **Total** | | | | **16** (Avg: 3.2) | **36** (Avg: 7.2) |

---

### 4. Round Robin (Q = 1)
* **Delays**: P1 = 1, P2 = 10, P3 = 9, P4 = 9, P5 = 5 → **Total Delay = 34** (Avg: 6.8).
* **Turnaround**: P1 = 4, P2 = 16, P3 = 13, P4 = 14, P5 = 7 → **Total Turnaround = 54** (Avg: 10.8).

---

## 3. Lottery Scheduling (Proportional Share)

* **Concept**: Allocates CPU time probabilistically using lottery tickets. Over time, CPU allocation converges deterministically to ticket ratios:
  $$P(\text{winning CPU}) = \frac{\text{Tickets held by Process } A}{\text{Total tickets in system}}$$
* **Slide Example**: Task A has 50 tickets (50% CPU), Task B has 15 tickets (15% CPU), Task C has 35 tickets (35% CPU). Total = 100 tickets.
* **Key Mechanisms**:
    * **Ticket Currency**: Users assign local tickets; OS converts them to global system tickets.
    * **Ticket Transfer**: A client loans tickets to a server process during an RPC request.
    * **Ticket Inflation**: A trusted process temporarily inflates tickets to boost priority.

---

## 4. Exam Traps & Calculation Rules

* **Trap 1: SJF vs. SRTF Preemption Decision**:
    * In non-preemptive SJF, once a job starts, it **cannot be interrupted** even if a 1 ms job arrives.
    * In preemptive SRTF, every new arrival triggers a comparison between **new job burst** vs. **current job REMAINING time**.
* **Trap 2: Tie-Breaking in Scheduling**:
    * When remaining times are equal (e.g., P2 and P4 both had 5 units left at t=10), the universal tie-breaker is **FIFO (arrival order)**.
* **Trap 3: Round Robin Quantum Sizing**:
    * Quantum **Too Small**: Context-switch overhead dominates; CPU throughput collapses.
    * Quantum **Too Large**: System degrades to FIFO; interactive response time collapses.