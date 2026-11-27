import { useState } from "react";
import styled from "styled-components";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import toast from "react-hot-toast";
import { useAuthContext } from "../../context/AuthContext";
import { errorParser } from "../../helpers/functions";
import { useProjectContext } from "../../pages/Project";
import { getProjectMembers } from "../services/apiProjects";
import {
  assignMember,
  getAssignees,
  unassignMember,
} from "../services/apiTasks";
import Button from "../../ui/Button";
import Heading from "../../ui/Heading";
import LoadingMessage from "../../ui/LoadingMessage";
import Select from "../../ui/Select";

const StyledAssignedTo = styled.div`
  display: flex;
  flex-direction: column;
  gap: 0.8rem;
`;

const List = styled.ul`
  display: flex;
  flex-direction: column;
  gap: 0.6rem;
`;

const Assignee = styled.li`
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  font-size: 1.4rem;
  padding: 0.6rem 1rem;
  border-radius: 8px;
  background-color: var(--color-brand-100);
  overflow-wrap: anywhere;

  small {
    color: var(--color-grey-500);
  }
`;

const RemoveButton = styled.button`
  border: none;
  background: none;
  color: var(--color-red-700);
  font-size: 1.3rem;
  cursor: pointer;

  &:disabled {
    cursor: wait;
    opacity: 0.6;
  }
`;

const AssignRow = styled.div`
  display: flex;
  flex-wrap: wrap;
  gap: 1rem;
  align-items: center;

  select {
    flex: 1;
    min-width: 14rem;
  }
`;

const memberLabel = (member) => {
  const name = `${member.firstName ?? ""} ${member.lastName ?? ""}`.trim();
  return name ? `${name} (${member.email})` : member.email;
};

/**
 * Lists every assignee of the task (visible to all members). With `canAssign` (owners and managers, as on the
 * backend) members can also be assigned from a dropdown and removed.
 */
function TaskAssignedTo({ taskId, canAssign = false }) {
  const queryClient = useQueryClient();
  const { logout } = useAuthContext();
  const { project } = useProjectContext();
  const [selectedMemberId, setSelectedMemberId] = useState("");
  const [pendingMemberId, setPendingMemberId] = useState(null);

  const assigneesQuery = useQuery({
    queryKey: ["task-assignees", taskId],
    queryFn: () => getAssignees(taskId),
    retry: 1,
  });
  // all members on one page; shares the ["project", "members"] prefix, so kicking a member refreshes it
  const membersQuery = useQuery({
    queryKey: ["project", "members", project.id, "all"],
    queryFn: () => getProjectMembers({ projectId: project.id }),
    retry: 1,
  });

  const assignees = assigneesQuery.data?.assignees || [];
  const members = membersQuery.data?.content || [];
  const memberById = new Map(
    members.map((member) => [member.projectMemberId, member]),
  );
  const assignedIds = new Set(assignees.map((assignee) => assignee.memberId));
  const assignable = members.filter(
    (member) => !assignedIds.has(member.projectMemberId),
  );

  async function run(memberId, request, successMessage) {
    setPendingMemberId(memberId);
    try {
      await request();
      toast.success(successMessage);
      queryClient.invalidateQueries({ queryKey: ["task-assignees", taskId] });
      queryClient.invalidateQueries({ queryKey: ["tasks"] });
      return true;
    } catch (error) {
      errorParser(error, logout);
      return false;
    } finally {
      setPendingMemberId(null);
    }
  }

  function assign() {
    const memberId = Number(selectedMemberId);
    if (!memberId) return;
    run(memberId, () => assignMember(taskId, memberId), "Member assigned").then(
      (assigned) => {
        if (assigned) setSelectedMemberId("");
      },
    );
  }

  return (
    <StyledAssignedTo>
      <Heading as="h5">Assignees:</Heading>
      {assigneesQuery.isLoading ? (
        <LoadingMessage>Loading assignees…</LoadingMessage>
      ) : assigneesQuery.isError ? (
        <p>Assignees could not be loaded.</p>
      ) : assignees.length === 0 ? (
        <p>Nobody is assigned yet.</p>
      ) : (
        <List aria-label="Assignees">
          {assignees.map((assignee) => {
            const member = memberById.get(assignee.memberId);
            return (
              <Assignee key={assignee.memberId}>
                <span>{member ? memberLabel(member) : assignee.email}</span>
                {canAssign && (
                  <RemoveButton
                    type="button"
                    onClick={() =>
                      run(
                        assignee.memberId,
                        () => unassignMember(taskId, assignee.memberId),
                        "Member unassigned",
                      )
                    }
                    disabled={pendingMemberId !== null}
                    aria-label={`Unassign ${assignee.email}`}
                  >
                    {pendingMemberId === assignee.memberId
                      ? "Removing…"
                      : "Remove"}
                  </RemoveButton>
                )}
              </Assignee>
            );
          })}
        </List>
      )}

      {!canAssign ? null : membersQuery.isError ? (
        <p>Project members could not be loaded.</p>
      ) : (
        <AssignRow>
          <Select
            name="assignee"
            aria-label="Member to assign"
            value={selectedMemberId}
            onChange={(e) => setSelectedMemberId(e.target.value)}
            disabled={membersQuery.isLoading || assignable.length === 0}
          >
            <option value="">
              {membersQuery.isLoading
                ? "Loading members…"
                : assignable.length === 0
                  ? "Everyone is already assigned"
                  : "Choose a member…"}
            </option>
            {assignable.map((member) => (
              <option
                key={member.projectMemberId}
                value={member.projectMemberId}
              >
                {memberLabel(member)}
              </option>
            ))}
          </Select>
          <Button
            type="button"
            size="small"
            onClick={assign}
            disabled={!selectedMemberId || pendingMemberId !== null}
          >
            {pendingMemberId !== null &&
            pendingMemberId === Number(selectedMemberId)
              ? "Assigning…"
              : "Assign"}
          </Button>
        </AssignRow>
      )}
    </StyledAssignedTo>
  );
}

export default TaskAssignedTo;
