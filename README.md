# Light Phone Cursor

A text-first [Light Phone III](https://www.thelightphone.com/) tool for Cursor cloud agents: pair with an API key, list recent agents, open a thread, start a new agent, watch status, and send follow-ups.

Modeled on [lightphone-bible](https://github.com/faithintheLord/lightphone-bible). Uses the official [Cloud Agents API](https://cursor.com/docs/cloud-agent/api/endpoints) (`api.cursor.com`). There is no public API for desktop Composer chat history; “recent chats” here means cloud agents.

## Pairing

1. Create a user API key at [Cursor Dashboard → API Keys](https://cursor.com/dashboard).
2. On a computer, open the pairing page (`docs/pair/index.html`, or once published: `https://faithinthelord.github.io/lightphone-cursor/pair/`).
3. Paste the key, show the QR, and on the phone tap **SCAN**.

The key is stored encrypted with the Android Keystore. `GET /v1/me` validates it; `401` clears the pairing.

## Build

Requirements: JDK 17, Android SDK platform 36 / build-tools 36.0.0, Git. Pinned Light SDK **v0.2.0** (`0577efca`).

```bash
git clone --recurse-submodules https://github.com/faithintheLord/lightphone-cursor.git
cd lightphone-cursor
cp local.properties.example local.properties
# Set sdk.dir
source scripts/android-env.sh
./gradlew :tool:check :tool:assembleDebug
```

## Gaps (honest)

- No Cursor account OAuth on the phone (API key QR only).
- No IDE Composer / local chat listing via public API.
- Thread view is run-centric (list runs + terminal `result`); live SSE streaming is not used on LP3 in v1.
- Text only; prompt images are never sent or shown.

See the Project plan at `docs/cursor-plan.md` in the Light Phone apps Project store for the full product judgment.
