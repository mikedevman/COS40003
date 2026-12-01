# [LEC 01] Introduction to Concurrent Programming | COS40003 Exam Reference

> **Quick Summary**: 
>
> * **Concurrency**: Observer/software viewpoint — tasks appear simultaneous (developed on single CPU via time-sharing).
> * **Parallelism**: Hardware/system viewpoint — tasks physically execute at the exact same physical instant (multi-core, GPU).
> * **Distributed**: Autonomous nodes with private memory communicating solely via network message passing.

---

## 1. Quick Reference & Comparison Matrices

### Concurrency vs. Parallelism

| Dimension | Concurrent Computing | Parallel Computing |
| :--- | :--- | :--- |
| **Perspective** | **Observer / User Viewpoint**: Tasks appear to make progress simultaneously. | **System / Hardware Viewpoint**: Instructions physically execute at the exact same physical instant. |
| **Hardware** | Developed on **single-CPU** architectures using software time-slicing. | Requires **multi-core CPUs, multiprocessors, or GPUs**. |
| **Execution Model** | **Time-Sharing**: Context switching gives the illusion of parallelism. Requires concurrency control. | **Task Decomposition**: Computation is split into independent subtasks run simultaneously across cores and merged. |
| **Primary Goal** | Minimize response time, handle asynchronous events, maximize resource utilization. | Maximize computational throughput, minimize execution runtime for large compute workloads. |

### Parallel vs. Distributed Computing

| Criterion | Parallel Computing | Distributed Computing |
| :--- | :--- | :--- |
| **Memory Space** | **Shared Memory**: All processors access a unified address space. | **Private / Local Memory**: Each node possesses isolated physical memory. |
| **Communication** | Direct memory reads/writes (pointers, shared variables). | **Network Message Passing** (sockets, RPC, message queues). |
| **Failure Scope** | Memory or processor failure crashes the entire system. | Independent node failure; partial failures must be tolerated. |
| **Examples** | Multi-core CPUs, symmetric multiprocessors (SMP), GPUs. | Compute clusters, web microservices, cloud datacenters. |

---

## 2. Distributed Paradigms Taxonomy

```
                     Distributed Computing
                               │
         ┌─────────────────────┼─────────────────────┐
         ▼                     ▼                     ▼
 Cluster Computing       Grid Computing        Cloud Computing
 (Homogeneous, LAN)   (Heterogeneous, WAN)    (Utility / Service)
                                                     │
                                                     ▼
                                              Edge / Fog Computing
                                              (Near IoT / Sensors)
```

| Paradigm | Architecture | Physical Location | Core Characteristic / Purpose |
| :--- | :--- | :--- | :--- |
| **Cluster** | **Homogeneous** (identical hardware, OS, network) | **Collocated** (same rack, room, or LAN) | Low-cost commodity PCs acting as a single high-performance computer. |
| **Grid** | **Heterogeneous** (diverse OSs, hardware, networks) | **Geographically Dispersed** (WAN / Internet) | Loosely coupled autonomous systems collaborating on massive batch tasks. |
| **Cloud** | Centralized virtualized infrastructure | Distributed global datacenters | **Hides computation details**; delivers utility computing on demand (IaaS, PaaS, SaaS). |
| **Edge / Fog** | Distributed small-scale compute nodes | **Co-located near data sources** (IoT devices) | Processes data close to sensors to **minimize latency** and **prevent bandwidth saturation**. |

### Cloud Service Tiers
* **IaaS (Infrastructure as a Service)**: Raw compute virtual machines, storage, networking (e.g., AWS EC2, GCP Compute Engine).
* **PaaS (Platform as a Service)**: Development runtime environment, managed databases, automated deployment (e.g., Heroku, Elastic Beanstalk).
* **SaaS (Software as a Service)**: End-user application software running in the cloud (e.g., Gmail, Microsoft 365, Google Docs).

---

## 3. Core Mechanics & Paradigms

1. **Parallel Task Decomposition**:
    * A large computational task is partitioned into N similar, independent subtasks.
    * Subtasks execute concurrently across N physical hardware processing elements.
    * Results from all subtasks are synchronized and merged upon completion.
2. **Concurrency Control Challenges**:
    * **Race Conditions**: Non-deterministic execution order causing data corruption when accessing shared resources.
    * **Deadlocks**: Two or more tasks permanently blocked waiting for resources held by each other.
    * **Starvation**: A runnable task is perpetually denied CPU time by greedy or higher-priority tasks.

---

## 4. Exam Traps & Common Fallacies

* **Trap 1: "Is multi-threading always parallel?"**
    * **NO**. On a single-core CPU, multi-threading is purely **concurrent** (time-sliced), not parallel. Parallelism requires multiple physical execution cores.
* **Trap 2: "Why use Edge/Fog computing when Cloud computing already exists?"**
    * Cloud datacenters introduce high round-trip network latency and massive WAN bandwidth costs. For real-time applications (autonomous driving, industrial robotics, sensor analytics), processing must occur at the **Edge** (near the device).
* **Trap 3: Cluster vs. Grid distinction**:
    * *Cluster*: **Homogeneous + Collocated** (identical machines in a single room).
    * *Grid*: **Heterogeneous + Dispersed** (different machines across different organizations).