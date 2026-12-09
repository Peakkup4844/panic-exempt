# Figura Panic Exempt (Forge 1.20.1, Figura 0.1.6)

Server operators can add players to an exempt list. While other players have Figura's
Panic Mode turned on, the avatars of listed players keep working for them. Everyone else's
avatars are still hidden, exactly as Figura normally does.

## Installation

- **Server and every client**: put `figurapanicexempt-1.0.0.jar` in the `mods` folder.
- Players without this mod can still join. Their own Panic Mode hides everyone, as usual.
- The server does not need Figura. It only stores the list and sends it to clients.
- Clients need Figura 0.1.6. With any other version the game refuses to start and says which
  Figura version is required (the mod relies on Figura 0.1.6 internals, so the version is pinned
  to avoid crashes later).

## Commands

Permission level 3 is required (regular operators already have level 4).

| Command | Effect |
|---|---|
| `/figuraexempt add <players>` | Add to the list (a name or a selector such as `@a`) |
| `/figuraexempt remove <players>` | Remove from the list |
| `/figuraexempt add uuid <uuid>` | Add by UUID |
| `/figuraexempt remove uuid <uuid>` | Remove by UUID (for entries that `list` shows as a bare UUID because the server does not know the name) |
| `/figuraexempt list` | Show the list |
| `/figuraexempt clear` | Empty the list |

- Level 3 is the same as `/whitelist` and `/ban`, so command blocks and datapacks cannot edit the list.
- Every change is announced to the other operators and written to the server log.
- The list is stored as UUIDs in `world/data/figurapanicexempt.dat`, up to 4096 entries.
- Clients receive the list when they join, and again immediately after every change.
- Add players while they are online, or after they have joined the server once. Name lookup
  uses the player data the server already knows.

## What keeps working for a listed player during Panic Mode

- The model, scripts (tick/render), animations, events, sounds and pings.
- The custom name above the head and in the tab list, including badges.
- Their sounds and particles are not cut when Panic Mode is toggled on or off.
- The avatar HUD, if the camera is on a listed player (for example when you are on the list yourself).
- If a player is removed from the list during Panic Mode, their avatar stops at once, and any
  lingering sounds and particles stop too, as with a normal Figura panic.

## Limitations

- Chat names and badges set by Figura stay vanilla during Panic Mode, because Figura styles
  them when the message arrives and does not do so per player.
- If you are on the list yourself, your Figura keybinds (such as the action wheel) stay disabled
  during Panic Mode, because Figura switches them off in its own code.
- If another mod hooks the same name-tag or tab-list rendering calls, the custom name may fall
  back to the vanilla one during Panic Mode. The game does not crash and the rest of the avatar
  keeps working.
- Figura only loads other players' avatars for genuine accounts (online-mode servers). On an
  offline-mode server Figura already shows no avatars for other players, so this mod has no effect.

## Building

```powershell
.\gradlew.bat build
```

- JDK 17 is required. Gradle picks it up from `gradle/gradle-daemon-jvm.properties`.
- Figura 0.1.6 (Forge) is downloaded from Modrinth at compile time. It is not bundled in the jar.
- The output is `build/libs/figurapanicexempt-1.0.0.jar`.

## Development testing

- `.\gradlew.bat runClient` starts a test client (Figura is placed in `run/mods` automatically).
- `.\gradlew.bat runServer` starts a test server in `run/server` without Figura, like a real server.
  Accept the EULA in `run/server/eula.txt` the first time.
- `.\gradlew.bat runClient -Pconnect=127.0.0.1:25599` starts a client and connects straight to the
  given server (the test server's port is set in `run/server/server.properties`).

## License

MIT License. Copyright (c) 2026 Peakk. See [LICENSE](LICENSE).

Figura is a separate project under its own license. No Figura code is included in this repository or in its builds.
