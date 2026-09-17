import { useCallback, useEffect, useState } from "react";

function useLocalStorage(key, defaultValue) {
  const [state, setState] = useState(() => {
    try {
      const storedValue = localStorage.getItem(key);
      return storedValue ? JSON.parse(storedValue) : defaultValue || null;
    } catch (error) {
      console.log("Unable to parse value from localStorage", error);
      return defaultValue;
    }
  });

  // stable references, so consumers can use them in effect dependencies
  const updateLocalStorage = useCallback((newValue) => setState(newValue), []);
  const deleteFromLocalStorage = useCallback(() => setState(null), []);

  useEffect(() => {
    if (state !== null) {
      localStorage.setItem(key, JSON.stringify(state));
    } else {
      localStorage.removeItem(key);
    }
  }, [key, state]);

  return { state, updateLocalStorage, deleteFromLocalStorage };
}

export default useLocalStorage;
