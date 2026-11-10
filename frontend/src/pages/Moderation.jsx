import { useState } from "react";
import styled from "styled-components";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import toast from "react-hot-toast";
import { useAuthContext } from "../context/AuthContext";
import useLogoutOnSessionExpiry from "../hooks/useLogoutOnSessionExpiry";
import { searchReports } from "../features/services/apiModeration";
import { REPORT_STATUSES, REPORT_TYPES } from "../features/reports/reportLabels";
import ReportQueue from "../features/moderation/ReportQueue";
import ReportReview from "../features/moderation/ReportReview";
import Field from "../ui/Field";
import Heading from "../ui/Heading";
import LoadingMessage from "../ui/LoadingMessage";
import NoDataMessage from "../ui/NoDataMessage";
import Panel from "../ui/Panel";
import Select from "../ui/Select";
import { StyledEmptyMessage } from "../ui/StyledEmptyMessage";

const PAGE_SIZE = 10;

const Filters = styled.div`
  display: flex;
  flex-wrap: wrap;
  gap: 1.6rem;
`;

function Moderation() {
  const { logout } = useAuthContext();
  const queryClient = useQueryClient();
  const [reportStatus, setReportStatus] = useState("OPEN");
  const [reportType, setReportType] = useState("");
  const [page, setPage] = useState(0);
  const [reviewedId, setReviewedId] = useState(null);

  // oldest first, so the queue is worked through in order
  const filters = {
    reportStatus,
    reportType: reportType || null,
    sortBy: "createdAt",
    sortOrder: "asc",
    page,
    size: PAGE_SIZE,
  };
  const { data: reports, isLoading, isError, error } = useQuery({
    queryKey: ["moderation", "reports", filters],
    queryFn: () => searchReports(filters),
    retry: 1,
    keepPreviousData: true,
  });
  useLogoutOnSessionExpiry(error, logout);

  function changeFilter(setter) {
    return (e) => {
      setter(e.target.value);
      setPage(0);
    };
  }

  function closeReview(message) {
    setReviewedId(null);
    if (message) toast.success(message);
    queryClient.invalidateQueries({ queryKey: ["moderation", "reports"] });
  }

  if (reviewedId)
    return (
      <>
        <Heading as="h1">Moderation</Heading>
        <ReportReview
          reportId={reviewedId}
          onDone={() => closeReview()}
          onDecided={(message) => closeReview(message)}
        />
      </>
    );

  return (
    <>
      <Heading as="h1">Moderation</Heading>
      <Panel>
        <Filters>
          <Field>
            Status
            <Select value={reportStatus} onChange={changeFilter(setReportStatus)}>
              {REPORT_STATUSES.map((status) => (
                <option key={status.value} value={status.value}>
                  {status.label}
                </option>
              ))}
            </Select>
          </Field>
          <Field>
            Reason
            <Select value={reportType} onChange={changeFilter(setReportType)}>
              <option value="">All reasons</option>
              {REPORT_TYPES.map((type) => (
                <option key={type.value} value={type.value}>
                  {type.label}
                </option>
              ))}
            </Select>
          </Field>
        </Filters>
        {isLoading ? (
          <LoadingMessage>Loading reports…</LoadingMessage>
        ) : isError ? (
          <StyledEmptyMessage>Reports could not be loaded. Try again later.</StyledEmptyMessage>
        ) : !reports?.length && page === 0 ? (
          <NoDataMessage subject="reports" />
        ) : (
          <ReportQueue
            reports={reports}
            page={page}
            pageSize={PAGE_SIZE}
            onPageChange={setPage}
            onReview={setReviewedId}
          />
        )}
      </Panel>
    </>
  );
}

export default Moderation;
