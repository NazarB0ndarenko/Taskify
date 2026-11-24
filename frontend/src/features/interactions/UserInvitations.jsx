import { useQueryClient } from "@tanstack/react-query";
import { CellActions, StyledTable } from "../../ui/StyledTable";
import TableScroll from "../../ui/TableScroll";
import { Modal } from "../../ui/Modal";
import Button from "../../ui/Button";
import ConfirmForm from "../projects/ConfirmForm";
import { formatDate } from "../../helpers/functions";
import styled from "styled-components";
import { useSearchParams } from "react-router-dom";
import { acceptInvitation, declineInvitation } from "../services/apiProjects";
import NoDataMessage from "../../ui/NoDataMessage";
import PersonInfo from "../../ui/PersonInfo";

// the invitation an email link points to (/interactions/invitations?invitation=<id>)
const highlighted = {
  outline: "3px solid var(--color-brand-600)",
  outlineOffset: "-3px",
};

const Notice = styled.p`
  font-size: 1.4rem;
  padding: 1.2rem 1.6rem;
  border-radius: 8px;
  color: var(--color-yellow-700);
  background-color: var(--color-yellow-100);
`;

export const UserInvitations = ({ invitations }) => {
  const queryClient = useQueryClient();
  const [searchParams] = useSearchParams();
  const linkedId = Number(searchParams.get("invitation")) || null;
  const linkedIsPending = invitations?.some(
    (invitation) => invitation.id === linkedId,
  );
  const notice = linkedId && invitations && !linkedIsPending && (
    <Notice role="status">
      This invitation is no longer pending: it was already accepted or declined,
      or the project owner cancelled it.
    </Notice>
  );

  if (!invitations?.length) {
    return (
      <>
        {notice}
        <NoDataMessage subject="invitations" />
      </>
    );
  }

  return (
    <>
      {notice}
      <TableScroll>
        <StyledTable $hasFooter={false}>
          <thead>
            <tr>
              <th>Project Id</th>
              <th>Project</th>
              <th>Sent on</th>
              <th>Owner</th>
              <th>Action</th>
            </tr>
          </thead>
          <tbody>
            {invitations?.map((invitation) => {
              return (
                <tr
                  key={invitation.id}
                  style={invitation.id === linkedId ? highlighted : undefined}
                  aria-current={invitation.id === linkedId ? "true" : undefined}
                >
                  <td>{invitation.project.id}</td>
                  <td>{invitation.project.title}</td>
                  <td>{formatDate(invitation.initAt)}</td>
                  <td>
                    <PersonInfo person={invitation.owner} />
                  </td>
                  <td>
                    <CellActions>
                      <Modal
                        triggerElement={
                          <Button size="small" variation="primary">
                            Accept
                          </Button>
                        }
                      >
                        <ConfirmForm
                          action={async () =>
                            acceptInvitation(invitation.id, queryClient)
                          }
                        >
                          Are you sure you want to accept this invitation?
                        </ConfirmForm>
                      </Modal>

                      <Modal
                        triggerElement={
                          <Button size="small" variation="danger">
                            Decline
                          </Button>
                        }
                      >
                        <ConfirmForm
                          action={async () =>
                            declineInvitation(invitation.id, queryClient)
                          }
                        >
                          Are you sure you want to decline this invitation?
                        </ConfirmForm>
                      </Modal>
                    </CellActions>
                  </td>
                </tr>
              );
            })}
          </tbody>
        </StyledTable>
      </TableScroll>
    </>
  );
};
