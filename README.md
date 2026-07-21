# Fintech Support

A demo fintech customer-support application where customers can open support tickets and chat or video-call with agents in real time, powered by CometChat.

---

## Architecture

| Directory | Stack | Role |
|-----------|-------|------|
| `backend/` | Java (Spring Boot) | REST API, JWT auth, ticket/transaction data, CometChat user provisioning |
| `web/` | Vue 3 + Vite | Browser portal for customers and agents |
| `android/` | Android Compose (CometChat UI Kit v6) | Native Android client |
| `ios/` | Swift / SwiftUI (CometChat UI Kit) | Native iOS client |

All clients authenticate against the backend REST API, which returns a CometChat auth token. Each client then initialises the CometChat SDK directly for chat and calls.

---

## CometChat integration

- **Conversations** — one-to-one messaging between customers and agents, rendered via the CometChat UI Kit
- **Message threads** — threaded replies within a conversation
- **Users list / new chat** — browse and start conversations with other users
- **Voice and video calls** — in-app calling via the CometChat Calls SDK (web and mobile)

### Credentials

Credentials are injected at runtime via environment variables — **never hardcoded**.

**Backend** (`backend/.env`):

| Variable | Purpose |
|----------|---------|
| `COMETCHAT_APP_ID` | CometChat App ID |
| `COMETCHAT_REGION` | App region (e.g. `us`) |
| `COMETCHAT_REST_API_KEY` | Full-access REST key (server-side only) |
| `COMETCHAT_AUTH_KEY` | Auth-only key (optional fallback) |
| `COMETCHAT_ENABLED` | Set `false` to skip provisioning |

**Web** (`web/.env`):

| Variable | Purpose |
|----------|---------|
| `VITE_COMETCHAT_APP_ID` | CometChat App ID |
| `VITE_COMETCHAT_REGION` | App region |
| `VITE_COMETCHAT_AUTH_KEY` | Auth-only key (never the REST key) |

**Android** (`android/local.properties`):

| Property | Purpose |
|----------|---------|
| `cometchat.appId` | CometChat App ID |
| `cometchat.region` | App region |
| `cometchat.authKey` | Auth-only key |

**iOS** (Xcode build settings / `.xcconfig`):

| Setting | Purpose |
|---------|---------|
| `COMETCHAT_APP_ID` | CometChat App ID |
| `COMETCHAT_AUTH_KEY` | Auth-only key |
| `COMETCHAT_REGION` | App region |

---

## Getting started

### Prerequisites

- Docker + Docker Compose (for the backend)
- Node.js 20+ (for the web app)
- Android Studio with SDK 35+ (for Android)
- Xcode 15+ and CocoaPods (for iOS)
- A CometChat account with an app created at <https://app.cometchat.com>

### 1 — Copy and fill environment files

**Backend:**
```bash
cp backend/.env.example backend/.env
# Edit backend/.env: set COMETCHAT_APP_ID, COMETCHAT_REGION, COMETCHAT_REST_API_KEY
```

**Web:**
```bash
cp web/.env.example web/.env
# Edit web/.env: set VITE_COMETCHAT_APP_ID, VITE_COMETCHAT_REGION, VITE_COMETCHAT_AUTH_KEY
```

**Android:**
```bash
cp android/.env.example android/local.properties
# Edit android/local.properties: set cometchat.appId, cometchat.region, cometchat.authKey
```

**iOS:** Open `ios/FinSupport.xcodeproj` in Xcode and set `COMETCHAT_APP_ID`, `COMETCHAT_AUTH_KEY`, and `COMETCHAT_REGION` in the target's build settings (Debug and Release).

> **Do not commit `.env`, `local.properties`, or any file containing real credentials.**

### 2 — Run the backend

```bash
docker compose up -d
```

The backend starts on `http://localhost:8080`. It seeds demo accounts automatically on first boot.

### 3 — Run the web app

```bash
cd web
npm install
npm run dev
```

Opens at `http://localhost:5173` by default.

### 4 — Run the Android app

```bash
cd android
bash setup.sh          # generates the Gradle wrapper if missing
./gradlew assembleDebug
# then open in Android Studio and run on an emulator or device
```

### 5 — Run the iOS app

```bash
cd ios
pod install
open FinSupport.xcworkspace
# Build and run in Xcode on a simulator or device
```

---

## Demo accounts

The backend seeds five accounts on startup. All share the same password configured via `SEED_PASSWORD` (default in dev: `Fin@seed2026!`).

| Email | Role |
|-------|------|
| `alice@fin.io` | customer |
| `bob.agent@fin.io` | agent |
| `carol.mgr@fin.io` | manager |
| `admin@fin.io` | admin |
| `eve.guest@fin.io` | guest |

The web app shows quick-fill buttons for these accounts when `VITE_ENABLE_DEMO_LOGINS=true`.

---

## Notes

- **Calls require real devices** to fully connect end-to-end; voice/video may not work on emulators or simulators without camera/microphone access.
- **Android emulator host mapping:** the emulator reaches the host machine at `10.0.2.2`, not `localhost`. The default `API_URL` in `android/local.properties` is set to `http://10.0.2.2:8080` accordingly.
- **iOS simulator host mapping:** the simulator shares the host network, so `http://localhost:8080` works directly.
- The backend uses an in-memory H2 database by default; data is lost on container restart. Switch to PostgreSQL via the commented variables in `backend/.env.example` for persistence.
