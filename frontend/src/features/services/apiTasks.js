import toast from "react-hot-toast";
import apiClient from "./apiClient";

// ===== Tasks =====

/** @param status "todo" | "in_progress" | "for_review" | "done" (case-insensitive) */
export async function getAll(status, projectId) {
  const response = await apiClient.get(
    `/tasks/projects/${projectId}/status/${status}`
  );
  return response.data;
}

export async function createTask(formData, queryClient) {
  const response = await apiClient.post("/tasks/add", formData);
  toast.success("Task created");
  queryClient.invalidateQueries({ queryKey: ["tasks"] });
  return response.data;
}

/** The backend replaces every editable field, so send the complete task (title, description, status, priority, deadline). */
export async function updateTask(taskId, task) {
  const response = await apiClient.put(`/tasks/update/${taskId}`, task);
  return response.data;
}

export async function deleteTask(taskId) {
  await apiClient.delete(`/tasks/delete/${taskId}`);
}

export async function updateTaskStatus(taskId, status) {
  const response = await apiClient.put(`/tasks/update-status/${taskId}`, {
    status,
  });
  return response.data;
}

// ===== Assignees =====

export async function getAssignees(taskId) {
  const response = await apiClient.get(`/tasks/${taskId}/assignees`);
  return response.data;
}

export async function assignMember(taskId, memberId) {
  const response = await apiClient.post(
    `/tasks/${taskId}/assign/${memberId}`,
    {}
  );
  return response.data;
}

/** @param memberId the project member id (not the user id) */
export async function unassignMember(taskId, memberId) {
  await apiClient.delete(`/tasks/${taskId}/unassign/${memberId}`);
}

// ===== Comments =====

export async function getAllComments(taskId) {
  const response = await apiClient.get(`/tasks/${taskId}/messages`);
  return response.data;
}

export async function addComment(taskId, formData) {
  const response = await apiClient.post(
    `/tasks/${taskId}/messages/add`,
    formData
  );
  return response.data;
}

export async function deleteComment(messageId) {
  await apiClient.delete(`/tasks/messages/delete/${messageId}`);
}
