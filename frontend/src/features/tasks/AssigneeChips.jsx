import styled from "styled-components";

const MAX_SHOWN = 3;

const Chips = styled.span`
  display: flex;
  flex-wrap: wrap;
  gap: 0.4rem;
`;

const Chip = styled.span`
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 2.4rem;
  height: 2.4rem;
  padding: 0 0.6rem;
  border-radius: 100px;
  font-size: 1.1rem;
  font-weight: 600;
  color: var(--color-brand-50);
  background-color: var(--color-brand-600);
`;

const initials = (assignee) => {
  const letters =
    `${assignee.firstName?.[0] ?? ""}${assignee.lastName?.[0] ?? ""}`.toUpperCase();
  return letters || assignee.email?.[0]?.toUpperCase() || "?";
};

const fullName = (assignee) =>
  `${assignee.firstName ?? ""} ${assignee.lastName ?? ""}`.trim() ||
  assignee.email;

/** Compact assignee initials for a task card (full names in the tooltip). */
function AssigneeChips({ assignees }) {
  if (!assignees?.length) return null;
  const shown = assignees.slice(0, MAX_SHOWN);
  const hidden = assignees.length - shown.length;

  return (
    <Chips aria-label={`Assigned to ${assignees.map(fullName).join(", ")}`}>
      {shown.map((assignee) => (
        <Chip key={assignee.memberId} title={fullName(assignee)}>
          {initials(assignee)}
        </Chip>
      ))}
      {hidden > 0 && (
        <Chip title={assignees.slice(MAX_SHOWN).map(fullName).join(", ")}>
          +{hidden}
        </Chip>
      )}
    </Chips>
  );
}

export default AssigneeChips;
