/// <reference types="vite/client" />

interface ImportMetaEnv {
  readonly VITE_API_URL: string
  readonly VITE_ENABLE_DEMO_LOGINS: string
  readonly VITE_COMETCHAT_APP_ID: string
  readonly VITE_COMETCHAT_REGION: string
  readonly VITE_COMETCHAT_AUTH_KEY: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}
