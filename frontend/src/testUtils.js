import { act } from "react";
import { createRoot } from "react-dom/client";

// tell React that updates are wrapped in act() (silences "not configured to support act" warnings)
window.IS_REACT_ACT_ENVIRONMENT = true;

/** Minimal render helper (the project has no @testing-library dependency). */
export function render(ui) {
  const container = document.createElement("div");
  document.body.appendChild(container);
  const root = createRoot(container);
  act(() => root.render(ui));
  return {
    container,
    unmount() {
      act(() => root.unmount());
      container.remove();
    },
  };
}

/** Lets pending promises (mocked requests) resolve and flushes the resulting React updates. */
export async function flush() {
  await act(async () => {
    await new Promise((resolve) => setTimeout(resolve, 0));
  });
}

/** Retries an assertion until it passes (e.g. after React Query has fetched), failing after ~1 second. */
export async function waitFor(assertion, attempts = 50) {
  let lastError;
  for (let i = 0; i < attempts; i++) {
    try {
      return assertion();
    } catch (error) {
      lastError = error;
      await act(async () => {
        await new Promise((resolve) => setTimeout(resolve, 20));
      });
    }
  }
  throw lastError;
}

export { act };
