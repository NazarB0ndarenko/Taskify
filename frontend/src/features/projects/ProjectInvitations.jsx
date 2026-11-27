import { useParams } from "react-router-dom";
import { useAuthContext } from "../../context/AuthContext";
import Heading from "../../ui/Heading";
import { OptionParameter } from "../../ui/OptionParameter";
import { TableContainer } from "../../ui/TableContainer";
import useProjectInteractions from "./useProjectInteractions";
import Button from "../../ui/Button";
import ButtonLink from "../../ui/ButtonLink";
import { StyledTable } from "../../ui/StyledTable";
import TableScroll from "../../ui/TableScroll";
import { formatDate } from "../../helpers/functions";
import { Modal } from "../../ui/Modal";
import ConfirmForm from "./ConfirmForm";
import { useQueryClient } from "@tanstack/react-query";
import { cancelInvitation } from "../services/apiProjects";
import NoDataMessage from "../../ui/NoDataMessage";
import InvitationForm from "./InvitationForm";
import LoadingMessage from "../../ui/LoadingMessage";
import Panel from "../../ui/Panel";

function ProjectInvitations() {
  const { logout } = useAuthContext();
  const projectId = +useParams().id;
  const queryClient = useQueryClient();
  const { interactions: invitations, isLoading } = useProjectInteractions({
    type: "invitations",
    logout,
    projectId,
  });

  const emptyTable = <NoDataMessage subject="invitations" />;
  return (
    <>
      <Heading spacing={2} as="h2">
        Project Invitations
      </Heading>
      <Panel>
        <InvitationForm projectId={projectId} />
      </Panel>
      <TableContainer>
        <Panel>
          {isLoading ? (
            <LoadingMessage>Loading invitations…</LoadingMessage>
          ) : invitations?.length ? (
            <TableScroll>
              <StyledTable $hasFooter={true}>
                <thead>
                  <tr>
                    <th>Email</th>
                    <th>Sent on</th>
                    <th>Action</th>
                  </tr>
                </thead>
                <tbody>
                  {invitations?.map((invitation, rowIndex) => {
                    return (
                      <tr key={rowIndex}>
                        <td>{invitation.user.email}</td>
                        <td>{formatDate(invitation.initAt)}</td>
                        <td>
                          <Modal
                            triggerElement={
                              <Button size="small" variation="danger">
                                Cancel
                              </Button>
                            }
                          >
                            <ConfirmForm
                              action={async () =>
                                cancelInvitation(invitation.id, queryClient)
                              }
                            >
                              Are you sure you want to cancel this invitation?
                            </ConfirmForm>
                          </Modal>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </StyledTable>
            </TableScroll>
          ) : (
            emptyTable
          )}
        </Panel>

        <OptionParameter style={{ display: "flex", justifyContent: "center" }}>
          <ButtonLink
            to={`/projects/${projectId}/owner-panel/applications`}
            $size="large"
          >
            Check applications
          </ButtonLink>
        </OptionParameter>
      </TableContainer>
    </>
  );
}

export default ProjectInvitations;
