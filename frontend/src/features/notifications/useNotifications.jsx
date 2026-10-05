import { useQuery } from "@tanstack/react-query";
import { getAllNotificationsByUser } from "../services/apiNotifications";
import useLogoutOnSessionExpiry from "../../hooks/useLogoutOnSessionExpiry";

function useNotifications({ logout, filterBy, page = 1, size = 5 }) {
  const { data, isLoading, isSuccess, isError, error } = useQuery({
    queryKey: ["notifications", filterBy, page, size],
    queryFn: () => getAllNotificationsByUser(filterBy, page, size),
    retry: 1,
  });

  useLogoutOnSessionExpiry(error, logout);

  return {
    notifications: data?.content,
    isLoading,
    isSuccess,
    isError,
    totalPages: data?.totalPages,
  };
}

export default useNotifications;
