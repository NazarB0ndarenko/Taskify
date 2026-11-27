import { useQueryClient } from "@tanstack/react-query";
import { StyledTable } from "../../ui/StyledTable";
import TableScroll from "../../ui/TableScroll";
import { Modal } from "../../ui/Modal";
import Button from "../../ui/Button";
import ConfirmForm from "../projects/ConfirmForm";
import { formatDate } from "../../helpers/functions";
import { cancelApplication } from "../services/apiProjects";
import NoDataMessage from "../../ui/NoDataMessage";
import PersonInfo from "../../ui/PersonInfo";

export const UserApplications = ({ applications }) => {
  const queryClient = useQueryClient();

  if (!applications?.length) {
    return <NoDataMessage subject="applications" />;
  }

  return (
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
          {applications?.map((applications, rowIndex) => {
            return (
              <tr key={rowIndex}>
                <td>{applications.project.id}</td>
                <td>{applications.project.title}</td>
                <td>{formatDate(applications.initAt)}</td>
                <td>
                  <PersonInfo person={applications.owner} />
                </td>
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
                        cancelApplication(applications.id, queryClient)
                      }
                    >
                      Are you sure you want to cancel this application?
                    </ConfirmForm>
                  </Modal>
                </td>
              </tr>
            );
          })}
        </tbody>
      </StyledTable>
    </TableScroll>
  );
};
