# fin (Fintech support) — session handoff

**Branch:** `pipeline/agent-sdk-harness-memory-journal`
**Role:** the Claude SESSION is the conductor (drives stages via `run_usecase.py`, uses
AskUserQuestion at CP1/CP2). Do NOT run `batch_runner.py` (it uses input() and blocks).

## Where we are
- **provision-app: DONE.** `runs/fin/.env.cometchat` has APP_ID/AUTH_KEY/REGION/REST_API_KEY for the
  dedicated `step4-fin` app. (Re-running provision-app is idempotent → no-op.)
- **Next stage:** `preflight`, then `build → containerize → boot → demo → 🛑CP1`.

## Uncommitted harness change (keep it)
- `pipeline/lib/prompts.py` `vue_note` was augmented with the **Vue strategy** below. Not yet committed.

## fin specifics
- archetype **N** → components: backend (Java/Spring) · web (**Vue 3**) · android (Compose v6) · ios (Swift).
- **Vue has NO CometChat UI Kit** (`vue-GAP`). STRATEGY (encoded in vue_note): mount the CometChat
  **React** UI Kit + Calls SDK as a **React island** inside Vue (ReactDOM.createRoot into a Vue DOM ref,
  init CometChatUIKit once). Chat AND calls both go through the island; calls specifically must be
  React-wrapped (CometChatIncomingCall/Outgoing/Ongoing + CometChatCallButtons) + the full-viewport
  call-overlay CSS. STILL record `missedTrigger: vue-web` in `pipeline-state/gaps/fin.md` (gap-probe).
- **Untested toolchains this run:** Java/Spring backend + Vue web (prior UCs were Python/PHP/Node +
  React/Angular/Flutter). Preflight will flag anything missing.

## Open decision to confirm with user before integrate
- Whether chat should also be a React island (current plan) or done via raw JS SDK + custom Vue UI with
  only calls React-wrapped. Default = whole CometChat UI as React islands.

## How to resume (new session)
```bash
cd /Users/admin/Desktop/automate
# confirm provisioning
[ -f runs/fin/.env.cometchat ] && grep -q '^COMETCHAT_APP_ID=.\+' runs/fin/.env.cometchat && echo provisioned
# next stage(s), one at a time (long-running; run in background + monitor):
python3 pipeline/run_usecase.py --use-case fin --stage preflight
python3 pipeline/run_usecase.py --use-case fin --stage build
python3 pipeline/run_usecase.py --use-case fin --stage containerize
python3 pipeline/run_usecase.py --use-case fin --stage boot
python3 pipeline/run_usecase.py --use-case fin --stage demo   # → pause for CP1 human verify
# after CP1 approve: teardown, then push-main, integrate, verify, demo → CP2, then readme, push-branch, teardown
```
Gap tracking is continuous: integrate appends markers to `pipeline-state/gaps/fin.md`; `pipeline/lib/gaps.py`
lint/rebuild keeps the tally.
