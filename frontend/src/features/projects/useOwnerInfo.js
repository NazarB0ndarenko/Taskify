import { useQuery } from "@tanstack/react-query";
import { getOwnerPrivateInfo } from "../services/apiProjects";
import useLogoutOnSessionExpiry from "../../hooks/useLogoutOnSessionExpiry";

function useOwnerInfo({ projectId, logout }) {
  const { data, isLoading, isSuccess, isError, error } = useQuery({
    queryKey: ["project", "config", projectId],
    queryFn: () => getOwnerPrivateInfo(projectId),
    retry: 1,
  });

  useLogoutOnSessionExpiry(error, logout);

  return {
    maxParticipants: data?.maxParticipants,
    isPublic: data?.isPublic,
    isLoading,
    isSuccess,
    isError,
    error,
  };
}

export default useOwnerInfo;
