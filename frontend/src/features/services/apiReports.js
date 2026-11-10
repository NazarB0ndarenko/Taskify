import toast from "react-hot-toast";
import apiClient from "./apiClient";

/** Sends a report as multipart form data (accused email, type, description, up to 3 evidence files). */
export async function submitReport({ accused, reportType, description, files }, queryClient) {
  const formData = new FormData();
  formData.append("accused", accused);
  formData.append("reportType", reportType);
  if (description) formData.append("description", description);
  files.forEach((file) => formData.append("evidences", file));

  const response = await apiClient.post("/report", formData);
  toast.success(response?.data || "Report was created successfully");
  queryClient.invalidateQueries({ queryKey: ["reports", "mine"] });
}

export async function getMyReports() {
  const response = await apiClient.get("/report/mine");
  return response.data;
}
