# talltales-bridge

Little NeoForge 1.21.1 mod that makes **bobquest** townsfolk talk back, run by
a local model. The Minecraft-side half of the **TallTales** project
(Ryan and Sean).

## Repo relationships

- `MicrophoneAssassin/TallTales` — the character: system prompt, test
  questions, quick-test results, model harness (`quick-test.ps1`).
- **This repo** — the mod that talks to the model: NPC in the world, chat
  screen, fact packet, HTTP client.
- `MicrophoneAssassin/bobquest` — future integration (the innkeeper, real
  game-state facts), agreed with the owner first. The prototype runs
  standalone; no bobquest dependency.

## Status

Slice 1 in progress. Target shape:

1. `/talltales spawn` puts an NPC in the world.
2. Right-clicking it opens a small chat screen (keyboard-only, fits 240 GUI
   units).
3. Typing sends the message plus a fact packet to a local OpenAI-compatible
   server; the in-character reply comes back to the screen and chat.

Code lands step by step; each step compiles on its own.

## Model server

Any OpenAI-compatible server works (`POST /v1/chat/completions`). Defaults in
`config/talltales-common.toml`: `http://localhost:8080`, model `qwen4-nvfp4`,
30 s timeout. The persona itself is validated separately by the quick test in
the TallTales repo.

## Toolchain

Java 21 (Temurin), NeoForge 21.1.268, Minecraft 1.21.1, Parchment mappings —
the same as bobquest. First build downloads Minecraft and can take minutes.

```powershell
.\gradlew.bat compileJava          # quick check
.\gradlew.bat runClient            # play the prototype (model server must be running)
.\gradlew.bat runGameTestServer    # automated tests
```
