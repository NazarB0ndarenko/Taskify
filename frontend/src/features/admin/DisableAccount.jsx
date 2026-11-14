import { useState } from "react";
import styled from "styled-components";
import { disableUser } from "../services/apiAdmin";
import ConfirmForm from "../projects/ConfirmForm";
import Button from "../../ui/Button";
import Field from "../../ui/Field";
import Input from "../../ui/Input";
import { Modal } from "../../ui/Modal";

const Row = styled.div`
  display: flex;
  flex-wrap: wrap;
  gap: 1.6rem;
  align-items: flex-end;
`;

function DisableAccount() {
  const [email, setEmail] = useState("");
  const trimmedEmail = email.trim();

  return (
    <Row>
      <Field>
        Email of the account
        <Input
          type="email"
          name="disableEmail"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          placeholder="user@example.com"
        />
      </Field>
      <Modal
        triggerElement={
          <Button variation="danger" disabled={!trimmedEmail}>
            Disable account
          </Button>
        }
      >
        <ConfirmForm
          heading="Disable this account?"
          width={40}
          action={async () => {
            await disableUser(trimmedEmail);
            setEmail("");
          }}
        >
          <p>
            {trimmedEmail} will no longer be able to sign in. Taskify has no way to re-enable an
            account, so this cannot be undone here.
          </p>
        </ConfirmForm>
      </Modal>
    </Row>
  );
}

export default DisableAccount;
