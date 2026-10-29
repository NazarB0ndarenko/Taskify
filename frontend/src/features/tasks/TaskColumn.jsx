import TasksList from "./TasksList";
import useTasks from "./useTasks";

/** One board column: loads the project's tasks with the given status and lists them. */
function TaskColumn({ projectId, logout, status, heading, onOpenTask }) {
  const { tasks } = useTasks({
    status: status.toLowerCase(),
    projectId,
    logout,
  });

  return (
    <TasksList
      status={status}
      projectId={projectId}
      cards={tasks}
      heading={heading}
      onOpenTask={onOpenTask}
    />
  );
}

export default TaskColumn;
