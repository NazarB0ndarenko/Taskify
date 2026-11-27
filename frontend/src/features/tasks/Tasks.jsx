import styled from "styled-components";
import { useState } from "react";
import TaskColumn from "./TaskColumn";
import TaskPopup from "./TaskPopup";
import { DialogWindow } from "../../ui/Modal";
import { Navigate, useParams } from "react-router-dom";
import { useProjectContext } from "../../pages/Project";
import { useAuthContext } from "../../context/AuthContext";
import { media } from "../../styles/breakpoints";

const StyledTasks = styled.div`
  width: 100%;
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 2.4rem;
  min-width: 0;
  align-items: start;

  ${media.laptop} {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  ${media.mobile} {
    grid-template-columns: minmax(0, 1fr);
    gap: 1.6rem;
  }
`;

const COLUMNS = [
  { status: "TODO", heading: "To Do" },
  { status: "IN_PROGRESS", heading: "In Progress" },
  { status: "FOR_REVIEW", heading: "For Review" },
  { status: "DONE", heading: "Completed" },
];

function Tasks() {
  const { logout } = useAuthContext();
  const { id: projectId } = useParams();
  const { canViewTasks } = useProjectContext();
  // the popup lives here, not in a column, so it stays open when a status change moves the task
  const [openTask, setOpenTask] = useState(null);

  // visitors of a public project are not members: the backend does not show them the tasks
  if (!canViewTasks) return <Navigate to="../members" replace />;

  return (
    <StyledTasks>
      {COLUMNS.map(({ status, heading }) => (
        <TaskColumn
          key={status}
          projectId={projectId}
          logout={logout}
          status={status}
          heading={heading}
          onOpenTask={setOpenTask}
        />
      ))}
      {openTask && (
        <DialogWindow onClose={() => setOpenTask(null)}>
          <TaskPopup
            task={openTask}
            onTaskChange={(changes) =>
              setOpenTask((task) => ({ ...task, ...changes }))
            }
          />
        </DialogWindow>
      )}
    </StyledTasks>
  );
}

export default Tasks;
