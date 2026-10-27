import { useQuery } from "@tanstack/react-query";
import { getAll } from "../services/apiTasks";
import useLogoutOnSessionExpiry from "../../hooks/useLogoutOnSessionExpiry";

/** @param status "todo" | "in_progress" | "for_review" | "done" */
function useTasks({ status, projectId, logout }) {
  const {
    data: tasks,
    isLoading,
    isSuccess,
    isError,
    error,
  } = useQuery({
    queryKey: ["tasks", projectId, status],
    queryFn: () => getAll(status, projectId),
    retry: 1,
  });

  useLogoutOnSessionExpiry(error, logout);

  return {
    tasks,
    isLoading,
    isSuccess,
    isError,
  };
}

export default useTasks;
