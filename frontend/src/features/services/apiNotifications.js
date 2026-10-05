import toast from "react-hot-toast";
import apiClient from "./apiClient";

/** @param filterBy "all" | "read" | "unread" */
export async function getAllNotificationsByUser(
  filterBy = "all",
  page = 1,
  size = 5
) {
  const response = await apiClient.get(
    `/notifications/${filterBy}?page=${page}&size=${size}`
  );
  return response.data;
}

export async function getUnreadNotificationsByUser(page = 1, size = 5) {
  return getAllNotificationsByUser("unread", page, size);
}

export async function markAsRead(notificationId, queryClient) {
  const response = await apiClient.put(
    `/notifications/${notificationId}/mark-as-read`,
    null
  );
  toast.success("Notification marked as read");
  queryClient.invalidateQueries({ queryKey: ["notifications"] });
  return response.data;
}

export async function userHasUnreadNotifications() {
  try {
    const response = await apiClient.get("/notifications/has-unread-messages");
    return response.data?.hasUnreadMessages;
  } catch (e) {
    console.error("Failed to check unread notifications", e);
    return false;
  }
}

export async function deleteNotification(notificationId, queryClient) {
  const response = await apiClient.delete(`/notifications/${notificationId}`);
  toast.success("Notification deleted");
  queryClient.invalidateQueries({ queryKey: ["notifications"] });
  return response.data;
}
