import { useState, useEffect } from 'react'
import {
  CometChatUIKit,
  UIKitSettingsBuilder,
  CometChatConversations,
  CometChatMessageHeader,
  CometChatMessageList,
  CometChatMessageComposer,
  CometChatIncomingCall,
  CometChatOngoingCall,
  CometChatCallEvents,
  CallingExtension,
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
        // REQUIRED for calling. Without the calls extension registered, CometChatCallButtons still
        // renders and CometChat.initiateCall still places a call (so the callee rings and the thread
        // logs "Call Answered"), but the kit never wires its call surfaces or fires its call events —
        // so no participant ever reaches an in-call screen. Calling looks wired and is not.
        .setCallsExtension(new CallingExtension())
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
  // Live call session for CometChatOngoingCall (it requires a sessionID). MUST be declared here with
  // the other hooks: this component returns early for the error and !ready states, so a hook placed
  // after those returns runs conditionally and React throws #310 ("rendered more hooks than during
  // the previous render") — which crashes the island, so the SDK never initialises and every
  // downstream check (chat, calls, vision) fails.
  const [ongoingSessionId, setOngoingSessionId] = useState<string | null>(null)

  useEffect(() => {
    const started = CometChatCallEvents.ccCallAccepted.subscribe((call: CometChat.Call) => {
      setOngoingSessionId(call.getSessionId())
    })
    const ended = CometChatCallEvents.ccCallEnded.subscribe(() => setOngoingSessionId(null))
    const rejected = CometChatCallEvents.ccCallRejected.subscribe(() => setOngoingSessionId(null))
    return () => {
      started.unsubscribe()
      ended.unsubscribe()
      rejected.unsubscribe()
    }
  }, [])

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

      {/*
        THE IN-CALL SCREEN. Without this, calling looks wired but no participant ever sees a call:
        the button places the call, the callee's ring UI appears and Accept works, and the thread even
        logs "Outgoing Call"/"Call Answered" — while NEITHER side gets a call surface. That is what
        verify's two-party matrix caught (callConnected=false with both ends answered). CometChatOngoingCall
        requires the sessionID, so the session is tracked off the kit's own call events.
      */}
      {ongoingSessionId && <CometChatOngoingCall sessionID={ongoingSessionId} />}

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
