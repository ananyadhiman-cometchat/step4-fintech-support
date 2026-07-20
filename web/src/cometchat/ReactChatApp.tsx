import { useState, useEffect } from 'react'
import {
  CometChatUIKit,
  UIKitSettingsBuilder,
  CometChatConversations,
  CometChatMessageHeader,
  CometChatMessageList,
  CometChatMessageComposer,
  CometChatIncomingCall,
} from '@cometchat/chat-uikit-react'
import { CometChat } from '@cometchat/chat-sdk-javascript'

// Module-level guards prevent double-init across Vite HMR cycles and React StrictMode.
let ccInitPromise: Promise<void> | null = null
let ccLoginInFlight: Promise<unknown> | null = null

async function initOnce(appId: string, region: string, authKey: string): Promise<void> {
  if (!ccInitPromise) {
    ccInitPromise = (async () => {
      const settings = new UIKitSettingsBuilder()
        .setAppId(appId)
        .setRegion(region)
        .setAuthKey(authKey)
        .subscribePresenceForAllUsers()
        .build()
      await CometChatUIKit.init(settings)
    })()
  }
  return ccInitPromise
}

async function loginOnce(authToken: string): Promise<void> {
  const existing = await CometChatUIKit.getLoggedinUser()
  if (existing) return
  if (ccLoginInFlight) {
    await ccLoginInFlight
    return
  }
  ccLoginInFlight = CometChatUIKit.loginWithAuthToken(authToken)
  try {
    await ccLoginInFlight
  } finally {
    ccLoginInFlight = null
  }
}

interface Props {
  appId: string
  region: string
  authKey: string
  authToken: string
}

export default function ReactChatApp({ appId, region, authKey, authToken }: Props) {
  const [ready, setReady] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [activeConversation, setActiveConversation] = useState<CometChat.Conversation | null>(null)

  useEffect(() => {
    initOnce(appId, region, authKey)
      .then(() => loginOnce(authToken))
      .then(() => setReady(true))
      .catch((e: unknown) => {
        const msg = e instanceof Error ? e.message : String(e)
        setError(msg)
      })
  }, [])

  if (error) {
    return (
      <div style={{ padding: '16px', color: '#ef4444', fontFamily: 'monospace', fontSize: '13px' }}>
        CometChat error: {error}
      </div>
    )
  }

  if (!ready) {
    return (
      <div style={{ padding: '16px', color: '#64748b' }}>
        Connecting to chat…
      </div>
    )
  }

  const conversationWith = activeConversation?.getConversationWith()
  const isUserConv = activeConversation?.getConversationType() === 'user'
  const activeUser = conversationWith && isUserConv ? (conversationWith as CometChat.User) : undefined
  const activeGroup = conversationWith && !isUserConv ? (conversationWith as CometChat.Group) : undefined

  return (
    <div style={{ display: 'flex', height: '100%', minHeight: 0, overflow: 'hidden' }}>
      {/*
        CometChatIncomingCall renders nothing when idle; shows a ring UI when a
        call arrives. The call-overlay CSS in main.css pins it to fixed/full-viewport.
      */}
      <CometChatIncomingCall />

      {/* Left: conversation list (/conversations harness hook) */}
      <div
        style={{
          width: '320px',
          flexShrink: 0,
          borderRight: '1px solid #e2e8f0',
          display: 'flex',
          flexDirection: 'column',
          height: '100%',
          overflow: 'hidden',
        }}
      >
        <CometChatConversations
          onItemClick={(conv: CometChat.Conversation) => setActiveConversation(conv)}
        />
      </div>

      {/* Right: message thread (header + scrollable list + composer) */}
      <div
        style={{
          flex: 1,
          minWidth: 0,
          display: 'flex',
          flexDirection: 'column',
          height: '100%',
          minHeight: 0,
        }}
      >
        {conversationWith ? (
          <>
            {/* Header includes CometChatCallButtons for 1:1 user conversations */}
            <div style={{ flexShrink: 0 }}>
              <CometChatMessageHeader user={activeUser} group={activeGroup} />
            </div>

            {/*
              .cc-msg-list + .cc-msg-list > .cometchat rules in main.css are
              required so the kit's injected .cometchat wrapper resolves its
              height: 100% and the list scrolls rather than growing/clipping.
            */}
            <div className="cc-msg-list">
              <CometChatMessageList user={activeUser} group={activeGroup} />
            </div>

            <div style={{ flexShrink: 0 }}>
              <CometChatMessageComposer user={activeUser} group={activeGroup} />
            </div>
          </>
        ) : (
          <div
            style={{
              flex: 1,
              display: 'flex',
              flexDirection: 'column',
              alignItems: 'center',
              justifyContent: 'center',
              color: '#94a3b8',
              gap: '8px',
              userSelect: 'none',
            }}
          >
            <div style={{ fontSize: '15px', fontWeight: 500, color: '#64748b' }}>
              Select a conversation
            </div>
            <div style={{ fontSize: '13px' }}>
              Choose a contact from the list to start chatting
            </div>
          </div>
        )}
      </div>
    </div>
  )
}
