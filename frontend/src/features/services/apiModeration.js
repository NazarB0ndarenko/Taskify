import apiClient from "./apiClient";

const BASE = "/moderator-dashboard";

/**
 * @param filters { reportStatus, reportType, page (0-based), size }; the backend lists OPEN reports by default
 */
export async function searchReports(filters) {
  const response = await apiClient.post(BASE, filters);
  return response.data;
}

/** Note: opening a report marks it IN_REVIEW, so other moderators know someone is working on it. */
export async function getReportDetail(reportId) {
  const response = await apiClient.get(`${BASE}/${reportId}`);
  return response.data;
}

/**
 * Records the moderator's decision. userPunishment: BAN (disables the account and emails the user),
 * WARNING, NONE, or NOT_DEFINED when the report is only released without a decision.
 */
export async function validateReport({ reportId, reportStatus, userPunishment }) {
  await apiClient.put(`${BASE}/validate`, { reportId, reportStatus, userPunishment });
}
