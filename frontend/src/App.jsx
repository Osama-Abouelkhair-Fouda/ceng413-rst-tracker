import { useCallback, useEffect, useState } from 'react'
import client from './api/client'
import './App.css'

// Shown in the UI so it is obvious which URL was called.
const ENDPOINT = '/api/hello'

const PHASES = {
  loading: { label: 'Calling…', tone: 'waiting' },
  ok: { label: 'Connected', tone: 'verified' },
  error: { label: 'Failed', tone: 'failed' },
}

function App() {
  const [phase, setPhase] = useState('loading')
  const [message, setMessage] = useState('')
  const [detail, setDetail] = useState('')

  const applySuccess = useCallback((response) => {
    setMessage(String(response.data))
    setDetail(`HTTP ${response.status}`)
    setPhase('ok')
  }, [])

  const applyFailure = useCallback((error) => {
    setMessage('')
    // No response at all means the backend is unreachable, which is a
    // different problem from the backend answering with an error code.
    if (error.response) {
      setDetail(`HTTP ${error.response.status} ${error.response.statusText || ''}`.trim())
    } else {
      setDetail(`No response from the server (${error.message})`)
    }
    setPhase('error')
  }, [])

  // State is set only inside the promise callbacks, never in the effect body,
  // and the cleanup flag stops a late response from updating an unmounted
  // component -- React's StrictMode mounts twice in development.
  useEffect(() => {
    let active = true
    client
      .get('/hello')
      .then((response) => {
        if (active) applySuccess(response)
      })
      .catch((error) => {
        if (active) applyFailure(error)
      })
    return () => {
      active = false
    }
  }, [applySuccess, applyFailure])

  const retry = useCallback(() => {
    setPhase('loading')
    setMessage('')
    setDetail('')
    client.get('/hello').then(applySuccess).catch(applyFailure)
  }, [applySuccess, applyFailure])

  const status = PHASES[phase]

  return (
    <div className="shell">
      <header className="topbar">
        <div className="topbar__brand">
          <span className="topbar__mark">RST</span>
          <div>
            <h1>RST Tracker</h1>
            <p className="topbar__sub">Requirements, sprints and tests</p>
          </div>
        </div>
        <span className={`badge badge--${status.tone}`}>{status.label}</span>
      </header>

      <main className="content">
        <section className="card">
          <div className="card__head">
            <h2>Backend connection check</h2>
            <code>GET {ENDPOINT}</code>
          </div>

          <div className="card__body">
            {phase === 'loading' && <p className="muted">Waiting for the backend…</p>}

            {phase === 'ok' && (
              <>
                <p className="label">Response from the API</p>
                <p className="result">{message}</p>
              </>
            )}

            {phase === 'error' && (
              <>
                <p className="label">Could not reach the API</p>
                <p className="result result--error">{detail}</p>
                <p className="muted">
                  Check that the backend is running on port 8080. In development the
                  Vite proxy forwards <code>/api</code> to it.
                </p>
              </>
            )}
          </div>

          <div className="card__foot">
            <span className="muted">{phase === 'ok' ? detail : ''}</span>
            <button
              type="button"
              className="button"
              onClick={retry}
              disabled={phase === 'loading'}
            >
              {phase === 'loading' ? 'Calling…' : 'Call again'}
            </button>
          </div>
        </section>
      </main>
    </div>
  )
}

export default App
