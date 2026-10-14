import { useQuery } from "@tanstack/react-query";
import useLogoutOnSessionExpiry from "../../hooks/useLogoutOnSessionExpiry";

/**
 * Shared paging logic for project tables.
 * @param scope part of the query key, e.g. "public" or "owned"
 * @param fetchProjects (page, size, sortDirection, sortBy) => Promise<Page>
 */
function usePagedProjects(
  scope,
  fetchProjects,
  { page, size, sortDirection, sortBy, logout }
) {
  const { data, isLoading, isSuccess, isError, error } = useQuery({
    queryKey: ["projects", scope, page, sortDirection, sortBy, size],
    queryFn: () => fetchProjects(page, size, sortDirection, sortBy),
    retry: 1,
  });

  useLogoutOnSessionExpiry(error, logout);

  return {
    projects: data?.content,
    pageNumber: data?.pageable?.pageNumber,
    totalPages: data?.totalPages,
    isLoading,
    isSuccess,
    isError,
  };
}

export default usePagedProjects;
