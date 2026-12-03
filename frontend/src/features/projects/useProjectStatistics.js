import { useQuery } from "@tanstack/react-query";
import { getProjectStatistics } from "../services/apiProjects";
import useLogoutOnSessionExpiry from "../../hooks/useLogoutOnSessionExpiry";

function useProjectStatistics({ projectId, logout }) {
  const { data, isLoading, isError, error } = useQuery({
    queryKey: ["project", "statistics", projectId],
    queryFn: () => getProjectStatistics(projectId),
    retry: 1,
    // task changes happen on the board, so refetch whenever the tab is opened
    staleTime: 0,
  });

  useLogoutOnSessionExpiry(error, logout);

  return { statistics: data, isLoading, isError };
}

export default useProjectStatistics;
