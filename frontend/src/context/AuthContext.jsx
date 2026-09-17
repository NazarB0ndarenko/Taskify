import { createContext, useContext, useState, useEffect, useCallback } from "react";
import axios from "axios";
import toast from "react-hot-toast";
import useLocalStorage from "../hooks/useLocalStorage";
import Spinner from "../ui/Spinner";

const AuthContext = createContext(undefined);

// The backend answers requests with a missing, expired or invalid JWT with 403 (401 is accepted too).
const isRejectedSession = (error) => [401, 403].includes(error?.response?.status);

const AuthProvider = ({ children }) => {
  const {
    state: jwt,
    updateLocalStorage: updateJwt,
    deleteFromLocalStorage: logout,
  } = useLocalStorage("jwt", "");

  const [user, setUser] = useState(null);
  // the JWT whose identity check has finished (successfully or not)
  const [verifiedJwt, setVerifiedJwt] = useState(null);
  const [refreshCounter, setRefreshCounter] = useState(0);
  // the stored session is checked once before the app renders, so a returning user never sees the login page
  const [isInitialised, setIsInitialised] = useState(!jwt);

  const refreshUser = useCallback(() => setRefreshCounter((count) => count + 1), []);

  useEffect(() => {
    if (!jwt) {
      setUser(null);
      setVerifiedJwt(null);
      setIsInitialised(true);
      return;
    }

    let cancelled = false;
    axios
      .get(`${process.env.REACT_APP_API_URL}/identity`, {
        headers: { Authorization: `Bearer ${jwt}` },
      })
      .then((response) => {
        if (cancelled) return;
        setUser(response.data);
        setVerifiedJwt(jwt);
        setIsInitialised(true);
      })
      .catch((error) => {
        if (cancelled) return;
        setUser(null);
        setVerifiedJwt(jwt);
        setIsInitialised(true);
        if (isRejectedSession(error)) {
          // a stale token must not keep the app waiting forever: forget it and go back to the login page
          toast.error("Your session has expired. Please sign in again.");
          logout();
        } else {
          toast.error("Service is currently unavailable! Please, try again later!");
        }
      });

    return () => {
      cancelled = true;
    };
  }, [jwt, refreshCounter, logout]);

  // true while a stored JWT has not been checked against the backend yet
  const isAuthenticating = Boolean(jwt) && verifiedJwt !== jwt;

  return (
    <AuthContext.Provider
      value={{ user, jwt, updateJwt, logout, refreshUser, isAuthenticating }}
    >
      {isInitialised ? children : <Spinner />}
    </AuthContext.Provider>
  );
};

function useAuthContext() {
  const context = useContext(AuthContext);
  if (context === undefined)
    throw new Error("AuthContext must be used within a AuthProvider");

  return context;
}

export { AuthProvider, useAuthContext };
