import toast from "react-hot-toast";
import apiClient from "./apiClient";

function pageQuery(page, size, sortDirection, sortBy) {
  return `page=${page}&size=${size}&sortDirection=${sortDirection}&sortBy=${sortBy}`;
}

// ===== Projects =====

export async function getAll(page, size, sortDirection, sortBy) {
  const response = await apiClient.get(
    `/projects/public?${pageQuery(page, size, sortDirection, sortBy)}`
  );
  return response.data;
}

export async function getMyProjects(page, size, sortDirection, sortBy) {
  const response = await apiClient.get(
    `/projects/owned?${pageQuery(page, size, sortDirection, sortBy)}`
  );
  return response.data;
}

export async function getProjectInfo(projectId) {
  const response = await apiClient.get(`/projects/${projectId}`);
  return response.data;
}

export async function getOwnerPrivateInfo(projectId) {
  const response = await apiClient.get(`/projects/${projectId}/for-owner`);
  return response.data;
}

export async function createProject(formData, queryClient) {
  const response = await apiClient.post("/projects", formData);
  toast.success(response?.data?.message || "Project created");
  queryClient.invalidateQueries({ queryKey: ["projects"] });
}

export async function updateProject(projectId, formData, queryClient) {
  const response = await apiClient.put(`/projects/${projectId}`, formData);
  toast.success(response?.data?.message || "Project updated");
  queryClient.invalidateQueries({ queryKey: ["project", projectId] });
  queryClient.invalidateQueries({ queryKey: ["project", "config", projectId] });
}

export async function deleteProject(projectId, queryClient) {
  const response = await apiClient.delete(`/projects/${projectId}`);
  toast.success(response?.data?.message || "Project updated");
  queryClient.invalidateQueries({ queryKey: ["project", projectId] });
}

export async function applyToJoin(projectId, queryClient) {
  const response = await apiClient.post(
    `/projects/${projectId}/application`,
    {}
  );
  toast.success(response?.data?.message || "Application sent");
  queryClient.invalidateQueries({ queryKey: ["projects"] });
}

export async function leaveProject(projectId, queryClient) {
  const response = await apiClient.delete(`/projects/${projectId}/leave`);
  toast.success(response?.data?.message || "Successfully left the project");
  queryClient.invalidateQueries({ queryKey: ["projects"] });
  queryClient.invalidateQueries({ queryKey: ["project"] });
}

// ===== Interactions (invitations & applications) =====

/** @param type "invitations" | "applications" */
export async function getUserInteractions(type) {
  const response = await apiClient.get(`/projects/${type}`);
  return response.data;
}

/** @param type "invitations" | "applications" */
export async function getProjectInteractions(projectId, type) {
  const response = await apiClient.get(`/projects/${projectId}/${type}`);
  return response.data;
}

export async function acceptInvitation(invitationId, queryClient) {
  const response = await apiClient.post(
    `/projects/invitations/${invitationId}/accept`,
    {}
  );
  toast.success(response?.data?.message || "Invitation accepted");
  queryClient.invalidateQueries({ queryKey: ["interactions"] });
  // the new project now appears in "My Projects"
  queryClient.invalidateQueries({ queryKey: ["projects"] });
}

export async function declineInvitation(invitationId, queryClient) {
  const response = await apiClient.post(
    `/projects/invitations/${invitationId}/decline`,
    {}
  );
  toast.success(response?.data?.message || "Invitation declined");
  queryClient.invalidateQueries({ queryKey: ["interactions"] });
}

export async function cancelApplication(applicationId, queryClient) {
  const response = await apiClient.delete(
    `/projects/applications/${applicationId}`
  );
  toast.success(response?.data?.message || "Application cancelled");
  queryClient.invalidateQueries({ queryKey: ["interactions"] });
}

/** Invites an existing Taskify user by email; the backend also emails them a link to the invitation. */
export async function sendInvitation(projectId, email, queryClient) {
  const response = await apiClient.post(`/projects/${projectId}/invitation`, { email });
  toast.success(response?.data?.message || "Invitation sent");
  queryClient.invalidateQueries({
    queryKey: ["project", "interactions", projectId, "invitations"],
  });
}

export async function cancelInvitation(invitationId, queryClient) {
  await apiClient.delete(`/projects/invitations/${invitationId}`);
  toast.success("Invitation cancelled");
  queryClient.invalidateQueries({ queryKey: ["project", "interactions"] });
}

export async function acceptApplication(applicationId, queryClient) {
  await apiClient.post(`/projects/applications/${applicationId}/accept`, {});
  toast.success("Application accepted");
  queryClient.invalidateQueries({ queryKey: ["project", "interactions"] });
}

export async function declineApplication(applicationId, queryClient) {
  await apiClient.post(`/projects/applications/${applicationId}/decline`, {});
  toast.success("Application declined");
  queryClient.invalidateQueries({ queryKey: ["project", "interactions"] });
}

export async function deleteApplication(applicationId, queryClient) {
  await apiClient.delete(`/projects/applications/${applicationId}`);
  toast.success("Application deleted");
  queryClient.invalidateQueries({ queryKey: ["userApplications"] });
}

// ===== Project members =====

/** Without `page` the backend returns all members on one page (used by the assignee picker). */
export async function getProjectMembers({ projectId, page, sortDirection }) {
  const params = {};
  if (page !== undefined && page !== null) params.page = page;
  if (sortDirection) params.sortDirection = sortDirection;
  const response = await apiClient.get(`/projects/${projectId}/members`, { params });
  return response.data;
}

/** Owner only: role is "MANAGER" or "USER" (regular member). */
export async function changeMemberRole(projectId, projectMemberId, role, queryClient) {
  const response = await apiClient.put(
    `/projects/${projectId}/members/${projectMemberId}/role`,
    { role }
  );
  toast.success(response?.data?.message || "Role updated");
  queryClient.invalidateQueries({ queryKey: ["project", "members"] });
}

export async function kickMember(projectMemberId, queryClient) {
  await apiClient.delete(`/projects/${projectMemberId}/kick`);
  toast.success("Member removed");
  queryClient.invalidateQueries({ queryKey: ["project", "members"] });
}

/** Task progress statistics of a project (any member). */
export async function getProjectStatistics(projectId) {
  const response = await apiClient.get(`/projects/${projectId}/statistics`);
  return response.data;
}
