# MindClash

MindClash is a real-time multiplayer guessing game built in Java using **TCP Sockets**, **multi-threading**, and **Java Swing**. Players can host a tournament lobby, join an existing game over a local network or `localhost`, configure game modes and round rules, and compete on a live leaderboard.

---

## Features

* **Host & Join Flow:** The first player to host starts an embedded server on an available port (`12345`–`12354`) and shares their host code (`IP:Port`) with other players.
* **Two Game Modes:**
  * **Word Mode (`WORD`):** Guess a hidden word within the round timer.
  * **Number Mode (`NUMBER`):** Guess a target number between `1` and `100` with `Too Low!` / `Too High!` hints and strict validation rejecting non-numbers or out-of-range inputs.
* **Configurable Tournaments:** The host can customize the round timer duration, total number of rounds, and game mode before starting.
* **Lobby & Readiness System:** Supports up to `10` players, enforces a minimum of `2` players to start, and resets ready states when settings change or a tournament ends.
* **Live Leaderboard & Round Timers:** Tracks cumulative scores across rounds and tournaments while broadcasting per-round countdowns.
* **Graceful Disconnect & Shutdown Handling:** Notifies players when someone leaves and cleanly shuts down active sessions if the host disconnects.

---

## Project Structure

```text
MindClash/
├── .vscode/          # VS Code Java project settings
├── assets/           # Application icons and logo (icon.ico, icon.png, logo.png)
├── bin/              # Compiled .class files
├── build/            # JAR manifest and Launch4j configuration
├── dist/             # Distributable binaries (MindClash.jar, MindClash.exe)
├── installer/        # Inno Setup script and Windows installer (MindClash_Setup.exe)
├── lib/              # External library JARs (if any)
├── src/              # Java source files
│   ├── GameServer.java
│   ├── ClientHandler.java
│   └── GameClient.java
└── README.md
```

* `src/GameServer.java` — Manages the `ServerSocket`, lobby capacity, host settings, round/timer loop, guess checking, scoring, and broadcasts.
* `src/ClientHandler.java` — Runs a dedicated thread per connected client to process commands (`GUESS:`, `READY`, `START_GAME`, `SETTINGS:`, `DISCONNECT`) and handle disconnections.
* `src/GameClient.java` — Provides the Swing GUI (startup menu, game arena, live feed, timer display, and rankings) and runs a background socket listener thread.
* `assets/` — Application icons (`icon.ico`, `icon.png`) and branding (`logo.png`).

---

## How to Compile and Run

### 1. Compile the Source Files
Open a terminal in the project root (`MindClash`) and compile all classes into `bin/`:

```bash
javac -encoding UTF-8 -d bin src/*.java
```

### 2. Run the Application
Launch the Swing client (hosting a game automatically starts the embedded server):

```bash
java -cp bin GameClient
```

### 3. Package as a Runnable JAR (Optional)
Create `dist/MindClash.jar` using the manifest in `build/Manifest.txt`:

```bash
jar cfm dist/MindClash.jar build/Manifest.txt -C bin . -C assets .
```