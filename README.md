## ESCOM Party — Android Board-Game (English)

ESCOM Party is an Android party-board game inspired by Mario Party and themed around the ESCOM engineering program. Players compete in short minigames, collect points, and can play together locally or over a multiplayer channel.

This README provides a concise overview of the repository, architecture, core systems, and how to build and run the app.

**Highlights**
- Kotlin + Jetpack Compose UI
- Feature-oriented screens and ViewModels
- Event-based multiplayer contract (swap easily between local, Bluetooth or network)
- Modular minigames (first: "Compiler Dice" Simon-like minigame)

## Repository layout

```
ESCOM-Party-escom/
├── app/                       # Android client (Kotlin + Compose)
│   ├── src/main/
│   │   ├── java/com/escom/party/
│   │   │   ├── model/          # Data classes: Player, GameEvent, MinigameState
│   │   │   ├── network/        # Multiplayer interface and implementations
│   │   │   ├── ui/             # Screens, theme, components
│   │   │   └── minigames/      # Minigame implementations (compilador_dice/ ...)
│   └── build.gradle.kts
├── build.gradle.kts
└── settings.gradle.kts
```

## Architecture overview

The codebase follows a simple separation of concerns that keeps gameplay logic testable and network-agnostic:

- Model: immutable data classes under `model/` (`Player`, `GameEvent`, etc.)
- Minigames: self-contained feature modules that only emit/consume `GameEvent`s
- Multiplayer contract: `MultiplayerManager` interface exposes `incomingEvents` (Flow) and `connectedPlayers` (StateFlow)
- UI: Jetpack Compose screens observe ViewModel state and send local intents

This design allows swapping the multiplayer transport without touching minigame or UI code.

### Multiplayer contract

The project defines a single interface for multiplayer interactions. Implementations include a local loopback for development and can be replaced with Bluetooth, Wi‑Fi Direct, or a networked manager.

Key responsibilities:

- `incomingEvents`: a `Flow<GameEvent>` of remote or local events
- `connectedPlayers`: `StateFlow<List<Player>>` with lobby state
- `sendEvent(GameEvent)`: publish a local action to other peers
- `disconnect()`: clean up transport

ViewModels depend on this interface rather than concrete implementations.

## Core features

**Lobby & navigation**
- `MainActivity` sets up the theme and navigation host with routes: Menu, Lobby, and each minigame screen.
- `LobbyScreen` shows connected players, host flag, and a ready/start flow.

**Minigames**
- Minigames are implemented under `minigames/` and communicate only via `GameEvent` objects.
- The first implemented minigame is `compilador_dice` — a Simon-like memory game with 4 colored buttons.

Compiler Dice — short summary:
- 4-button grid (Red, Green, Blue, Yellow)
- Machine phase: play a sequence of flashes
- Player phase: repeat the sequence
- Progress through rounds; 10 rounds = win
- Multiplayer-safe: each button tap is emitted as a `MinigameAction` event and processed identically whether it originated locally or from the network

Example event flow (pseudocode):

```kotlin
// Local player taps the button
multiplayerManager.sendEvent(GameEvent.MinigameAction(...))
processButtonTap(index) // same logic for remote events
```

**Networking implementations**
- `LocalMultiplayerManager`: loopback transport used for single-device testing
- `BluetoothMultiplayerManager` (planned): drop-in replacement for local wireless play

## Dependencies

Minimal set used by the project:

```kotlin
androidx.compose.ui:ui
androidx.compose.material3:material3
androidx.navigation:navigation-compose
org.jetbrains.kotlinx:kotlinx-coroutines-android
org.jetbrains.kotlinx:kotlinx-serialization-json
```

No DI framework or Room is required in the initial iteration — ViewModels are instantiated manually and state is kept in memory.

## Build & run

From the repository root:

```bash
# Build
./gradlew build

# Install debug build on a connected device or emulator
./gradlew installDebug

# Or use Android Studio to run the app
```

## Project status

What works today:
- Core UI navigation and theme
- Lobby and local multiplayer loopback
- `Compiler Dice` minigame with local and event-driven multiplayer support

Planned / not yet implemented:
- Bluetooth / Wi‑Fi Direct transport implementation
- Persistent storage for players and scores
- Additional minigames and polish (sound, animations)

## Contributing & next steps

- Add new minigame under `app/src/main/java/com/escom/party/minigames/` and follow the `GameEvent` contract
- Implement a new `MultiplayerManager` and register it in `MultiplayerModule` to change transport
- Consider integrating Hilt and Room once persistent leaderboards or complex injection are required

If you want, I can also:
- produce a short CONTRIBUTING.md with guidelines
- scaffold a Bluetooth transport using Nearby or classic Bluetooth

---

If you'd like any section expanded (API examples, file links, or a Spanish translation), tell me which parts to include.

