import { getMyProjects } from "../services/apiProjects";
import usePagedProjects from "./usePagedProjects";

function useMyProjects(params) {
  return usePagedProjects("owned", getMyProjects, params);
}

export default useMyProjects;
