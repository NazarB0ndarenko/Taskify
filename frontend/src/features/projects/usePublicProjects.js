import { getAll } from "../services/apiProjects";
import usePagedProjects from "./usePagedProjects";

function usePublicProjects(params) {
  return usePagedProjects("public", getAll, params);
}

export default usePublicProjects;
