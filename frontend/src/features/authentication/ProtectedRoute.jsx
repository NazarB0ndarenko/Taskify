import styled from "styled-components";
import { useEffect } from "react";
import { Navigate, useLocation } from "react-router-dom";
import { clearReturnPath, saveReturnPath } from "../../helpers/returnPath";
import Spinner from "../../ui/Spinner";
import { useAuthContext } from "../../context/AuthContext";

const FullPage = styled.div`
  height: 100vh;
  background-color: var(--color-grey-50);
  display: flex;
  align-items: center;
  justify-content: center;
`;

function ProtectedRoute({ children }) {
  const { user, isAuthenticating } = useAuthContext();
  const location = useLocation();
  const canEnter = !isAuthenticating && user?.emailVerified;

  // the user has arrived where they wanted to go: forget the remembered page
  useEffect(() => {
    if (canEnter) clearReturnPath();
  }, [canEnter]);

  // a stored or freshly received JWT is still being checked against the backend
  if (isAuthenticating) {
    return (
      <FullPage>
        <Spinner />
      </FullPage>
    );
  }

  // no session, or the session was rejected (the context then clears the JWT)
  if (!user) {
    // e.g. an invitation link opened while signed out: come back here after signing in
    saveReturnPath(location.pathname + location.search);
    return <Navigate to="/login" replace />;
  }

  // signed in, but the email still has to be verified before the app can be used
  if (!user.emailVerified) {
    saveReturnPath(location.pathname + location.search);
    return <Navigate to="/verify-email" replace />;
  }

  return <div>{children}</div>;
}

export default ProtectedRoute;
