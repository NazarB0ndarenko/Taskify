import { useState } from "react";
import styled from "styled-components";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useAuthContext } from "../../context/AuthContext";
import useLogoutOnSessionExpiry from "../../hooks/useLogoutOnSessionExpiry";
import { addModerator, getModerators, removeModerator } from "../services/apiAdmin";
import ConfirmForm from "../projects/ConfirmForm";
import Button from "../../ui/Button";
import Field from "../../ui/Field";
import Input from "../../ui/Input";
import LoadingMessage from "../../ui/LoadingMessage";
import { Modal } from "../../ui/Modal";
import NoDataMessage from "../../ui/NoDataMessage";
import { StyledEmptyMessage } from "../../ui/StyledEmptyMessage";
import { StyledTable } from "../../ui/StyledTable";
import TableScroll from "../../ui/TableScroll";

const AddRow = styled.div`
  display: flex;
  flex-wrap: wrap;
  gap: 1.6rem;
  align-items: flex-end;
`;

function Moderators() {
  const { logout } = useAuthContext();
  const queryClient = useQueryClient();
  const [email, setEmail] = useState("");
  const { data: moderators, isLoading, isError, error } = useQuery({
    queryKey: ["admin", "moderators"],
    queryFn: getModerators,
    retry: 1,
  });
  useLogoutOnSessionExpiry(error, logout);

  const trimmedEmail = email.trim();

  return (
    <>
      <AddRow>
        <Field>
          Email of an existing user
          <Input
            type="email"
            name="moderatorEmail"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder="user@example.com"
          />
        </Field>
        <Modal triggerElement={<Button disabled={!trimmedEmail}>Make moderator</Button>}>
          <ConfirmForm
            heading="Add moderator?"
            width={40}
            action={async () => {
              await addModerator(trimmedEmail, queryClient);
              setEmail("");
            }}
          >
            <p>
              {trimmedEmail} will review reports and will no longer use projects and tasks.
            </p>
          </ConfirmForm>
        </Modal>
      </AddRow>

      {isLoading ? (
        <LoadingMessage>Loading moderators…</LoadingMessage>
      ) : isError ? (
        <StyledEmptyMessage>Moderators could not be loaded. Try again later.</StyledEmptyMessage>
      ) : !moderators?.length ? (
        <NoDataMessage subject="moderators" />
      ) : (
        <TableScroll>
          <StyledTable $hasFooter={false}>
            <thead>
              <tr>
                <th>Name</th>
                <th>Email</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {moderators.map((moderator) => (
                <tr key={moderator.id}>
                  <td>{`${moderator.firstName ?? ""} ${moderator.lastName ?? ""}`.trim()}</td>
                  <td>{moderator.email}</td>
                  <td>
                    <Modal
                      triggerElement={
                        <Button size="small" variation="danger">
                          Remove
                        </Button>
                      }
                    >
                      <ConfirmForm
                        heading="Remove moderator?"
                        width={40}
                        action={() => removeModerator(moderator.email, queryClient)}
                      >
                        <p>{moderator.email} will become a regular user again.</p>
                      </ConfirmForm>
                    </Modal>
                  </td>
                </tr>
              ))}
            </tbody>
          </StyledTable>
        </TableScroll>
      )}
    </>
  );
}

export default Moderators;
