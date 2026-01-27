# TripAdvisor_Clone: Distributed Hotel Review System

> **University Project, Laboratory III**
> **Network Computing & Distributed Systems Architecture**
> A pure Java implementation of a review platform featuring concurrent TCP handling, UDP Multicast notifications, and dynamic ranking algorithms.

| Info | Details |
| :--- | :--- |
| **👤 Author** | **Giovanni Del Bianco** |
| **🛠️ Tech Stack** | **Java 8+**, **Java Sockets (TCP/UDP)**, **Multithreading**, **JSON.simple** |
| **💻 Dev Environment** | **Eclipse IDE**, Standard Java Libraries (No high-level frameworks) |
| **🧠 Key Concepts** | **Client-Server Architecture**, **Thread Pools**, **Synchronization**, **Multicast Communication**. |
| **🎯 Goal** | Build a scalable system to manage hotel reviews, calculate real-time local rankings, and push asynchronous notifications to connected users. |

---

## 🧠 Purpose and Motivation

### The Challenge: Beyond Static Data

Modern review platforms like *TripAdvisor* require more than just a database of static information. They must handle concurrent user interactions, ensure data consistency across multiple access points, and provide real-time feedback when trends change.

This project, **TripAdvisor_Clone** (internally known as *Hotelier*), was developed to address these engineering challenges without relying on high-level web frameworks (like Spring or Jakarta EE). The goal was to build the underlying distributed infrastructure **from scratch** using Java's core networking capabilities.

The project tackles three fundamental problems in distributed systems:

1.  **Concurrency Management:** The server must handle multiple clients performing different actions (login, reviewing, searching) simultaneously without blocking resources or corrupting data files.
2.  **Dynamic Ranking Algorithm:** Hotel rankings are not static; they are recalculated periodically based on complex criteria (quality, quantity, and recency of reviews).
3.  **Real-Time Push Notifications:** When a local ranking changes (e.g., a hotel in "Roma" becomes #1), all interested active users must be notified immediately without needing to refresh their client manually.

### The Solution: A Hybrid Network Architecture

To solve these problems, the system implements a hybrid communication model:

*   **TCP (Reliable Stream):** Used for critical user operations where data integrity is paramount, such as **User Registration**, **Login**, and **Submitting Reviews**. A persistent connection is maintained for the session duration.
*   **UDP Multicast (Efficient Broadcasting):** Used for the "Publish-Subscribe" notification system. The server broadcasts ranking updates to a multicast group, allowing all listening clients to receive updates instantly with minimal network overhead.

### Why this matters

This repository demonstrates a deep understanding of **low-level networking** and **multi-threaded programming**. It showcases how to manually implement:
*   A **Thread-safe Server** using `Executors` and `Synchronized Maps`.
*   A **Custom Persistence Layer** using JSON files (`Hotels.json`, `utenti.json`) to store state between restarts.
*   A **Keep-Alive mechanism** combined with an asynchronous notification listener on the Client side.

---

## 🏗️ System Architecture

The project implements a **Distributed Client-Server Architecture** designed to ensure consistency in data management while providing real-time responsiveness to connected users. The system is composed of three logical layers: the **Server Backend**, the **Client Frontend**, and the **Persistence Layer**.

### 1. The Server Core (`HotelierServerMain`)
The server acts as the centralized orchestrator. It is designed to be **Multi-threaded** and **Thread-safe** to handle concurrent requests without data corruption.

*   **Connection Handling (TCP):** The server listens on a specific port (config: `10000`) and uses a `CachedThreadPool` (or Fixed, based on `maxUtenti`) to spawn a dedicated `GestoreUtente` thread for every connected client. This ensures that a slow client does not block the entire system.
*   **Ranking Engine (Background Task):** A specialized `ScheduledExecutorService` runs the `ThreadAggiornamentoRanking` task periodically. It recalculates the local ranking for every city based on the algorithm (Quality, Quantity, Recency).
*   **Notification Broadcaster (UDP):** When the ranking logic detects a change in the #1 Hotel of a city, it triggers a **Multicast UDP** message to a specific group IP (config: `239.0.0.1`), effectively implementing a Publish-Subscribe pattern.

### 2. The Client (`HotelierCustomerClientMain`)
The client is a CLI (Command Line Interface) application that manages user interaction through two parallel execution flows:

*   **Main Thread (Interaction):** Handles the command loop (Login, Search, Review), reads user input via `Scanner`, and sends synchronous requests to the Server via TCP `Socket`.
*   **Notification Thread (Background):** A separate thread (`NotificationThread`) constantly listens on the Multicast Socket. It intercepts UDP packets regarding ranking updates and stores them in a local `notificationMap` for the user to view asynchronously.

### 3. Data Persistence & Configuration
The system avoids hardcoded values by using JSON files for both configuration and data storage, leveraging the `json-simple` library.

*   **Configuration:** `server-config.json` and `client-config.json` allow dynamic setup of ports, IPs, and timeouts without recompiling code.
*   **Database:**
    *   `Hotels.json`: Stores static hotel info (name, services) and dynamic info (scores, current ranking).
    *   `utenti.json`: Stores user credentials, badge levels, and review history.
    *   `[HotelName]_reviews.json`: To maintain scalability, reviews are often sharded or stored in relation to the hotel object structure.

### 📁 Repository Structure

Based on the development environment (Eclipse/VS Code), the project is structured as follows:

```text
TripAdvisor_Clone/
├── src/
│   ├── client/
│   │   ├── HotelierCustomerClientMain.java   # Client Entry Point & Logic
│   │   └── (Inner Classes: NotificationThread)
│   └── server/
│       ├── HotelierServerMain.java           # Server Entry Point
│       ├── Badge.java                        # Enum for User Experience Levels
│       └── (Inner Classes: HotelInfo, UtenteInfo, Review, GestoreUtente)
├── client-config.json                        # Client network settings
├── server-config.json                        # Server network settings & constraints
├── Hotels.json                               # Main Database for Hotel Data
├── utenti.json                               # User Database
└── Jar file/                                 # Compiled Executables
    ├── Hotelier_Client_Main.jar
    ├── Hotelier_Server_Main.jar
    └── json-simple-1.1.jar                   # Dependency
```

---

## ✨ Key Features

The application provides a comprehensive set of features mirroring a real-world review system, split between User Capabilities and System Logic.

### 👤 User Functionalities
*   **Secure Authentication:** Registration and Login system with password verification.
*   **Targeted Search:** Users can search for specific hotels by name/city or retrieve a ranked list of all hotels in a specific location (`searchAllHotels`).
*   **Detailed Reviewing:** Users can submit structured reviews covering 5 distinct categories: *Cleaning, Position, Services, Quality, Price*.
*   **Experience Badges:** A gamification system that awards badges based on user activity (e.g., *Recensore*, *Contributore Super*).
*   **Async Notifications:** Users can view the latest "Top Hotel" changes for cities they are interested in without polling the server.

### ⚙️ System Capabilities
*   **Concurrent Session Management:** Handles multiple users simultaneously using a dynamic Thread Pool (`ExecutorService`).
*   **Data Consistency:** Uses `Synchronized` maps and methods to prevent race conditions when multiple users review the same hotel at the same time.
*   **Fault Tolerance:** JSON-based persistence ensures that if the server restarts, user data, reviews, and hotel stats are automatically reloaded.
*   **Double-Check Logic:** Implements checks to prevent spam (e.g., users cannot review the same hotel twice in the same day).

---

## 🧠 Deep Dive: The Ranking Algorithm

One of the core components of the `HotelierServer` is the sophisticated algorithm used to rank hotels within a city. Unlike simple average calculations, the ranking engine considers three weighted factors to determine the "Quality Score":

1.  **Quality (Weighted Average):** The global score given by users, but weighted by the **Recency** of the review.
2.  **Recency (Time Decay):** Newer reviews have a higher impact than older ones.
    *   *Recent reviews* (>66% freshness factor) get a **1.5x multiplier**.
    *   *Old reviews* (<33% freshness factor) get a **0.5x multiplier**.
3.  **Quantity (Confidence):** A multiplier adjusts the final score based on the volume of reviews.
    *   *Few reviews* (<5) result in a penalty (**0.8x**), reflecting lower statistical confidence.
    *   *Many reviews* (>20) result in a boost (**1.2x**), reflecting high reliability.

The server runs a background thread (`ThreadAggiornamentoRanking`) that periodically:
1.  Iterates through all hotels in a city.
2.  Recalculates this weighted score.
3.  Sorts the list.
4.  If the **#1 Hotel changes**, it triggers a UDP Multicast event.

> **Why this matters:** This approach prevents a new hotel with one lucky 5-star review from instantly overtaking an established hotel with hundreds of solid 4.5-star reviews.

---

## 🛠️ Tech Stack & Dependencies

The project is built entirely in **Java**, prioritizing manual implementation of network protocols over using high-level frameworks.

*   **Language:** Java (JDK 8 or higher required).
*   **Core Libraries:**
    *   `java.net.*` (Socket TCP, MulticastSocket UDP, InetAddress).
    *   `java.util.concurrent.*` (Executors, ScheduledThreadPool, Synchronization).
    *   `java.io.*` / `java.nio.*` (File handling, Streams).
*   **External Dependencies:**
    *   **JSON.simple**: Used for parsing and generating JSON configuration and data files. (Included in `Jar file/json-simple-1.1.jar`).
*   **Development Tools:** Eclipse IDE / VS Code.

---

## 🚀 Installation and Execution

### Prerequisites
1.  Ensure you have **Java Development Kit (JDK)** installed (run `java -version` to check).
2.  Clone this repository to your local machine.

### Configuration
Before running, you can customize the network settings in the JSON files located in the root directory:
*   `server-config.json`: Set the TCP port, Multicast IP/Port, and the ranking update interval.
*   `client-config.json`: Ensure the `port` matches the server's TCP port.

### How to Run (via Command Line)

Since the project includes external JARs (`json-simple`), you need to include the classpath when running.

**1. Start the Server**
Open a terminal in the project root and run:
```bash
# If running the pre-compiled JAR (Recommended)
java -cp "Jar file/json-simple-1.1.jar;Jar file/Hotelier_Server_Main.jar" server.HotelierServerMain

# OR, if compiling from source
javac -cp "Jar file/json-simple-1.1.jar" -d bin src/server/*.java
java -cp "bin;Jar file/json-simple-1.1.jar" server.HotelierServerMain
```

**2. Start the Client**
Open a **new** terminal window (you can open multiple terminals to simulate multiple users):
```bash
# If running the pre-compiled JAR
java -cp "Jar file/json-simple-1.1.jar;Jar file/Hotelier_Client_Main.jar" client.HotelierCustomerClientMain

# OR, if compiling from source
javac -cp "Jar file/json-simple-1.1.jar" -d bin src/client/*.java
java -cp "bin;Jar file/json-simple-1.1.jar" client.HotelierCustomerClientMain
```

> **Note:** On Linux/Mac systems, replace the separator `;` with `:` in the classpath (e.g., `-cp "bin:Jar file/..."`).

---

## 🕹️ CLI User Guide

Once the client is running, you can interact with the system using the following commands.

| Command | Parameters | Description |
| :--- | :--- | :--- |
| **`register`** | `username`, `password` | Create a new account. |
| **`login`** | `username`, `password` | Log in to access full features. |
| **`searchHotel`** | `HotelName`, `City` | View details and scores of a specific hotel. |
| **`searchAllHotels`** | `City` | List all hotels in a city, sorted by rank. |
| **`insertReview`** | *(Interactive Prompt)* | Start the guided review process (req. Login). |
| **`showMyBadges`** | *None* | Display your current experience level (req. Login). |
| **`showFirstRanked`** | `City` (or `All`) | Check the current #1 Hotel from notifications. |
| **`logout`** | *None* | End the session. |
| **`man`** | *None* | Show the help manual. |

---

## 📜 License

This project is released under the **MIT License**.
You are free to use, modify, and distribute this code for educational or commercial purposes, provided that attribution is given to the original author.

See the [LICENSE](./LICENSE) file for more details.