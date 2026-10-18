import { useState } from "react";
import styled from "styled-components";
import { useQueryClient } from "@tanstack/react-query";
import toast from "react-hot-toast";
import { useAuthContext } from "../../context/AuthContext";
import { errorParser } from "../../helpers/functions";
import { sendInvitation } from "../services/apiProjects";
import Button from "../../ui/Button";
import Field from "../../ui/Field";
import Input from "../../ui/Input";

const StyledForm = styled.form`
  display: flex;
  flex-wrap: wrap;
  gap: 1.6rem;
  align-items: flex-end;
`;

// light check for obvious typos; the backend validates the address and that the account exists
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

function InvitationForm({ projectId }) {
  const queryClient = useQueryClient();
  const { logout } = useAuthContext();
  const [email, setEmail] = useState("");
  const [isSending, setIsSending] = useState(false);

  async function onSubmit(e) {
    e.preventDefault();
    const address = email.trim();
    if (!EMAIL_PATTERN.test(address)) {
      toast.error("Enter a valid email address.");
      return;
    }
    setIsSending(true);
    try {
      await sendInvitation(projectId, address, queryClient);
      setEmail("");
    } catch (error) {
      errorParser(error, logout);
    } finally {
      setIsSending(false);
    }
  }

  return (
    <StyledForm onSubmit={onSubmit} aria-label="Invite a user">
      <Field>
        Invite a user by email
        <Input
          type="email"
          name="inviteEmail"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          placeholder="user@example.com"
        />
        <small>They need a Taskify account and will get an email with the invitation.</small>
      </Field>
      <Button disabled={isSending || !email.trim()}>
        {isSending ? "Sending…" : "Send invitation"}
      </Button>
    </StyledForm>
  );
}

export default InvitationForm;
