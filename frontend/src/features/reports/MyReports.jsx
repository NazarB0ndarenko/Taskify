import { useQuery } from "@tanstack/react-query";
import { useAuthContext } from "../../context/AuthContext";
import useLogoutOnSessionExpiry from "../../hooks/useLogoutOnSessionExpiry";
import { formatDate } from "../../helpers/functions";
import { getMyReports } from "../services/apiReports";
import { reportStatus, reportTypeLabel } from "./reportLabels";
import Badge from "../../ui/Badge";
import NoDataMessage from "../../ui/NoDataMessage";
import LoadingMessage from "../../ui/LoadingMessage";
import { StyledTable } from "../../ui/StyledTable";
import TableScroll from "../../ui/TableScroll";
import { StyledEmptyMessage } from "../../ui/StyledEmptyMessage";

function MyReports() {
  const { logout } = useAuthContext();
  const { data: reports, isLoading, isError, error } = useQuery({
    queryKey: ["reports", "mine"],
    queryFn: getMyReports,
    retry: 1,
  });
  useLogoutOnSessionExpiry(error, logout);

  if (isLoading) return <LoadingMessage>Loading your reports…</LoadingMessage>;
  if (isError)
    return <StyledEmptyMessage>Your reports could not be loaded. Try again later.</StyledEmptyMessage>;
  if (!reports?.length) return <NoDataMessage subject="reports" />;

  return (
    <TableScroll>
      <StyledTable $hasFooter={false}>
        <thead>
          <tr>
            <th>Submitted</th>
            <th>Reported user</th>
            <th>Reason</th>
            <th>Status</th>
          </tr>
        </thead>
        <tbody>
          {reports.map((report) => {
            const status = reportStatus(report.reportStatus);
            return (
              <tr key={report.id}>
                <td>{formatDate(report.createdAt)}</td>
                <td>{report.accused?.name || "Deleted user"}</td>
                <td>{reportTypeLabel(report.reportType)}</td>
                <td>
                  <Badge tone={status.tone}>{status.label}</Badge>
                </td>
              </tr>
            );
          })}
        </tbody>
      </StyledTable>
    </TableScroll>
  );
}

export default MyReports;
