import { useEffect, useState } from "react";
import styled from "styled-components";
import { FcGoogle } from "react-icons/fc";
import Button from "../../ui/Button";
import { googleLoginUrl } from "./googleLogin";

const StyledGoogleButton = styled(Button)`
  gap: 1rem;
  width: 100%;

  &:disabled {
    cursor: wait;
    opacity: 0.7;
  }

  svg {
    font-size: 2rem;
  }
`;

const Divider = styled.p`
  display: flex;
  align-items: center;
  gap: 1rem;
  color: var(--color-grey-500);
  font-size: 1.4rem;

  &::before,
  &::after {
    content: "";
    flex: 1;
    border-top: 1px solid var(--color-grey-200);
  }
`;

function GoogleLoginButton({ label = "Continue with Google" }) {
  const [isRedirecting, setIsRedirecting] = useState(false);

  // when the user comes back with the browser's back button the page may be restored from cache
  useEffect(() => {
    const reset = (event) => event.persisted && setIsRedirecting(false);
    window.addEventListener("pageshow", reset);
    return () => window.removeEventListener("pageshow", reset);
  }, []);

  function startGoogleLogin() {
    if (isRedirecting) return; // only one sign-in attempt at a time
    setIsRedirecting(true);
    window.location.assign(googleLoginUrl());
  }

  return (
    <>
      <Divider>or</Divider>
      <StyledGoogleButton
        type="button"
        variation="secondary"
        onClick={startGoogleLogin}
        disabled={isRedirecting}
        aria-busy={isRedirecting}
      >
        <FcGoogle aria-hidden="true" />
        {isRedirecting ? "Redirecting to Google…" : label}
      </StyledGoogleButton>
    </>
  );
}

export default GoogleLoginButton;
