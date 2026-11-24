import styled from "styled-components";
import { formatDate } from "../../helpers/functions";
import { reportStatus, reportTypeLabel } from "../reports/reportLabels";
import Badge from "../../ui/Badge";
import Button from "../../ui/Button";
import { StyledTable } from "../../ui/StyledTable";
import TableScroll from "../../ui/TableScroll";

const Pager = styled.div`
  display: flex;
  flex-wrap: wrap;
  gap: 1rem;
  justify-content: space-between;
  align-items: center;
  font-size: 1.4rem;
`;

/**
 * One page of reports. The backend returns no total count, so "Next" is offered while a page comes back full.
 */
function ReportQueue({ reports, page, pageSize, onPageChange, onReview }) {
  return (
    <>
      <TableScroll>
        <StyledTable $hasFooter={false}>
          <thead>
            <tr>
              <th>#</th>
              <th>Submitted</th>
              <th>Reported user</th>
              <th>Reason</th>
              <th>Status</th>
              <th>Action</th>
            </tr>
          </thead>
          <tbody>
            {reports.map((report) => {
              const status = reportStatus(report.reportStatus);
              return (
                <tr key={report.id}>
                  <td>{report.id}</td>
                  <td>{formatDate(report.createdAt)}</td>
                  <td>{report.accused?.name || "Deleted user"}</td>
                  <td>{reportTypeLabel(report.reportType)}</td>
                  <td>
                    <Badge tone={status.tone}>{status.label}</Badge>
                  </td>
                  <td>
                    <Button size="small" onClick={() => onReview(report.id)}>
                      Review
                    </Button>
                  </td>
                </tr>
              );
            })}
          </tbody>
        </StyledTable>
      </TableScroll>
      <Pager>
        <Button
          size="small"
          variation="secondary"
          disabled={page === 0}
          onClick={() => onPageChange(page - 1)}
        >
          Previous
        </Button>
        <span>Page {page + 1}</span>
        <Button
          size="small"
          variation="secondary"
          disabled={reports.length < pageSize}
          onClick={() => onPageChange(page + 1)}
        >
          Next
        </Button>
      </Pager>
    </>
  );
}

export default ReportQueue;
