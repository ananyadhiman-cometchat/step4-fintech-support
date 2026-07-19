# CometChat Dashboard Checklist — `fin` use case (app `step4-fin`)

Residue: items the automation keys could NOT reach for the dedicated `step4-fin`
CometChat app. Each needs a manual step in the CometChat dashboard.

## Extensions
- [ ] **Calls (Voice & Video)** — NOT an extension in this app's management-API
      catalog (calling is a core SDK feature, and the string `calls`/`ai-moderation`
      is rejected by `POST /apps/{appId}/extensions` as "does not exist"). Enable/verify
      Voice & Video Calling in **Dashboard → your app → Chat / Calls settings**.
- [ ] **AI Moderation** — the modern rules-based "AI Moderation" product is under the
      **Moderation** dashboard section, not the extensions API. As a best-effort proxy the
      automation enabled the extension-API moderation extensions `image-moderation` and
      `profanity-filter`. Confirm/tune the real AI Moderation rules in
      **Dashboard → Moderation** if the plan includes it.

Enabled programmatically (no action needed): `document`, `whiteboard` (Collaborative),
`reactions` (Reactions), `image-moderation`, `profanity-filter`.

## Webhook
- [ ] **Webhook URL + auth secret** — could not be set. `COMETCHAT_WEBHOOK_URL` and
      `COMETCHAT_WEBHOOK_SECRET` are **empty** in the shared `.env.pipeline`, and
      `POST /apps/{appId}/webhooks` rejects an empty `webhookURL`. Once a real endpoint
      exists, create the webhook (basic auth, `X-Webhook-Version: 2`) or add it in
      **Dashboard → Webhooks**.

## Push notifications
- [ ] **FCM** — `COMETCHAT_FCM_SERVER_KEY` is empty in the shared env; nothing to register.
      Add the FCM/service-account credential in **Dashboard → Notifications → Push (FCM)**.
- [ ] **APNs** — `COMETCHAT_APNS_KEY_ID` and `COMETCHAT_APNS_TEAM_ID` are empty; the `.p8`/`.p12`
      certificate is also not provided. Upload the APNs auth key in
      **Dashboard → Notifications → Push (APNs)**.
