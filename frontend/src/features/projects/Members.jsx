import { useParams, useSearchParams } from "react-router-dom";
import { useAuthContext } from "../../context/AuthContext";
import useMembers from "./useMembers";
import { StyledTable } from "../../ui/StyledTable";
import Pagination from "../../ui/Pagination";
import Heading from "../../ui/Heading";
import { SelectUnit } from "../../ui/SelectUnit";
import { HeaderLine } from "../../ui/HeaderLine";
import { ProjectContext } from "../../pages/Project";
import { useContext, useState } from "react";
import { formatDate } from "../../helpers/functions";
import Button from "../../ui/Button";
import { Modal } from "../../ui/Modal";
import ConfirmForm from "./ConfirmForm";
import { changeMemberRole, kickMember } from "../services/apiProjects";
import { errorParser } from "../../helpers/functions";
import { PROJECT_ROLES } from "./projectPermissions";
import { useQueryClient } from "@tanstack/react-query";
import Select from "../../ui/Select";
import Panel from "../../ui/Panel";
import TableScroll from "../../ui/TableScroll";
import LoadingMessage from "../../ui/LoadingMessage";
import NoDataMessage from "../../ui/NoDataMessage";

const ROLE_LABELS = { OWNER: "Owner", MANAGER: "Manager", USER: "Member" };

function Members() {
  const { logout } = useAuthContext();
  const { id } = useParams();

  const [searchParams, setSearchParams] = useSearchParams();

  const getParamOrDefault = (param, defaultValue) => {
    return searchParams.get(param) ?? defaultValue;
  };

  const page = Number(getParamOrDefault("page", 1));
  const sortDirection = getParamOrDefault("sortDirection", "desc");

  const { members, totalPages, isLoading } = useMembers({
    logout,
    projectId: id,
    page,
    sortDirection,
  });

  const { canManageProject, userId } = useContext(ProjectContext);
  const queryClient = useQueryClient();
  const [changingMemberId, setChangingMemberId] = useState(null);

  async function changeRole(member, role) {
    setChangingMemberId(member.projectMemberId);
    try {
      await changeMemberRole(
        Number(id),
        member.projectMemberId,
        role,
        queryClient,
      );
    } catch (e) {
      errorParser(e, logout);
    } finally {
      setChangingMemberId(null);
    }
  }

  const columnCount = canManageProject ? 6 : 5;
  return (
    <Panel>
      <HeaderLine>
        <Heading spacing={2} as="h2">
          Project members
        </Heading>
        <SelectUnit>
          <label htmlFor="sortDirection">Sort direction</label>
          <Select
            $compact
            onChange={(e) => {
              searchParams.set("sortDirection", e.target.value);
              setSearchParams(searchParams);
            }}
            value={sortDirection}
            name="sortDirection"
            id="sortDirection"
          >
            <option value="desc">Descending</option>
            <option value="asc">Ascending</option>
          </Select>
        </SelectUnit>
      </HeaderLine>
      {isLoading ? (
        <LoadingMessage>Loading members…</LoadingMessage>
      ) : !members?.length ? (
        <NoDataMessage subject="members" />
      ) : (
        <TableScroll>
          <StyledTable $hasFooter={true}>
            <thead>
              <tr>
                <th>Id</th>
                <th>Name</th>
                <th>Surname</th>
                <th>Join date</th>
                <th>Role</th>
                {canManageProject && <th>Action</th>}
              </tr>
            </thead>
            <tbody>
              {members.map((member, rowIndex) => {
                return (
                  <tr key={rowIndex}>
                    <td>{member.projectMemberId}</td>
                    <td>{member.firstName}</td>
                    <td>{member.lastName}</td>
                    <td>{formatDate(member.joinDate)}</td>
                    <td>
                      {/* the owner can make members managers and back; the owner's own role is fixed */}
                      {canManageProject &&
                      member.projectRole !== PROJECT_ROLES.OWNER ? (
                        <Select
                          $compact
                          aria-label={`Role of ${member.email}`}
                          value={member.projectRole}
                          disabled={changingMemberId === member.projectMemberId}
                          onChange={(e) => changeRole(member, e.target.value)}
                        >
                          <option value={PROJECT_ROLES.USER}>
                            {ROLE_LABELS.USER}
                          </option>
                          <option value={PROJECT_ROLES.MANAGER}>
                            {ROLE_LABELS.MANAGER}
                          </option>
                        </Select>
                      ) : (
                        ROLE_LABELS[member.projectRole] || member.projectRole
                      )}
                    </td>
                    {canManageProject && (
                      <td>
                        {userId !== member.userId && (
                          <Modal
                            triggerElement={
                              <Button size="small" variation="danger">
                                Remove from project
                              </Button>
                            }
                          >
                            <ConfirmForm
                              action={async () =>
                                kickMember(member.projectMemberId, queryClient)
                              }
                            >
                              Are you sure you want to remove this member from
                              the project?
                            </ConfirmForm>
                          </Modal>
                        )}
                      </td>
                    )}
                  </tr>
                );
              })}
            </tbody>
            <tfoot>
              <tr>
                <td className="footer-pagination" colSpan={columnCount}>
                  <Pagination pagesTotal={totalPages} />
                </td>
              </tr>
            </tfoot>
          </StyledTable>
        </TableScroll>
      )}
    </Panel>
  );
}

export default Members;
