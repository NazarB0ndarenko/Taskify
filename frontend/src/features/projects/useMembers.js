import { useQuery } from "@tanstack/react-query";
import { getProjectMembers } from "../services/apiProjects";
import useLogoutOnSessionExpiry from "../../hooks/useLogoutOnSessionExpiry";

function useMembers({ projectId, logout, page, sortDirection }) {
  const { data, isLoading, isSuccess, isError, error } = useQuery({
    queryKey: ["project", "members", projectId, page, sortDirection],
    queryFn: () => getProjectMembers({ projectId, page, sortDirection }),
    retry: 1,
  });

  useLogoutOnSessionExpiry(error, logout);

  return {
    members: data?.content,
    totalPages: data?.totalPages,
    isLoading,
    isSuccess,
    isError,
  };
}

export default useMembers;
