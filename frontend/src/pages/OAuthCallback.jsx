import { useEffect, useRef, useState } from "react";
import { useLocation, useNavigate } from "react-router-dom";
import styled from "styled-components";
import toast from "react-hot-toast";
import { useAuthContext } from "../context/AuthContext";
import Spinner from "../ui/Spinner";
import { peekReturnPath } from "../helpers/returnPath";
import {
  googleLoginErrorMessage,
  parseGoogleCallback,
} from "../features/authentication/googleLogin";

const FullPage = styled.div`
  height: 100vh;
  background-color: var(--color-brand-100);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2rem;
  font-size: 1.8rem;
  color: var(--color-grey-700);
  text-align: center;
  padding: 2rem;
`;

/** Landing page of the Google sign-in redirect: stores the JWT and continues into the app. */
function OAuthCallback() {
  const { updateJwt, jwt, user, isAuthenticating } = useAuthContext();
  const navigate = useNavigate();
  const location = useLocation();
  const handled = useRef(false);
  const [receivedToken, setReceivedToken] = useState(null);

  // 1. read the result once and remove the token from the address bar and browser history
  useEffect(() => {
    if (handled.current) return;
    handled.current = true;

    const { token, error } = parseGoogleCallback(location.search, location.hash);
    window.history.replaceState(null, "", location.pathname);

    if (error) {
      toast.error(googleLoginErrorMessage(error));
      navigate("/login", { replace: true });
      return;
    }
    setReceivedToken(token);
    updateJwt(token);
  }, [location, navigate, updateJwt]);

  // 2. once the auth context has verified the token, enter the app (or go back to login if it was rejected)
  useEffect(() => {
    if (!receivedToken || isAuthenticating) return;

    if (jwt === receivedToken && user) {
      toast.success("Signed in with Google");
      navigate(peekReturnPath() || "/dashboard", { replace: true });
    } else {
      navigate("/login", { replace: true });
    }
  }, [receivedToken, jwt, user, isAuthenticating, navigate]);

  return (
    <FullPage role="status">
      <Spinner />
      <p>Signing you in with Google…</p>
    </FullPage>
  );
}

export default OAuthCallback;
