import { useQuery } from "@tanstack/react-query";
import { getAllComments } from "../services/apiTasks";
import useLogoutOnSessionExpiry from "../../hooks/useLogoutOnSessionExpiry";

function useTaskDiscussions({ taskId, logout }) {
  const {
    data: comments,
    isLoading,
    isSuccess,
    isError,
    error,
  } = useQuery({
    queryKey: ["task-discussions", taskId],
    queryFn: () => getAllComments(taskId),
    retry: 1,
  });

  useLogoutOnSessionExpiry(error, logout);

  return {
    comments,
    isLoading,
    isSuccess,
    isError,
  };
}

export default useTaskDiscussions;
