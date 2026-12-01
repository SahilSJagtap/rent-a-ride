import { useCallback, useEffect, useRef, useState } from 'react';
import { adminApi, locationApi } from '../api/endpoints';

/** Runs an async function on mount and whenever `deps` change. Ignores out-of-order responses. */
export function useAsync(fn, deps = [], { immediate = true } = {}) {
  const [state, setState] = useState({ data: null, error: null, loading: immediate });
  const fnRef = useRef(fn);
  fnRef.current = fn;
  const counter = useRef(0);

  const run = useCallback(async () => {
    const id = ++counter.current;
    setState((s) => ({ ...s, loading: true, error: null }));
    try {
      const data = await fnRef.current();
      if (id === counter.current) setState({ data, error: null, loading: false });
      return data;
    } catch (error) {
      if (id === counter.current) setState((s) => ({ data: s.data, error, loading: false }));
      return undefined;
    }
  }, []);

  useEffect(() => {
    if (immediate) run();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps);

  return { ...state, reload: run };
}

/**
 * Paged list helper. `fetcher({ page, size })` must return the backend PageResponse.
 * The page resets to 0 whenever `deps` (usually filters) change.
 */
export function usePaged(fetcher, deps = [], size = 10) {
  const depKey = JSON.stringify(deps);
  const [pageState, setPageState] = useState({ key: depKey, page: 0 });
  const page = pageState.key === depKey ? pageState.page : 0;
  const setPage = useCallback((p) => setPageState({ key: depKey, page: p }), [depKey]);
  const q = useAsync(() => fetcher({ page, size }), [page, size, depKey]);
  return { ...q, page, setPage };
}

export function useCities() {
  return useAsync(() => locationApi.cities(), []);
}

export function usePickupPoints(cityId) {
  return useAsync(() => (cityId ? locationApi.pickupPoints(cityId) : Promise.resolve([])), [cityId]);
}

/** Up to 100 vendors, for filter dropdowns on admin pages (the API caps page size at 100). */
export function useVendorOptions() {
  return useAsync(() => adminApi.vendors({ size: 100 }), []);
}
