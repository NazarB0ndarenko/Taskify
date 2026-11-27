import { useState } from "react";
import { Navigate } from "react-router-dom";
import styled from "styled-components";
import toast from "react-hot-toast";
import { useAuthContext } from "../context/AuthContext";
import { errorParser } from "../helpers/functions";
import {
  requestVerificationCode,
  submitVerificationCode,
} from "../features/services/apiUser";
import EntranceForm from "../ui/EntranceForm";
import Heading from "../ui/Heading";
import Logo from "../ui/Logo";
import { Form } from "../ui/Form";
import { FormLine } from "../ui/FormLine";
import Input from "../ui/Input";
import Button from "../ui/Button";
import Spinner from "../ui/Spinner";
import { peekReturnPath } from "../helpers/returnPath";

const Hint = styled.p`
  font-size: 1.6rem;
  overflow-wrap: anywhere;
  color: var(--color-grey-600);
  text-align: center;
  max-width: 45rem;
`;

const TextButton = styled.button`
  background: none;
  border: none;
  color: var(--color-brand-600);
  font-size: 1.4rem;
  text-decoration: underline;
  cursor: pointer;
`;

/** Shown to signed-in accounts whose email is not verified yet (instead of the app). */
function VerifyEmail() {
  const { user, logout, refreshUser, isAuthenticating } = useAuthContext();
  const [code, setCode] = useState("");
  const [isSending, setIsSending] = useState(false);
  const [codeSent, setCodeSent] = useState(false);
  const [isVerifying, setIsVerifying] = useState(false);

  if (isAuthenticating) return <Spinner />;
  if (!user) return <Navigate to="/login" replace />;
  if (user.emailVerified) return <Navigate to={peekReturnPath() || "/"} replace />;

  async function sendCode() {
    setIsSending(true);
    try {
      await requestVerificationCode();
      setCodeSent(true);
      toast.success(`We sent a verification code to ${user.email}`);
    } catch (e) {
      errorParser(e, logout);
    } finally {
      setIsSending(false);
    }
  }

  async function verify(e) {
    e.preventDefault();
    if (!code.trim()) return;
    setIsVerifying(true);
    try {
      await submitVerificationCode(code.trim());
      toast.success("Your email is verified!");
      refreshUser(); // the updated identity takes the user into the app
    } catch (e) {
      errorParser(e, logout);
      setIsVerifying(false);
    }
  }

  return (
    <EntranceForm>
      <Logo />
      <Heading as="h1">Verify your email</Heading>
      <Hint>
        Before you can use Taskify, confirm that <strong>{user.email}</strong>{" "}
        belongs to you. We will email you a code that is valid for 5 minutes.
      </Hint>
      <Button
        type="button"
        variation={codeSent ? "secondary" : "primary"}
        onClick={sendCode}
        disabled={isSending}
      >
        {isSending ? "Sending…" : codeSent ? "Resend code" : "Send code"}
      </Button>
      <Form onSubmit={verify}>
        <FormLine>
          <label htmlFor="verification-code">Code</label>
          <Input
            id="verification-code"
            name="code"
            value={code}
            onChange={(e) => setCode(e.target.value)}
            inputMode="numeric"
            autoComplete="one-time-code"
            placeholder="123456"
          />
        </FormLine>
        <Button disabled={isVerifying || !code.trim()}>
          {isVerifying ? "Verifying…" : "Verify"}
        </Button>
      </Form>
      <TextButton type="button" onClick={logout}>
        Sign out
      </TextButton>
    </EntranceForm>
  );
}

export default VerifyEmail;
