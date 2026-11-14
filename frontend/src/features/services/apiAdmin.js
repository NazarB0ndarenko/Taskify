import toast from "react-hot-toast";
import apiClient from "./apiClient";

const BASE = "/admin-dashboard";

export async function getModerators() {
  const response = await apiClient.get(`${BASE}/moderators`);
  return response.data;
}

export async function addModerator(email, queryClient) {
  await apiClient.put(`${BASE}/add-moderator`, null, { params: { email } });
  toast.success(`${email} is now a moderator`);
  queryClient.invalidateQueries({ queryKey: ["admin", "moderators"] });
}

export async function removeModerator(email, queryClient) {
  await apiClient.put(`${BASE}/remove-moderator`, null, { params: { email } });
  toast.success(`${email} is no longer a moderator`);
  queryClient.invalidateQueries({ queryKey: ["admin", "moderators"] });
}

export async function disableUser(email) {
  await apiClient.put(`${BASE}/disable-user`, null, { params: { email } });
  toast.success(`The account ${email} has been disabled`);
}
