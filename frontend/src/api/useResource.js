import { useCallback, useEffect, useState } from 'react'
import { describeError } from './endpoints'

/**
 * Loads data from the API and re-loads on demand.
 *
 * State is only ever set inside promise callbacks, never in the effect body:
 * eslint's react-hooks/set-state-in-effect rejects the latter, and the flag
 * also stops a slow response from updating an unmounted component.
 *
 * `fetcher` must be wrapped in useCallback by the caller, or the effect will
 * re-run on every render.
 */
export function useResource(fetcher) {
  const [version, setVersion] = useState(0)
  const [data, setData] = useState(null)
  const [error, setError] = useState(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    let active = true
    fetcher()
      .then((response) => {
        if (!active) return
        setData(response.data)
        setError(null)
        setLoading(false)
      })
      .catch((failure) => {
        if (!active) return
        setError(describeError(failure))
        setLoading(false)
      })
    return () => {
      active = false
    }
  }, [fetcher, version])

  const reload = useCallback(() => setVersion((current) => current + 1), [])

  return { data, error, loading, reload }
}
