import { useCallback, useEffect, useState } from 'react'

/**
 * Runs a backend call and tracks its three states: loading, data and error.
 *
 * Every page in this client uses it, so loading spinners and error boxes behave the
 * same way everywhere and no component has to repeat the try/catch.
 *
 * @param loader     function returning a promise
 * @param deps       re-run the loader when these change
 * @param options    { immediate: false } to wait for an explicit reload()
 */
export function useAsync(loader, deps = [], options = {}) {
  const { immediate = true } = options

  const [data, setData] = useState(null)
  const [error, setError] = useState(null)
  const [loading, setLoading] = useState(immediate)

  // eslint-disable-next-line react-hooks/exhaustive-deps
  const run = useCallback(loader, deps)

  const reload = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      const result = await run()
      setData(result)
      return result
    } catch (caught) {
      setError(caught)
      return null
    } finally {
      setLoading(false)
    }
  }, [run])

  useEffect(() => {
    if (!immediate) return undefined

    let cancelled = false
    setLoading(true)
    setError(null)

    run()
      .then((result) => {
        if (!cancelled) setData(result)
      })
      .catch((caught) => {
        if (!cancelled) setError(caught)
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })

    return () => {
      cancelled = true
    }
  }, [run, immediate])

  return { data, error, loading, reload, setData, setError }
}
