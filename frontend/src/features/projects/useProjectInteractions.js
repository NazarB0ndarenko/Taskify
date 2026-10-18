import { useQuery } from "@tanstack/react-query";
import { getProjectInteractions } from "../services/apiProjects";
import useLogoutOnSessionExpiry from "../../hooks/useLogoutOnSessionExpiry";

/** @param type "invitations" | "applications" */
function useProjectInteractions({ type, logout, projectId }) {
  const {
    data: interactions,
    isLoading,
    isSuccess,
    isError,
    error,
  } = useQuery({
    queryKey: ["project", "interactions", projectId, type],
    queryFn: () => getProjectInteractions(projectId, type),
    retry: 1,
  });

  useLogoutOnSessionExpiry(error, logout);

  return {
    interactions,
    isLoading,
    isSuccess,
    isError,
    error,
  };
}

export default useProjectInteractions;
