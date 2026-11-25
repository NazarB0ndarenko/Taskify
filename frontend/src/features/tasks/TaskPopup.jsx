import styled from "styled-components";
import Heading from "../../ui/Heading";
import TaskComments from "./TaskComments";
import { useProjectContext } from "../../pages/Project";
import Button from "../../ui/Button";
import { useQueryClient } from "@tanstack/react-query";
import { errorParser, formatDate } from "../../helpers/functions";
import { useState } from "react";
import TaskEditForm, { TASK_PRIORITIES } from "./TaskEditForm";
import { deleteTask, updateTaskStatus } from "../services/apiTasks";
import toast from "react-hot-toast";
import { useAuthContext } from "../../context/AuthContext";
import { useModalContext } from "../../ui/Modal";
import TaskAssignedTo from "./TaskAssignedTo";
import Select from "../../ui/Select";
import { media } from "../../styles/breakpoints";

const TaskInfo = styled.div`
  width: min(76rem, 82vw);
  display: flex;
  flex-direction: column;
  gap: 2rem;
`;

const InfoUnit = styled.div`
  display: flex;
  flex-direction: column;
  gap: 0.4rem;
  align-items: flex-start;

  p {
    font-style: italic;
    overflow-wrap: anywhere;
  }
`;

const Units = styled.div`
  flex: 1 1 0;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 1.6rem;
`;

const Row = styled.div`
  display: flex;
  justify-content: space-between;
  gap: 3.2rem;

  /* title row: keep the heading from pushing the buttons out of the dialog */
  & > h2 {
    min-width: 0;
    overflow-wrap: anywhere;
    padding-right: 2.4rem; /* clear of the dialog's close button */
  }

  ${media.tablet} {
    flex-direction: column;
    gap: 2.4rem;
  }
`;

const Actions = styled.div`
  display: flex;
  flex-wrap: wrap;
  gap: 1rem;
  align-self: flex-start;
  flex-shrink: 0;
`;

const TASK_STATUSES = [
  { value: "TODO", label: "To Do" },
  { value: "IN_PROGRESS", label: "In Progress" },
  { value: "FOR_REVIEW", label: "For Review" },
  { value: "DONE", label: "Done" },
];

/**
 * @param onTaskChange receives the fields returned by the backend after an edit or status change, so the
 *                     open popup shows them right away (the board refreshes separately)
 */
function TaskPopup({ task, onTaskChange = () => {} }) {
  const { canManageTasks, canComment } = useProjectContext();
  const { logout } = useAuthContext();
  const { close } = useModalContext();
  const queryClient = useQueryClient();
  const [isEditing, setIsEditing] = useState(false);
  const [isChangingStatus, setIsChangingStatus] = useState(false);

  async function handleDelete() {
    try {
      await deleteTask(task.id);
      toast.success("Task deleted.");
      queryClient.invalidateQueries({ queryKey: ["tasks"] });
      close();
    } catch (e) {
      errorParser(e, logout);
    }
  }

  async function changeStatus(e) {
    const newStatus = e.target.value;
    setIsChangingStatus(true);
    try {
      const updated = await updateTaskStatus(task.id, newStatus);
      toast.success("Changed status");
      onTaskChange(updated || { status: newStatus });
      queryClient.invalidateQueries({ queryKey: ["tasks"] });
    } catch (e) {
      errorParser(e, logout);
    } finally {
      setIsChangingStatus(false);
    }
  }

  return (
    <TaskInfo>
      <Row>
        <Heading as="h2">{task.title}</Heading>
        {canManageTasks && !isEditing && (
          <Actions>
            <Button variation="secondary" onClick={() => setIsEditing(true)}>
              Edit
            </Button>
            <Button onClick={handleDelete} variation="danger">
              Delete
            </Button>
          </Actions>
        )}
      </Row>

      {isEditing ? (
        <TaskEditForm
          task={task}
          onDone={() => setIsEditing(false)}
          onSaved={onTaskChange}
        />
      ) : (
        <Row>
          <Units>
            <InfoUnit>
              <Heading as="h5">Description:</Heading>
              <p>{task.description || "No description for this task..."}</p>
            </InfoUnit>
            <InfoUnit>
              <Heading as="h5">Priority:</Heading>
              <p>
                {TASK_PRIORITIES.find((p) => p.value === task.priority)
                  ?.label || "No priority for this task..."}
              </p>
            </InfoUnit>
            <InfoUnit>
              <Heading as="h5">Status:</Heading>
              {canManageTasks ? (
                <Select
                  onChange={changeStatus}
                  disabled={isChangingStatus}
                  value={task.status}
                  id="status"
                  name="status"
                >
                  {TASK_STATUSES.map((status) => (
                    <option key={status.value} value={status.value}>
                      {status.label}
                    </option>
                  ))}
                </Select>
              ) : (
                <p>
                  {TASK_STATUSES.find((s) => s.value === task.status)?.label ||
                    task.status}
                </p>
              )}
            </InfoUnit>
            <InfoUnit>
              <Heading as="h5">Deadline:</Heading>
              <p>
                {task.deadline
                  ? formatDate(task.deadline)
                  : "No deadline for this task..."}
              </p>
            </InfoUnit>
            {/* every member sees assignees and comments; assigning stays with owners and managers */}
            <TaskAssignedTo taskId={task.id} canAssign={canManageTasks} />
          </Units>
          {canComment && <TaskComments taskId={task.id} />}
        </Row>
      )}
    </TaskInfo>
  );
}

export default TaskPopup;
