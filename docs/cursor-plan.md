# Light Phone III Cursor client: plan

## Goal

A text-first Light Phone III tool so Warren can sign into Cursor, list recent cloud agents, open a thread, start a cloud agent with a prompt, watch status, and send follow-ups. Repo: `~/code/lightphone-apps/lightphone-cursor` (GitHub `faithintheLord/lightphone-cursor`), modeled on `lightphone-bible` / `lightphone-spotify`.

Done when the tool builds with pinned Light SDK v0.2.0 (`0577efca`), passes `:tool:check`, and the pairing contract plus API client are covered by JVM tests.

## What Cursor allows in 2026

Official surfaces for this product:

| Need | Official surface | Notes |
| --- | --- | --- |
| Auth | User API key from Dashboard → API Keys | Basic or Bearer to `api.cursor.com`. No public OAuth for phone clients. |
| Identity check | `GET /v1/me` | Confirms key; returns apiKeyName / user email-ish fields. |
| List / open “chats” | `GET /v1/agents` + `GET /v1/agents/{id}` | Cloud Agents API v1 (public beta). Newest first. |
| Start agent | `POST /v1/agents` | Prompt + optional `repos[]`, model omit → account default. |
| Status | Agent `status` (`ACTIVE`/`IDLE`/`ARCHIVED`) + `GET .../runs/{runId}` | Run statuses: `CREATING`, `RUNNING`, `WAITING_FOR_BACKGROUND_WORK`, `FINISHED`, `ERROR`, `CANCELLED`, `EXPIRED`. |
| Follow-up | `POST /v1/agents/{id}/runs` | New run on same agent. `409 agent_busy` when a run is active; steer is optional later. |
| Reply text | Terminal run `result` (and SSE `assistant` events) | Phone polls Get A Run; no live SSE on LP3 in v1. |
| Repo picker | `GET /v1/repositories` | Connected GitHub/GitLab/etc. repos for create. |

TypeScript/Python SDKs (`@cursor/sdk`, `cursor-sdk`) wrap the same cloud runtime. The LP3 tool is Kotlin/Android, so it calls the **Cloud Agents REST API** directly (same auth and resources the SDKs use for cloud).

### Honest gaps

- **No public IDE chat API.** Composer / in-IDE chat history is not exposed. “Recent chats” on the phone means **recent cloud agents**, not desktop Composer threads.
- **No Cursor account OAuth on device.** Sign-in is an **API key** minted on a computer, not email/password on the phone.
- **Conversation replay is run-centric.** v1 gives list/get runs and a terminal `result` string. Full turn-by-turn transcript streaming is SSE (`/stream`); the phone shows run list + latest result and polls while `ACTIVE`.
- **Images out of scope.** Create/follow-up accept `prompt.images`; the LP3 UI never sends or displays them (text-first).
- **Projects API** exists (`/v1/projects`) but is a larger surface; v1 of this tool stays on agents + runs.

## Pairing (sign-in)

Light SDK has no browser. Same pattern as Spotify Remote:

1. Static page `docs/pair/index.html` (GitHub Pages target: `https://faithinthelord.github.io/lightphone-cursor/pair/`).
2. User pastes a Cursor API key on the computer; the page shows a QR.
3. Phone scans with `LightQrCodeScanner` and stores the key encrypted (Android Keystore AES-GCM).

QR payload contract (v1), JSON:

```json
{"v":1,"api_key":"<key>"}
```

Key accepted forms: `cursor_…` or `crsr_…` (non-empty, trimmed). After save, phone calls `GET /v1/me`; `401` clears the pairing.

## Data shape

- `ApiKey` value class; `Pairing(apiKey)`.
- `CursorAuth` reads pairing; attaches `Authorization: Bearer …`.
- `CursorApi` returns domain types or throws sealed `CursorError`: `NotPaired`, `Unauthorized`, `Forbidden`, `AgentBusy`, `RateLimited(retryAfterSeconds)`, `NotFound`, `Network`, `Unexpected(status, code)`.
- Domain: `Me`, `AgentId`, `RunId`, `AgentSummary`, `AgentDetail`, `AgentStatus`, `RunSummary`, `RunDetail`, `RunStatus`, `RepoRef`, `CreateAgentRequest(prompt, repoUrl?)`.
- DTOs `@Serializable` with `ignoreUnknownKeys`; parse at the HTTP boundary only.
- UI state machines per screen (`Loading` / `Ready` / `Error`), not boolean soups.

Rejected alternative: embed Node and call `@cursor/sdk` on-device. Wrong runtime for LightOS tools; REST is the portable official path the SDK skill itself documents for non-TS/Python.

## Screens

Only LightOS components: top bar, text rows, bottom text bar. No photos, no agent avatars.

| Screen | Content | Bottom bar |
| --- | --- | --- |
| Home, unpaired | Pairing instructions + Pages URL | SCAN |
| Home, paired | Recent agents (name, status), New agent, Account | NEW |
| Agent | Name, status, repo/branch/PR if any, recent runs with result snippets | REFRESH; REPLY when IDLE |
| New agent | Prompt text field + optional repo row from connected list | START |
| Compose follow-up | Text field | SEND |
| Account | API key name / me info, how to revoke | DISCONNECT |

Tool label: **Cursor**.

## Guardrails

- JVM tests with Ktor `MockEngine`: pairing parse, `401` clears session, list agents, create agent, follow-up `409` → `AgentBusy`, get run result.
- No image APIs in `tool/src/main` (same spirit as Spotify’s no-artwork scan; Cursor has no artwork types).

## Throughput checkpoint

- **Blocking first steps.** Repo skeleton (pinned SDK submodule, Gradle wiring) and the QR + REST contracts above before fan-out.
- **Independent workstreams.** Kotlin tool (`tool/**`) and pairing page (`docs/pair/**`) share only the payload contract.
- **Shared mutable state.** One git checkout; one owner for the tool module.
- **Smallest safe decomposition.** One owner implements both: types, auth, API, and screens share one Gradle module. Arena skipped (Auto-only run; design alternatives recorded here instead).

## Verification

1. `./gradlew :tool:check` (and assemble when disk allows).
2. Unit tests for payload + mocked API flows.
3. Pairing page: QR encodes a payload the Kotlin parser accepts.

## Open items for Warren

- Disk space on the Mac (~4.6 GiB free at plan time); Gradle/Android builds want more headroom.
- Mint a user API key at [cursor.com/dashboard](https://cursor.com/dashboard) → API Keys; Cloud Agents must be available on the plan.
- Publish the pairing page via GitHub Pages (`main`, `/docs`) when ready (deploy left to Warren).
