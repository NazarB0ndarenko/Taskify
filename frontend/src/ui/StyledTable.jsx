import styled from "styled-components";

export const StyledTable = styled.table`
  font-size: 1.4rem;
  border-collapse: collapse;
  width: 100%;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);

  td,
  th {
    padding: 1.2rem;
    text-align: center;
    vertical-align: middle;
    overflow-wrap: anywhere;
  }

  thead th {
    font-weight: 600;
    white-space: nowrap;
  }

  thead tr {
    background-color: var(--color-brand-600) !important;
    color: white;
  }

  tr:nth-child(even) {
    background-color: var(--color-brand-300);
  }
  tr:nth-child(odd) {
    background-color: var(--color-brand-200);
  }

  tfoot tr td {
    padding: 0;
    ${({ $hasFooter }) => !$hasFooter && `border: none`}
  }

  /* rows are highlighted instead of scaled: scaling overlapped neighbours and was clipped by scroll containers */
  tbody tr {
    transition: background-color 200ms;
  }
  tbody tr:hover {
    background-color: var(--color-brand-100);
  }

  td p {
    display: flex;
    justify-content: center;
    align-items: center;
    height: 100%;
  }
`;

/** Buttons inside a table cell; they wrap instead of stretching the column. */
export const CellActions = styled.div`
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  align-items: center;
  gap: 0.8rem;
`;
