import { useEffect, useRef, useState } from "react";
import styled from "styled-components";
import { useQuery } from "@tanstack/react-query";
import { useAuthContext } from "../../context/AuthContext";
import useLogoutOnSessionExpiry from "../../hooks/useLogoutOnSessionExpiry";
import { errorParser, formatDate } from "../../helpers/functions";
import { getReportDetail, validateReport } from "../services/apiModeration";
import { reportStatus, reportTypeLabel } from "../reports/reportLabels";
import ConfirmForm from "../projects/ConfirmForm";
import Badge from "../../ui/Badge";
import Button from "../../ui/Button";
import Heading from "../../ui/Heading";
import LoadingMessage from "../../ui/LoadingMessage";
import { Modal } from "../../ui/Modal";
import Panel from "../../ui/Panel";
import { StyledEmptyMessage } from "../../ui/StyledEmptyMessage";

const Details = styled.dl`
  display: grid;
  grid-template-columns: max-content 1fr;
  gap: 1rem 2.4rem;
  font-size: 1.5rem;

  dt {
    font-weight: 600;
    color: var(--color-grey-600);
  }

  @media (max-width: 600px) {
    grid-template-columns: 1fr;
    gap: 0.4rem;

    dd {
      margin-bottom: 1rem;
    }
  }
`;

const Description = styled.p`
  white-space: pre-wrap;
`;

const Actions = styled.div`
  display: flex;
  flex-wrap: wrap;
  gap: 1rem;
  justify-content: flex-end;
`;

const TopLine = styled.div`
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 1rem;
  flex-wrap: wrap;
`;

/** Decisions supported by the backend's PUT /moderator-dashboard/validate. */
export const DECISIONS = {
  ban: { reportStatus: "RESOLVED", userPunishment: "BAN", message: "The user has been banned." },
  resolve: { reportStatus: "RESOLVED", userPunishment: "NONE", message: "Report resolved." },
  dismiss: { reportStatus: "DISMISSED", userPunishment: "NONE", message: "Report dismissed." },
  release: { reportStatus: "OPEN", userPunishment: "NOT_DEFINED" },
};

/**
 * Detail view of one report. Opening a report puts it IN_REVIEW on the backend; leaving without a decision
 * puts it back to OPEN so other moderators can pick it up.
 */
function ReportReview({ reportId, onDone, onDecided }) {
  const { logout } = useAuthContext();
  const [isSaving, setIsSaving] = useState(false);
  const decided = useRef(false);
  const { data: report, isLoading, isError, error } = useQuery({
    queryKey: ["moderation", "report", reportId],
    queryFn: () => getReportDetail(reportId),
    retry: 1,
    cacheTime: 0,
  });
  useLogoutOnSessionExpiry(error, logout);

  // release the report if the moderator navigates away without deciding
  const loaded = Boolean(report);
  useEffect(() => {
    return () => {
      if (loaded && !decided.current)
        validateReport({ reportId, ...DECISIONS.release }).catch(() => {});
    };
  }, [loaded, reportId]);

  async function decide(decision) {
    setIsSaving(true);
    try {
      await validateReport({
        reportId,
        reportStatus: decision.reportStatus,
        userPunishment: decision.userPunishment,
      });
      decided.current = true;
      onDecided(decision.message);
    } catch (e) {
      errorParser(e, logout);
      setIsSaving(false);
    }
  }

  async function backToList() {
    if (loaded && !decided.current) {
      decided.current = true; // released here, not again on unmount
      await validateReport({ reportId, ...DECISIONS.release }).catch(() => {});
    }
    onDone();
  }

  if (isLoading) return <Panel><LoadingMessage>Opening report…</LoadingMessage></Panel>;
  if (isError)
    return (
      <Panel>
        <StyledEmptyMessage>This report could not be opened.</StyledEmptyMessage>
        <Actions>
          <Button variation="secondary" onClick={onDone}>Back to reports</Button>
        </Actions>
      </Panel>
    );

  const status = reportStatus(report.reportStatus);

  return (
    <Panel aria-label={`Report ${report.id}`}>
      <TopLine>
        <Heading as="h2">Report #{report.id}</Heading>
        <Badge tone={status.tone}>{status.label}</Badge>
      </TopLine>
      <Details>
        <dt>Reported user</dt>
        <dd>
          {report.accused ? `${report.accused.name} (ID ${report.accused.id})` : "Deleted user"}
        </dd>
        <dt>Reported by</dt>
        <dd>
          {report.reporter ? `${report.reporter.name} (ID ${report.reporter.id})` : "Deleted user"}
        </dd>
        <dt>Reason</dt>
        <dd>{reportTypeLabel(report.reportType)}</dd>
        <dt>Submitted</dt>
        <dd>{formatDate(report.createdAt)}</dd>
        <dt>Description</dt>
        <dd>
          <Description>{report.description || "No description provided."}</Description>
        </dd>
        <dt>Evidence</dt>
        <dd>
          {report.evidencesUrls?.length
            ? report.evidencesUrls.map((url, index) => (
                <div key={url}>
                  <a href={url} target="_blank" rel="noreferrer noopener">
                    Attachment {index + 1}
                  </a>
                </div>
              ))
            : "No files attached."}
        </dd>
      </Details>
      <Actions>
        <Button variation="secondary" onClick={backToList} disabled={isSaving}>
          Back without decision
        </Button>
        <Button variation="secondary" onClick={() => decide(DECISIONS.dismiss)} disabled={isSaving}>
          Dismiss
        </Button>
        <Button onClick={() => decide(DECISIONS.resolve)} disabled={isSaving}>
          Resolve without ban
        </Button>
        <Modal triggerElement={<Button variation="danger" disabled={isSaving}>Ban user</Button>}>
          <ConfirmForm heading="Ban this user?" action={() => decide(DECISIONS.ban)} width={40}>
            <p>
              {report.accused?.name || "The user"}'s account will be disabled and they will be
              notified by email. This cannot be undone from Taskify.
            </p>
          </ConfirmForm>
        </Modal>
      </Actions>
    </Panel>
  );
}

export default ReportReview;
