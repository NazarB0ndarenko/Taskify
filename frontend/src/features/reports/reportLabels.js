// Values mirror the backend enums ReportType, ReportStatus and UserPunishment.

export const REPORT_TYPES = [
  { value: "SPAM", label: "Spam" },
  { value: "OFFENSIVE", label: "Offensive behaviour" },
  { value: "RULES_VIOLATION", label: "Rules violation" },
  { value: "OTHER", label: "Other" },
];

export const REPORT_STATUSES = [
  { value: "OPEN", label: "Open", tone: "blue" },
  { value: "IN_REVIEW", label: "In review", tone: "yellow" },
  { value: "RESOLVED", label: "Resolved", tone: "green" },
  { value: "DISMISSED", label: "Dismissed", tone: "silver" },
];

const find = (list, value) => list.find((item) => item.value === value);

export const reportTypeLabel = (value) => find(REPORT_TYPES, value)?.label || value;
export const reportStatus = (value) =>
  find(REPORT_STATUSES, value) || { label: value, tone: "silver" };
