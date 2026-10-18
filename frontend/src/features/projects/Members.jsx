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

  if (isLoading || members?.length === 0) return null;

  const columns = Object.keys(members[0]);
  return (
    <>
      <HeaderLine>
        <Heading spacing={2} as="h1">
          Project members
        </Heading>
        <SelectUnit>
          <label htmlFor="sortDirection">Sort direction</label>
          <select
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
          </select>
        </SelectUnit>
      </HeaderLine>
      <StyledTable style={{ width: "70%", margin: "0 auto" }} hasFooter={true}>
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
                    <select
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
                    </select>
                  ) : (
                    ROLE_LABELS[member.projectRole] || member.projectRole
                  )}
                </td>
                <td>
                  {canManageProject && userId !== member.userId && (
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
                        Are you sure you want to remove this member from the
                        project?
                      </ConfirmForm>
                    </Modal>
                  )}
                </td>
              </tr>
            );
          })}
        </tbody>
        <tfoot>
          <tr>
            <td className="footer-pagination" colSpan={columns.length}>
              <Pagination pagesTotal={totalPages} />
            </td>
          </tr>
        </tfoot>
      </StyledTable>
    </>
  );
}

export default Members;
