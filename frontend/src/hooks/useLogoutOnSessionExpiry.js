import { useEffect, useRef } from "react";
import toast from "react-hot-toast";

export function isSessionExpired(error) {
  return Boolean(error?.response?.data?.message?.includes("JWT expired"));
}

/** Shows a toast and logs the user out when a query fails because the JWT expired. */
function useLogoutOnSessionExpiry(error, logout) {
  // logout is recreated on every render by useLocalStorage, so keep it out of the effect deps
  const logoutRef = useRef(logout);
  logoutRef.current = logout;

  useEffect(() => {
    if (isSessionExpired(error)) {
      toast.error("Session expired... You will need to log in again.");
      logoutRef.current?.();
    }
  }, [error]);
}

export default useLogoutOnSessionExpiry;
