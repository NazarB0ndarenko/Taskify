import styled from "styled-components";

/*
 * Small charts for the project statistics page, built from plain elements (no chart library).
 * Task statuses are ordered (TODO -> DONE), so they use one hue from light to dark.
 */
export const STATUS_META = [
  { status: "TODO", label: "To Do", color: "#a5b4fc" },
  { status: "IN_PROGRESS", label: "In Progress", color: "#818cf8" },
  { status: "FOR_REVIEW", label: "For Review", color: "#4f46e5" },
  { status: "DONE", label: "Done", color: "#312e81" },
];

const percent = (part, whole) => (whole > 0 ? Math.round((part * 100) / whole) : 0);

// ---- status breakdown: one stacked bar ----

const StackedBar = styled.div`
  display: flex;
  gap: 2px;
  height: 2.4rem;
  border-radius: 4px;
  overflow: hidden;
  background-color: var(--color-grey-100);
`;

const Segment = styled.div`
  flex-grow: ${({ $value }) => $value};
  flex-basis: 0;
  min-width: 4px;
  background-color: ${({ $color }) => $color};
`;

const Legend = styled.ul`
  display: flex;
  flex-wrap: wrap;
  gap: 0.8rem 2.4rem;
  list-style: none;
  font-size: 1.4rem;
  color: var(--color-grey-700);
`;

const Swatch = styled.span`
  display: inline-block;
  width: 1.2rem;
  height: 1.2rem;
  border-radius: 3px;
  margin-right: 0.8rem;
  vertical-align: -0.1rem;
  background-color: ${({ $color }) => $color};
`;

export function StatusBreakdown({ tasksByStatus, total }) {
  const parts = STATUS_META.map((meta) => ({ ...meta, value: tasksByStatus?.[meta.status] ?? 0 }));
  return (
    <div>
      {total > 0 && (
        <StackedBar role="img" aria-label={parts.map((p) => `${p.label}: ${p.value}`).join(", ")}>
          {parts
            .filter((p) => p.value > 0)
            .map((p) => (
              <Segment
                key={p.status}
                $value={p.value}
                $color={p.color}
                title={`${p.label}: ${p.value} (${percent(p.value, total)}%)`}
              />
            ))}
        </StackedBar>
      )}
      <Legend style={{ marginTop: total > 0 ? "1.2rem" : 0 }}>
        {parts.map((p) => (
          <li key={p.status}>
            <Swatch $color={p.color} aria-hidden="true" />
            {p.label}: <b>{p.value}</b> ({percent(p.value, total)}%)
          </li>
        ))}
      </Legend>
    </div>
  );
}

// ---- horizontal bars (open tasks by priority) ----

const BarRows = styled.dl`
  display: grid;
  grid-template-columns: max-content 1fr 3ch;
  align-items: center;
  gap: 0.8rem 1.2rem;
  font-size: 1.4rem;

  dt {
    color: var(--color-grey-700);
  }
  dd {
    margin: 0;
  }
`;

const Track = styled.div`
  height: 1.2rem;
  border-radius: 0 4px 4px 0;
  background-color: var(--color-grey-100);
`;

const Fill = styled.div`
  height: 100%;
  width: ${({ $width }) => $width}%;
  min-width: ${({ $width }) => ($width > 0 ? "4px" : 0)};
  border-radius: 0 4px 4px 0;
  background-color: ${({ $color }) => $color || "var(--color-brand-600)"};
`;

const Value = styled.dd`
  font-weight: 600;
  text-align: right;
  font-variant-numeric: tabular-nums;
`;

export function HorizontalBars({ rows }) {
  const max = Math.max(1, ...rows.map((r) => r.value));
  return (
    <BarRows>
      {rows.map((row) => (
        <Row key={row.key} row={row} max={max} />
      ))}
    </BarRows>
  );
}

function Row({ row, max }) {
  return (
    <>
      <dt>{row.label}</dt>
      <dd aria-hidden="true">
        <Track>
          <Fill $width={(row.value * 100) / max} />
        </Track>
      </dd>
      <Value>{row.value}</Value>
    </>
  );
}

// ---- done / total progress inside table cells ----

const MiniTrack = styled.div`
  width: 100%;
  min-width: 8rem;
  height: 0.8rem;
  border-radius: 4px;
  background-color: var(--color-grey-0);
  overflow: hidden;
`;

const MiniFill = styled.div`
  height: 100%;
  width: ${({ $width }) => $width}%;
  background-color: var(--color-green-700);
`;

const ProgressWrap = styled.div`
  display: flex;
  align-items: center;
  gap: 0.8rem;
  font-variant-numeric: tabular-nums;

  span {
    min-width: 4ch;
    text-align: right;
  }
`;

export function Progress({ done, total }) {
  const value = percent(done, total);
  return (
    <ProgressWrap>
      <MiniTrack role="progressbar" aria-valuenow={value} aria-valuemin={0} aria-valuemax={100}>
        <MiniFill $width={value} />
      </MiniTrack>
      <span>{value}%</span>
    </ProgressWrap>
  );
}

// ---- completed tasks per week: vertical bars with a hover tooltip ----

const Chart = styled.div`
  display: grid;
  grid-template-columns: repeat(${({ $columns }) => $columns}, minmax(0, 1fr));
  gap: 2px;
  height: 18rem;
  padding-top: 2.4rem;
  border-bottom: 1px solid var(--color-grey-300);
`;

const Column = styled.div`
  position: relative;
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  align-items: center;
  outline: none;

  &:hover > span,
  &:focus-visible > span {
    opacity: 1;
  }
  &:hover > div,
  &:focus-visible > div {
    filter: brightness(1.2);
  }
`;

const Bar = styled.div`
  width: min(4.8rem, 70%);
  height: ${({ $height }) => $height}%;
  min-height: ${({ $height }) => ($height > 0 ? "4px" : 0)};
  border-radius: 4px 4px 0 0;
  background-color: var(--color-brand-600);
`;

const Tooltip = styled.span`
  position: absolute;
  bottom: calc(${({ $height }) => $height}% + 0.6rem);
  padding: 0.4rem 0.8rem;
  border-radius: 6px;
  background-color: var(--color-grey-800);
  color: var(--color-grey-0);
  font-size: 1.2rem;
  white-space: nowrap;
  pointer-events: none;
  opacity: ${({ $pinned }) => ($pinned ? 1 : 0)};
  transition: opacity 150ms;
  z-index: 1;
`;

const AxisLabels = styled.div`
  display: grid;
  grid-template-columns: repeat(${({ $columns }) => $columns}, minmax(0, 1fr));
  gap: 2px;
  margin-top: 0.6rem;
  font-size: 1.2rem;
  color: var(--color-grey-500);
  text-align: center;
`;

const shortDate = (isoDate) =>
  new Date(`${isoDate}T00:00:00`).toLocaleDateString("en-US", { month: "short", day: "numeric" });

export function WeeklyCompletions({ weeks }) {
  const max = Math.max(1, ...weeks.map((w) => w.completedTasks));
  const last = weeks.length - 1;
  return (
    <div>
      <Chart $columns={weeks.length} role="list" aria-label="Tasks completed per week">
        {weeks.map((week, i) => {
          const height = (week.completedTasks * 100) / max;
          const text = `Week of ${shortDate(week.weekStart)}: ${week.completedTasks} completed`;
          return (
            <Column key={week.weekStart} role="listitem" tabIndex={0} aria-label={text}>
              {/* the current week's value is always shown; the others appear on hover or focus */}
              <Tooltip $height={height} $pinned={i === last} aria-hidden="true">
                {i === last ? `This week: ${week.completedTasks}` : text}
              </Tooltip>
              <Bar $height={height} />
            </Column>
          );
        })}
      </Chart>
      <AxisLabels $columns={weeks.length} aria-hidden="true">
        {weeks.map((week) => (
          <span key={week.weekStart}>{shortDate(week.weekStart)}</span>
        ))}
      </AxisLabels>
    </div>
  );
}
