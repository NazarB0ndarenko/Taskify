import { useParams } from "react-router-dom";
import { useAuthContext } from "../../context/AuthContext";
import Heading from "../../ui/Heading";
import { OptionParameter } from "../../ui/OptionParameter";
import { CellActions, StyledTable } from "../../ui/StyledTable";
import TableScroll from "../../ui/TableScroll";
import { TableContainer } from "../../ui/TableContainer";
import Panel from "../../ui/Panel";
import useProjectInteractions from "./useProjectInteractions";
import Button from "../../ui/Button";
import ButtonLink from "../../ui/ButtonLink";
import { useQueryClient } from "@tanstack/react-query";
import { Modal } from "../../ui/Modal";
import ConfirmForm from "./ConfirmForm";
import { formatDate } from "../../helpers/functions";
import { acceptApplication, declineApplication } from "../services/apiProjects";
import NoDataMessage from "../../ui/NoDataMessage";

function ProjectApplications() {
  const { logout } = useAuthContext();
  const projectId = +useParams().id;
  const queryClient = useQueryClient();
  const { interactions: applications } = useProjectInteractions({
    type: "applications",
    logout,
    projectId,
  });

  return (
    <>
      <Heading spacing={2} as="h2">
        Project Applications
      </Heading>
      <TableContainer>
        <Panel>
          {applications?.length ? (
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
                  {applications?.map((application, rowIndex) => {
                    return (
                      <tr key={rowIndex}>
                        <td>{application.user.email}</td>
                        <td>{formatDate(application.initAt)}</td>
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
                                  acceptApplication(application.id, queryClient)
                                }
                              >
                                Are you sure you want to accept this user as a
                                member of the project?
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
                                  declineApplication(
                                    application.id,
                                    queryClient,
                                  )
                                }
                              >
                                Are you sure you want to decline this user as a
                                member of the project?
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
          ) : (
            <NoDataMessage subject="applications" />
          )}
        </Panel>

        <OptionParameter style={{ display: "flex", justifyContent: "center" }}>
          <ButtonLink
            to={`/projects/${projectId}/owner-panel/invitations`}
            $size="large"
          >
            Check invitations
          </ButtonLink>
        </OptionParameter>
      </TableContainer>
    </>
  );
}

export default ProjectApplications;
