import { useQuery } from "@tanstack/react-query";
import { getProjectInfo } from "../services/apiProjects";
import useLogoutOnSessionExpiry from "../../hooks/useLogoutOnSessionExpiry";

function useProject({ projectId, logout }) {
  const {
    data: project,
    isLoading,
    isSuccess,
    isError,
    error,
  } = useQuery({
    queryKey: ["project", projectId],
    queryFn: () => getProjectInfo(projectId),
    retry: 1,
  });

  useLogoutOnSessionExpiry(error, logout);

  return {
    project,
    isLoading,
    isSuccess,
    isError,
    error,
  };
}

export default useProject;
