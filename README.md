# Snake Chase

[![Kotlin Multiplatform](https://img.shields.io/badge/Kotlin-Multiplatform-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/docs/multiplatform.html)
![Compose Multiplatform](https://img.shields.io/badge/Compose-Multiplatform-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Android](https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Desktop](https://img.shields.io/badge/Desktop-JVM-E76F00?style=for-the-badge&logo=openjdk&logoColor=white)
![Web](https://img.shields.io/badge/Web-Kotlin%2FWasm-654FF0?style=for-the-badge&logo=webassembly&logoColor=white)
![License](https://img.shields.io/badge/License-Apache%202.0-blue?style=for-the-badge)

**Snake, turned inside out.** You are the glowing orb, and the snake is hunting you. Survive, graze
past it for points, and clear five hand-painted worlds. Or duel a friend live:
**3 rounds · roles flip · best chase wins**, phone against browser against desktop.

### ▶ Play it now in your browser: **https://snake-chase01.web.app**

### ⬇ Or install it: Snake Chase v1.0.1

| Platform | Download | Install |
| --- | --- | --- |
| 🤖 **Android** 7.0+ | [**SnakeChase-1.0.1-android.apk**](https://github.com/hamdansalifupolibu/snake-chase-kmp/releases/download/v1.0.1/SnakeChase-1.0.1-android.apk) (28 MB) | Open it on the phone and allow installing from this source. |
| 🪟 **Windows** 10/11 | [**SnakeChase-1.0.1-windows.msi**](https://github.com/hamdansalifupolibu/snake-chase-kmp/releases/download/v1.0.1/SnakeChase-1.0.1-windows.msi) (118 MB) | Double-click. No admin needed. If SmartScreen warns: *More info → Run anyway*. |
| 🍎 **macOS** (Apple Silicon) | [**SnakeChase-1.0.1-macos.dmg**](https://github.com/hamdansalifupolibu/snake-chase-kmp/releases/download/v1.0.1/SnakeChase-1.0.1-macos.dmg) (129 MB) | Drag to Applications, then the first time *right-click → Open*. |
| 🐧 **Linux** (Debian/Ubuntu) | [**SnakeChase-1.0.1-linux.deb**](https://github.com/hamdansalifupolibu/snake-chase-kmp/releases/download/v1.0.1/SnakeChase-1.0.1-linux.deb) (99 MB) | `sudo apt install ./SnakeChase-1.0.1-linux.deb` |
| 📱 **iPhone / iPad** | Play the [web version](https://snake-chase01.web.app) in Safari | The shared code also compiles for iOS (checked in CI on every push). |

<sub>All files and release notes: [Releases → v1.0.1](../../releases/tag/v1.0.1). Judge edition: everything is unlocked, and the ⚖ button (top right of the menu) opens the judge tools.</sub>

📄 **Read:** [Essay](ESSAY.md) · [Devlog](DEVLOG.md) · [Architecture](ARCHITECTURE.md) ·
[Technical decisions](TECH_DECISIONS.md) · [Credits](CREDITS.md)

### 🎥 Watch the 5-minute demo

<p align="center">
  <a href="https://youtu.be/MijdZmstjFg">
    <img src="docs/media/video-thumbnail.jpg" width="85%" alt="Snake Chase demo video on YouTube (4:59): click to watch">
  </a>
  <br>
  <sub><b>Click to watch on YouTube</b> (4:59, unlisted) · <a href="https://youtu.be/MijdZmstjFg">youtu.be/MijdZmstjFg</a></sub>
</p>

> **For the best picture:** the video was uploaded in 4K. If it looks soft, open
> **⚙ Settings → Quality** in the YouTube player and pick **1080p or higher**.
>
> **Since the video:** it was recorded before the last round of play testing and says "about 139
> tests". That round brought smarter snakes (route planning around cover, twin snakes that hunt as a team,
> no passing through bars or creatures), stars that count revives, gentler teleporters and a lighter
> Easy Tundra. The suite is now **158 tests**, run on desktop, Android and in the browser. See the
> [commit history](../../commits/main) for each fix.

**The same game on every screen:** web, desktop and Android, from one codebase.

<table>
  <tr>
    <td width="33%" align="center"><img src="docs/media/web-home.jpg" width="100%" alt="Home screen in the browser (Kotlin/Wasm)"><br><sub><b>Web</b> · Kotlin/Wasm in the browser</sub></td>
    <td width="33%" align="center"><img src="docs/media/desktop-home.jpg" width="100%" alt="Home screen in the desktop app (JVM)"><br><sub><b>Desktop</b> · JVM app on Windows</sub></td>
    <td width="33%" align="center"><img src="docs/media/mobile-home.jpg" width="100%" alt="Home screen on an Android phone"><br><sub><b>Android</b> · native app on a phone</sub></td>
  </tr>
</table>

<table>
  <tr>
    <td width="33%" align="center"><img src="docs/media/web-loading-screen.jpg" width="100%" alt="Web loading screen: the snake grows as the game loads"><br><sub><b>Web</b> · Loading: the snake grows as the game loads</sub></td>
    <td width="33%" align="center"><img src="docs/media/desktop-caught-revive.jpg" width="100%" alt="Caught: your score, stars and a heart to revive"><br><sub><b>Desktop</b> · Caught: score, stars and a heart to revive</sub></td>
    <td width="33%" align="center"><img src="docs/media/desktop-share-card.jpg" width="100%" alt="Share card: your result over the world's painted background"><br><sub><b>Desktop</b> · Share card: your result over the world's art</sub></td>
  </tr>
</table>

---

## The story

Snake Chase started on my dad's Nokia "yam phone", as we call it in Ghana. I lost my dad when I
was 13, and that game is one of the memories I still have of him. Snake was the first phone game
for millions of people, and I wanted to bring it back on the devices we use today. So I turned it around: you are the food. Built with Kotlin Multiplatform and Compose
Multiplatform by **Hamdan Salifu Polibu**, University of Mines and Technology, Ghana.
[Read the full essay →](ESSAY.md) · [How it was built, step by step →](DEVLOG.md)

## One codebase, three platforms

About **95% of the app's code is shared Kotlin** in `commonMain`: the game engine, the AI, every screen,
the online duels, scoring, skins, sound logic and the leaderboard. Each platform adds only a thin
layer:

| Platform | How it runs | Platform-specific code |
| --- | --- | --- |
| **Web** | Kotlin/Wasm in any modern browser | ~270 lines: Web Audio, Web Share |
| **Android** | Native app (API 26+) | ~300 lines: SoundPool, vibration, share sheet |
| **Desktop** | JVM app for Windows, macOS, Linux | ~300 lines: Java Sound, window, clipboard sharing |
| **iOS** | Shared code compiles for iOS in CI | not one of the submitted platforms; not run on a device |

---

## Judge's walkthrough (about 10 minutes)

This build is the **judge edition**: every level, skin and hunt is unlocked and the wallet is full,
on every platform. Short on time? The [5-minute demo video](https://youtu.be/MijdZmstjFg) shows the
highlights on all three platforms.

<table>
  <tr>
    <td width="50%" align="center"><img src="docs/media/web-tour-judges.jpg" width="100%" alt="The welcome tour points to the judge tools button"><br><sub><b>Web</b> · The welcome tour points judges to their tools</sub></td>
    <td width="50%" align="center"><img src="docs/media/desktop-judge-tools.jpg" width="100%" alt="Judge tools: jump to any world or stage, god mode, win a level"><br><sub><b>Desktop</b> · Judge tools: any world or stage, god mode, win a level</sub></td>
  </tr>
</table>

1. **First look (web, 1 minute).** Open https://snake-chase01.web.app. A short welcome tour explains
   the game and points to the **judge tools** (the scales icon, top-right). Your first run pauses
   on one tip card, then the 3-2-1-GO starts.
   *KMP:* the same Compose UI and engine you will see on Android and desktop, compiled to WebAssembly.
2. **Play a world.** Pick a world, press **Play**. The orb simply follows your pointer: the mouse,
   your finger, the keyboard (WASD / arrows) or an on-screen thumbstick. Graze past the snake for
   points: the closer the call, the bigger the score. If it catches you, watch the slow-motion
   replay, then **Revive** with a heart.
   *KMP:* `GameEngine.tick(state, input, dt)` is one pure function shared by every platform.
3. **See all 36 stages fast.** Open the **judge tools**: turn on god mode, jump to any world and
   stage, or **Win level** to skip ahead. Try *Abyssal Chase* (whirlpools), *Crucible Core* (lava
   cracks) and *Crystal Tundra, stage 7* (frostlings, snow whirls, icicles).
4. **Change your look.** Open the skin shop (palette icon), pick a snake on **Snakes** and an orb on
   **Orbs**, then start a stage to see them in play.
5. **Settings (gear icon).** Touch drag or joystick, left or right thumb, music and sound volume,
   vibration, difficulty, particle quality and meme roasts. Best tried on a phone.
6. **Duel across devices (the highlight).** On one device: **1v1 Duel → Friend invite → Host**. On
   another (phone, browser or desktop): **Join** with the room code. You get a synced 3-2-1, three
   rounds with roles flipping (the hunter becomes the hunted), pause (10 seconds to come back),
   quick chat and rematch. Afterwards, **Share** your result.
   *KMP:* one networking stack in common code (Ktor + Firebase over REST and server-sent events).
7. **Watch a duel.** With three or more people, two play and everyone else joins with the same code:
   **Friend invite → Join tab → Watch**. You see the match live; the players see "1 watching".
8. **Play against the AI.** **1v1 Duel → Vs AI rival**: you take turns as snake and orb against the
   Wanderer (Easy), the Hunter (Moderate) or the Ghost (Hard, faster and predicts your moves). Then
   try **Snake Hunt** from the home screen, where you are the snake. Both work offline.
9. **No internet? Still a duel.** On Android or desktop, with the same Wi-Fi and no internet:
   **Friend invite → Nearby**. One device hosts and shows its local IP address; the other joins with
   that address. It runs through an embedded Ktor WebSocket server.
10. **Profile and Hall of Fame.** The trophy icon shows your bests with each level's world record,
    and the world top 25 from Firebase, with real players.

---

## Features

**Single player**
- **5 worlds, 36 stages**: Neon Drift, Neon Grove, Abyssal Chase, Crystal Tundra and Crucible Core,
  each with its own hazards, creatures and music ([world identity rule](docs/WORLD_IDENTITY.md)).
- **Easy / Moderate / Hard**: Easy has slower, less predictive snakes, fewer obstacles, a shield at
  every stage and one rescue per stage. Scoring is identical; the world leaderboard counts Moderate
  and Hard.
- **Hearts**: 3 revives that continue a run from just before the catch. Empty hearts come back
  over time, or with coins earned in play. Three stars need a clean run: one revive caps a clear at
  two stars, two or more at one.
- **Power-ups**: invincible shield, speed burst, score magnet, ghost walk, plus a dash.
- **Slow-motion catch replay**: the camera pushes in on the bite, with sound and vibration.
- **Daily trial**: one shared seed a day with a twist.
- **Snake Hunt**: you are the snake; catch an AI orb before its clock runs out. Works offline.

**1v1 Duels**: 3 rounds, roles flip every round, the longest survival wins

| Mode | How it connects |
| --- | --- |
| **Vs AI rival** | Offline, on your device. Three AI personalities (the Wanderer, the Hunter, the Ghost). |
| **Friend invite, online** | A room code, played across phone, browser and desktop through Firebase. |
| **Friend invite, Nearby** | Same Wi-Fi, no internet: an embedded Ktor server on Android or desktop. |
| **Pass and play** | One screen, two players: left half against right half. |
| **Online arena** | Quick match against a live stranger, or a ghost duel against a real player's recorded run, with coin stakes per world. |

<table>
  <tr>
    <td width="50%" align="center"><img src="docs/media/desktop-duel-modes.jpg" width="100%" alt="The four duel modes: Vs AI rival, Friend invite, Pass and play, Online arena"><br><sub><b>Desktop</b> · The four duel modes</sub></td>
    <td width="50%" align="center"><img src="docs/media/desktop-vs-ai-rival.jpg" width="100%" alt="Choose your rival: the Wanderer, the Hunter or the Ghost"><br><sub><b>Desktop</b> · Vs AI: the Wanderer, the Hunter or the Ghost</sub></td>
  </tr>
  <tr>
    <td width="50%" align="center"><img src="docs/media/web-invite-host.jpg" width="100%" alt="Hosting a room in the browser: share the code"><br><sub><b>Web</b> · Friend invite: host a room and share the code</sub></td>
    <td width="50%" align="center"><img src="docs/media/mobile-invite-join.jpg" width="100%" alt="Joining that room from an Android phone, or watching it"><br><sub><b>Android</b> · Join that room with the code, or watch it</sub></td>
  </tr>
  <tr>
    <td width="50%" align="center"><img src="docs/media/mobile-nearby-no-internet.jpg" width="100%" alt="Nearby, no internet: join the host's IP on the same Wi-Fi"><br><sub><b>Android</b> · Nearby: no internet, same Wi-Fi, join by IP</sub></td>
    <td width="50%" align="center"><img src="docs/media/mobile-quick-match.jpg" width="100%" alt="Online arena: quick match against a live stranger, or a ghost duel"><br><sub><b>Android</b> · Online arena: quick match or ghost duel</sub></td>
  </tr>
</table>

Every live duel has a synced countdown, pause with a 10-second return window, quick chat, rematch,
**spectators** (watch any room by its code), both players' real skins, and share cards.

**Progress and polish**
- Stars per level, 13 snake skins and 11 orb skins (bought, or earned by feats), each with its own
  animated effect (for example fireflies around an orb, or a glowing snake) and 1-5 ratings: orbs
  for **Speed / Dash / Graze**, snakes for **Speed / Agility / Reach**. Skins give at most a small
  edge, and never in live online duels. Both players see each other's real skins online.
- Player card with ranks and badges. **Share cards** for every result: your score drawn over the
  world's painted background, with a link that opens the game in a browser so friends can play you
  back.
- **Welcome tour** on first open, and one tip card before your first run (it shows the controls for
  your device), so new players and judges know where everything is.
- Per-world music and original sound effects ([credits](CREDITS.md)), haptics, screen shake,
  and optional meme roasts after every third loss.
- Controls for everyone: mouse, touch, keyboard, or an on-screen thumbstick on the left or right
  thumb, for left- and right-handed players, in every mode (levels, Vs AI, online and friend duels).
- Settings: music and sound volumes, vibration, difficulty, Ultra particles or battery saver, meme
  roasts on or off, and a full progress reset.
- Offline-aware: an offline banner, online modes clearly marked, and results queued for upload.

<table>
  <tr>
    <td width="50%" align="center"><img src="docs/media/mobile-orb-skins.jpg" width="100%" alt="Orb skins: each with its own effect and Speed / Dash / Graze ratings"><br><sub><b>Android</b> · Orb skins: Speed / Dash / Graze</sub></td>
    <td width="50%" align="center"><img src="docs/media/web-snake-skins.jpg" width="100%" alt="Snake skins: Speed / Agility / Reach ratings"><br><sub><b>Web</b> · Snake skins: Speed / Agility / Reach</sub></td>
  </tr>
</table>
<table>
  <tr>
    <td width="33%" align="center"><img src="docs/media/web-world-top-25.jpg" width="100%" alt="Hall of Fame: the live world top 25 from Firebase"><br><sub><b>Web</b> · Hall of Fame: live world top 25</sub></td>
    <td width="33%" align="center"><img src="docs/media/mobile-settings.jpg" width="100%" alt="Settings: touch or joystick, left or right thumb, volumes, difficulty"><br><sub><b>Android</b> · Settings: joystick on either thumb</sub></td>
    <td width="33%" align="center"><img src="docs/media/mobile-snake-hunt.jpg" width="100%" alt="Snake Hunt: you are the snake"><br><sub><b>Android</b> · Snake Hunt: you are the snake</sub></td>
  </tr>
</table>

<details>
<summary><b>More screenshots</b></summary>
<br>
<table>
  <tr>
    <td width="50%" align="center"><img src="docs/media/web-tour-start.jpg" width="100%" alt="Welcome tour: you're the food"><br><sub><b>Web</b> · Welcome tour: you're the food</sub></td>
    <td width="50%" align="center"><img src="docs/media/web-tour-steer.jpg" width="100%" alt="Welcome tour: how to steer on your device"><br><sub><b>Web</b> · Welcome tour: how to steer</sub></td>
  </tr>
  <tr>
    <td width="50%" align="center"><img src="docs/media/mobile-profile.jpg" width="100%" alt="Player card: coins, duel record, stars and badges"><br><sub><b>Android</b> · Player card: coins, duel record, badges</sub></td>
    <td width="50%" align="center"><img src="docs/media/desktop-bestiary.jpg" width="100%" alt="Bestiary: the snakes of each world and how to survive them"><br><sub><b>Desktop</b> · Bestiary: each world's snakes and how to survive them</sub></td>
  </tr>
  <tr>
    <td width="50%" align="center"><img src="docs/media/web-your-bests.jpg" width="100%" alt="Hall of Fame: your bests with each level's world record"><br><sub><b>Web</b> · Your bests next to each level's world record</sub></td>
    <td width="50%" align="center"><img src="docs/media/desktop-settings.jpg" width="100%" alt="Settings on desktop: mouse, keyboard or joystick"><br><sub><b>Desktop</b> · Settings: mouse, keyboard or joystick</sub></td>
  </tr>
</table>
</details>

---

## How players connect

```mermaid
flowchart LR
  subgraph Shared["commonMain (shared Kotlin)"]
    E["GameEngine / MultiplayerEngine<br/>pure state + input → next state"]
    S["DuelSession<br/>host-authoritative match"]
    T["Transports: Firebase rooms · LAN WebSocket"]
    E --- S --- T
  end
  H["Host device<br/>(simulates the match)"] --> S
  T -- "REST writes + server-sent events (Ktor)" --> F[("Firebase Realtime Database")]
  F -- "state ~13 updates/s" --> G["Guest device"]
  F -- "read-only" --> W["Spectators"]
  T -. "same Wi-Fi, no internet" .-> L["Embedded Ktor server (Android / desktop)"]
```

- **Online:** no game server. The host simulates; game state and the guest's input travel through
  Firebase Realtime Database as plain REST writes and server-sent events, using Ktor on every
  platform. Several writes stay in flight at once (about 13 updates a second), and the receiver
  drops anything that arrives out of order.
- **Resilient:** sign-in is refreshed automatically when it expires, room creation retries, and a
  peer that disappears is detected by heartbeat.
- **Offline:** single-player always works. On Android and desktop, Nearby duels run over the local
  Wi-Fi through an embedded Ktor WebSocket server. Scores made offline upload later.

## Run it

Requirements: **JDK 21** and the Android SDK for Android. Everything else comes through the Gradle
wrapper.

| Platform | Command |
| --- | --- |
| Web (dev server, opens the browser) | `./gradlew :composeApp:wasmJsBrowserDevelopmentRun` |
| Desktop (Windows / macOS / Linux) | `./gradlew :composeApp:run` |
| Android (emulator or device) | `./gradlew :composeApp:installDebug` |
| Web (production bundle) | `./gradlew :composeApp:wasmJsBrowserDistribution` → `composeApp/build/dist/wasmJs/productionExecutable` |
| Tests (desktop, Android and in the browser) | `./gradlew :composeApp:allTests` and `./gradlew ktlintCheck` |

On Windows use `gradlew.bat`. Ready-made builds (signed Android APK, and Windows, macOS and Linux
installers) are on the [Releases](../../releases/latest) page. Pushing a `v*` tag builds the desktop
installers on all three systems ([release.yml](.github/workflows/release.yml)). The version number lives
in one place, `snakechase.version` in `gradle.properties`, and reaches the APK, the installers and the
in-app label.

## How it is built

```
composeApp/src/
  commonMain/        the whole game, shared by every platform
    engine/          GameEngine (pure tick), SnakeAI, SnakeNavigator (A* around cover),
                     MultiplayerEngine, Vortex, Solid, PowerUpSystem, ScoringEngine
    levels/          5 world definitions, scoring budget, stars
    presentation/    GameViewModel + GameIntent (unidirectional state flow)
    network/         DuelSession, Firebase Realtime Database + LAN transports, quick match
    online/          leaderboard, ghost duels, offline upload queue
    profile/         profile, hearts, player card
    ui/              Compose screens, canvas renderers, the "Jungle Arcade" design kit
    platform/        expect declarations: audio, haptics, sharing, sound bank
  androidMain/ desktopMain/ wasmJsMain/ iosMain/   small `actual` implementations
  jvmAndAndroidMain/                               the embedded LAN duel server (Ktor)
  commonTest/ desktopTest/                         158 tests
```

- **A pure engine.** The engine never mutates state; it returns the next immutable `GameState`. That
  makes whole runs, duels and the real ViewModel testable frame by frame on any platform.
- **`expect`/`actual` only at the edges:** audio, haptics, sharing and the LAN server.
- **Kotlin conventions** are enforced by ktlint (IntelliJ Kotlin style) in CI.

Tech: Kotlin 2.1 · Compose Multiplatform 1.7 · Kotlin/Wasm · Koin · Ktor · kotlinx.serialization ·
kotlinx.datetime · multiplatform-settings · Firebase (Auth, Firestore, Realtime Database, Hosting)
over REST · ktlint. More detail: [architecture](ARCHITECTURE.md),
[technical decisions](TECH_DECISIONS.md).

## Troubleshooting

- **The web page stays on the loader:** the game needs a browser with WebAssembly GC (current
  Chrome, Edge, Firefox, or Safari 18.2+).
- **A duel won't connect:** both devices need internet for online rooms. With no internet, use
  **Nearby** on Android or desktop, on the same Wi-Fi.
- **Android emulator says "offline" after your computer reconnects:** the emulator's network can
  get stuck after the host's connection drops; restart the emulator.

## Credits & licence

Created by **Hamdan Salifu Polibu** for the Kotlin Multiplatform Contest.
Built with **[Claude Code](https://claude.com/claude-code)**, Anthropic's AI coding assistant, the kind of
AI-assisted workflow the contest's [KMP starter kit](https://kotlinfoundation.org/news/introducing-the-kmp-contest-starter-kit/)
is made for. The idea, the game design and every decision are mine: I directed the work, play-tested each
build on real phones, browsers and desktops, and chose every fix; Claude Code helped write, test and review
the code. Details in [CREDITS.md](CREDITS.md#ai-assistance).
Music and sound credits (all CC0 third-party audio): [CREDITS.md](CREDITS.md).
Licensed under the [Apache License 2.0](LICENSE).
