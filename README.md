# Quiz Leaderboard System

![Java 17](https://img.shields.io/badge/Java-17%2B-blue)
![Maven](https://img.shields.io/badge/Build-Maven-orange)
![JUnit 5](https://img.shields.io/badge/Testing-JUnit_5-green)

Welcome to the **Quiz Leaderboard System**, a production-grade Java application built to tackle a classic, real-world distributed systems challenge: consuming unreliable external API data, deduplicating it, aggregating scores, and cleanly submitting the final results.

This project was built from the ground up to be resilient, performant, and heavily documented—treating a simulation as if it were a mission-critical microservice in a production environment.

---

## 📌 The Problem Context & Objectives

In modern microservice architectures, data delivery is rarely perfect. Network retries, message broker behaviors, and asynchronous polling often result in the exact same data being delivered multiple times. 

For this project, the system interacts with an external "Validator" API representing a quiz show. The core objectives were:
1. **Poll the API exactly 10 times** while enforcing a strict, mandatory **5-second delay** between requests.
2. **Handle Duplicate Events**: Because the API returns overlapping subsets of data across the polls, the system must identify and discard duplicate events so no participant is double-counted.
3. **Aggregate & Rank**: Sum the scores for each participant, compute the total combined score across all users, and rank them in a descending leaderboard.
4. **Idempotent Submission**: Submit the final leaderboard exactly once back to the server.

---

## 🛠️ Key Engineering Concepts

- Idempotent event processing
- Lock-free concurrency (AtomicInteger, compareAndSet)
- O(n) aggregation with O(1) deduplication
- Resilient API polling with retry & backoff

---

## 🏗️ How the Objectives Were Achieved (System Functionalities)

To ensure this system could survive real-world edge cases, I broke the solution down into distinct, modular services coordinated by an **Orchestrator Pattern**. 

> **Core Philosophy:** Handled distributed duplicate events using idempotent processing with composite keys. Implemented retry logic, delay constraints, and deterministic aggregation ensuring O(n) performance.

Here is exactly how the system operates under the hood:

### 1. Robust API Polling (`ApiPollingService` & `RetryUtil`)
Instead of just firing off HTTP requests and hoping for the best, the system uses Java 11's built-in `java.net.http.HttpClient` to execute polls. 
- **Delay Enforcement**: The thread sleeps for exactly 5 seconds between polls to respect the rate limits.
- **Exponential Backoff**: If the network hiccups (e.g., a timeout or a 5xx server error), `RetryUtil` catches the failure and retries the request using an exponential backoff strategy (waiting 1s, then 2s, then 4s) to prevent overwhelming the server.

### 2. High-Performance Deduplication (`DeduplicationService`)
When dealing with overlapping API responses, processing an event twice corrupts the final score. 
- **Composite Keys**: The system generates a unique fingerprint for every event using the formula: `roundId + "|" + participant`. 
- **O(1) Lookups**: I used a thread-safe `ConcurrentHashMap.newKeySet()` to store these keys. As new events stream in, the system checks this set. If the key exists, the event is a duplicate and is instantly discarded. This guarantees that each scoring action is processed exactly once in linear `O(n)` time.

### 3. Score Aggregation (`AggregationEngine`)
Once the events are filtered, they flow into the aggregation engine. 
- Using a `ConcurrentHashMap<String, AtomicInteger>`, the system maps participant names to their running totals. 
- The use of `AtomicInteger` allows for lock-free, thread-safe score accumulation, meaning if we wanted to process polls concurrently in the future, the engine is already equipped to handle it without race conditions.

### 4. Exactly-Once Submission (`SubmissionService`)
Submitting the leaderboard multiple times could result in server rejection or corrupted state. 
- To guarantee the submission runs exactly once, I implemented a guard using `AtomicBoolean.compareAndSet(false, true)`. 
- Even if the `submit()` method is called by multiple threads simultaneously, only the absolute first thread will win the race and execute the HTTP POST request. All other attempts will be safely blocked.

---

## 🧠 Why the System Was Designed This Way

I intentionally avoided heavy frameworks like Spring Boot to keep the application lightweight, fast, and focused entirely on core Java concurrency and data structures. 

- **Config-Driven Architecture**: Every tunable parameter (URLs, timeouts, retry multipliers, delay lengths) is extracted into an `application.properties` file. This means operations teams can adjust the system behavior in production without recompiling code.
- **Separation of Concerns**: By splitting logic into `DeduplicationService`, `AggregationEngine`, and `LeaderboardService`, the code becomes highly testable. You can swap out the sorting algorithm or the deduplication strategy without touching the network polling logic.
- **Structured Logging**: Deep visibility is crucial in distributed systems. I configured SLF4J and Logback to print beautifully formatted, timestamped logs to the console while simultaneously maintaining an audit trail in a rolling file (`logs/qls.log`).

---

## 🧗 Challenges Faced & Overcome

Building integrations against black-box external APIs always comes with surprises. Here are the two biggest hurdles I navigated:

### Challenge 1: The "Silent" Duplicates
**The Issue:** When you fetch 10 overlapping polls, the sheer volume of duplicate data can silently bloat memory if you store full `QuizEvent` objects in memory just to check for uniqueness.
**The Solution:** Instead of hashing entire objects, the system extracts the lightweight `roundId + participant` string and stores *only* that in the HashSet. This drastically reduces the memory footprint while maintaining `O(1)` validation speed.

### Challenge 2: Unpredictable API Schemas
**The Issue:** The assignment documentation stated that the submission API would return a JSON object with fields like `isCorrect` and `expectedTotal`. However, during live testing against the actual API gateway, the server responded with a completely different undocumented schema: `{"regNo":"...", "totalPollsMade":21, "attemptCount":3}`. Because the Java parser (Jackson) couldn't find the documented fields, it defaulted them to `false` and `0`, which temporarily made the system look like it failed!
**The Solution:** I treated this like a production incident. I intercepted the raw HTTP response, analyzed the real-world JSON schema being returned by the vendor, and refactored the `SubmissionResult` POJO to match reality rather than the outdated documentation. The system now perfectly digests the actual server metrics.

---

## 📊 Performance & Complexity Analysis

The entire pipeline was optimized to ensure that processing time is bound strictly by network latency, not CPU or Memory.

| Operation | Time Complexity | Space Complexity |
|---|---|---|
| **API Polling** | `O(P)` (P = poll count) | `O(E)` (E = total raw events) |
| **Deduplication** | `O(E)` | `O(U)` (U = unique events) |
| **Aggregation** | `O(U)` | `O(K)` (K = unique participants) |
| **Leaderboard Sort**| `O(K log K)` | `O(K)` |
| **Overall** | **`O(E + K log K)`** | **`O(E)`** |

*Note: The dominant cost is the mandatory 5-second polling delay (45 seconds total). In-memory deduplication and sorting for thousands of records takes less than 10 milliseconds.*

---

## 🧪 Comprehensive Testing

I implemented a robust suite of **31 JUnit 5 Tests** covering:
- **Edge Cases**: How the system handles empty arrays, null inputs, and payloads containing 100% duplicate data.
- **Thread Safety**: Multithreaded bombardment tests validating that the `ConcurrentHashMap` and `AtomicBoolean` locks prevent race conditions.
- **Integration**: An `EndToEndTest` that feeds 3 simulated, overlapping API responses through the entire pipeline to verify that deduplication, math, and sorting work harmoniously.

---

## 🚀 How to Run the Application

### Prerequisites
- **Java 17** or higher
- **Maven 3.8+** 

### Execution
To run the full pipeline (which takes ~50 seconds due to the API delay constraint):
```bash
mvn clean compile exec:java
```

### Expected Output
The console will output a highly structured trace of the execution, concluding with a cleanly formatted ASCII leaderboard and the server's submission receipt:
```text
╔══════════════════════════════════════════════════╗
║              FINAL LEADERBOARD                  ║
╠══════╦═══════════════════════╦══════════════════╣
║ Rank ║ Participant           ║ Total Score      ║
╠══════╬═══════════════════════╬══════════════════╣
║    1 ║ Diana                 ║              470 ║
║    2 ║ Ethan                 ║              455 ║
║    3 ║ Fiona                 ║              440 ║
╠══════╩═══════════════════════╬══════════════════╣
║         TOTAL COMBINED SCORE  ║             1365 ║
╚═══════════════════════════════╩══════════════════╝

╔══════════════════════════════════════════════════╗
║              SUBMISSION RESULT                  ║
╠══════════════════════════════════════════════════╣
║  RegNo:          RA2311033010085                
║  Total Polls:    21                             
║  Attempt Count:  4                              
║  Submitted:      1365                           
╚══════════════════════════════════════════════════╝
```

### Running Tests
To run the test suite:
```bash
mvn clean test
```
