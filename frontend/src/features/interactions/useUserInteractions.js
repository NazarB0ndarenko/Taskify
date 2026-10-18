import { useQuery } from "@tanstack/react-query";
import { getUserInteractions } from "../services/apiProjects";
import useLogoutOnSessionExpiry from "../../hooks/useLogoutOnSessionExpiry";

/** @param type "invitations" | "applications" */
function useUserInteractions(type, logout) {
  const {
    data: interactions,
    isLoading,
    isSuccess,
    isError,
    error,
  } = useQuery({
    queryKey: ["interactions", type],
    queryFn: () => getUserInteractions(type),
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

export default useUserInteractions;
