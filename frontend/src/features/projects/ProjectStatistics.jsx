import styled from "styled-components";
import { useParams } from "react-router-dom";
import { useAuthContext } from "../../context/AuthContext";
import useProjectStatistics from "./useProjectStatistics";
import Panel from "../../ui/Panel";
import Heading from "../../ui/Heading";
import Badge from "../../ui/Badge";
import LoadingMessage from "../../ui/LoadingMessage";
import NoDataMessage from "../../ui/NoDataMessage";
import { StyledTable } from "../../ui/StyledTable";
import TableScroll from "../../ui/TableScroll";
import { formatDate } from "../../helpers/functions";
import { media } from "../../styles/breakpoints";
import { HorizontalBars, Progress, StatusBreakdown, WeeklyCompletions } from "./StatisticsCharts";

const ROLE_LABELS = { OWNER: "Owner", MANAGER: "Manager", USER: "Member" };
const PRIORITY_LABELS = { LOW: "Low", MEDIUM: "Medium", HIGH: "High", CRITICAL: "Critical", NONE: "No priority" };
const PRIORITY_TONES = { LOW: "silver", MEDIUM: "blue", HIGH: "yellow", CRITICAL: "red" };

const Page = styled.div`
  display: flex;
  flex-direction: column;
  gap: 2.4rem;
  margin-top: 2.4rem;
`;

const Tiles = styled.div`
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 1.6rem;

  ${media.laptop} {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
`;

const Tile = styled(Panel)`
  gap: 0.4rem;
  padding: 2rem 2.4rem;

  dt {
    font-size: 1.3rem;
    color: var(--color-grey-500);
  }
  dd {
    margin: 0;
    font-size: 3.2rem;
    font-weight: 600;
    line-height: 1.2;
    font-variant-numeric: tabular-nums;
  }
  small {
    font-size: 1.3rem;
    color: var(--color-grey-500);
  }
`;

const TwoColumns = styled.div`
  display: grid;
  grid-template-columns: minmax(0, 2fr) minmax(0, 1fr);
  gap: 2.4rem;

  ${media.laptop} {
    grid-template-columns: minmax(0, 1fr);
  }
`;

const Note = styled.p`
  font-size: 1.3rem;
  color: var(--color-grey-500);
`;

const TaskList = styled.ul`
  list-style: none;
  display: flex;
  flex-direction: column;

  li {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 0.8rem 1.2rem;
    padding: 1.2rem 0;
    border-bottom: 1px solid var(--color-grey-200);
    font-size: 1.4rem;
  }
  li:last-child {
    border-bottom: none;
  }
`;

const TaskTitle = styled.span`
  font-weight: 600;
  flex: 1 1 20rem;
  min-width: 0;
  overflow-wrap: anywhere;
`;

const Meta = styled.span`
  color: var(--color-grey-500);
  font-size: 1.3rem;
`;

const LabelDot = styled.span`
  display: inline-block;
  width: 1rem;
  height: 1rem;
  border-radius: 50%;
  margin-right: 0.8rem;
  background-color: ${({ $color }) => $color || "var(--color-grey-400)"};
`;

const fullName = (person) => [person.firstName, person.lastName].filter(Boolean).join(" ") || person.email;

const assigneeNames = (task) =>
  task.assignees?.length ? task.assignees.map(fullName).join(", ") : "Unassigned";

function daysOverdue(deadline, generatedAt) {
  const days = Math.floor((new Date(generatedAt) - new Date(deadline)) / 86_400_000);
  return days < 1 ? "due today" : `${days} day${days === 1 ? "" : "s"} overdue`;
}

function ProjectStatistics() {
  const { logout } = useAuthContext();
  const { id } = useParams();
  const { statistics: s, isLoading, isError } = useProjectStatistics({ projectId: Number(id), logout });

  if (isLoading) return <LoadingMessage>Calculating statistics…</LoadingMessage>;
  if (isError || !s) return <NoDataMessage subject="statistics" />;

  const completedThisWeek = s.completedPerWeek[s.completedPerWeek.length - 1]?.completedTasks ?? 0;
  const priorityRows = Object.entries(s.openTasksByPriority).map(([key, value]) => ({
    key,
    label: PRIORITY_LABELS[key] ?? key,
    value,
  }));
  const openTasks = s.totalTasks - s.doneTasks;

  return (
    <Page>
      <Tiles as="dl">
        <Tile as="div">
          <dt>Total tasks</dt>
          <dd>{s.totalTasks}</dd>
          <small>{openTasks} still open</small>
        </Tile>
        <Tile as="div">
          <dt>Completed</dt>
          <dd>{s.completionPercent}%</dd>
          <small>
            {s.doneTasks} of {s.totalTasks} tasks done
          </small>
        </Tile>
        <Tile as="div">
          <dt>Overdue</dt>
          <dd>{s.overdueTasks}</dd>
          <small>open tasks past their deadline</small>
        </Tile>
        <Tile as="div">
          <dt>Completed this week</dt>
          <dd>{completedThisWeek}</dd>
          <small>since Monday</small>
        </Tile>
      </Tiles>

      <Panel>
        <Heading as="h3">Tasks by status</Heading>
        {s.totalTasks === 0 ? (
          <NoDataMessage subject="tasks" />
        ) : (
          <StatusBreakdown tasksByStatus={s.tasksByStatus} total={s.totalTasks} />
        )}
      </Panel>

      <TwoColumns>
        <Panel>
          <Heading as="h3">Completed per week</Heading>
          <WeeklyCompletions weeks={s.completedPerWeek} />
          {s.doneWithoutCompletionDate > 0 && (
            <Note>
              {s.doneWithoutCompletionDate} task{s.doneWithoutCompletionDate === 1 ? " was" : "s were"} finished before
              completion dates were recorded and {s.doneWithoutCompletionDate === 1 ? "is" : "are"} not shown here.
            </Note>
          )}
        </Panel>
        <Panel>
          <Heading as="h3">Open tasks by priority</Heading>
          {openTasks === 0 ? <Note>No open tasks.</Note> : <HorizontalBars rows={priorityRows} />}
        </Panel>
      </TwoColumns>

      <Panel>
        <Heading as="h3">Members</Heading>
        <TableScroll $minWidth="64rem">
          <StyledTable>
            <thead>
              <tr>
                <th>Member</th>
                <th>Role</th>
                <th>Assigned</th>
                <th>Done</th>
                <th>Overdue</th>
                <th>Progress</th>
              </tr>
            </thead>
            <tbody>
              {s.members.map((member) => (
                <tr key={member.memberId}>
                  <td>{fullName(member)}</td>
                  <td>{ROLE_LABELS[member.projectRole] ?? member.projectRole}</td>
                  <td>{member.assignedTasks}</td>
                  <td>{member.doneTasks}</td>
                  <td>{member.overdueTasks}</td>
                  <td>
                    {member.assignedTasks > 0 ? (
                      <Progress done={member.doneTasks} total={member.assignedTasks} />
                    ) : (
                      "—"
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </StyledTable>
        </TableScroll>
      </Panel>

      {s.labels.length > 0 && (
        <Panel>
          <Heading as="h3">Labels</Heading>
          <TableScroll $minWidth="48rem">
            <StyledTable>
              <thead>
                <tr>
                  <th>Label</th>
                  <th>Tasks</th>
                  <th>Done</th>
                  <th>Progress</th>
                </tr>
              </thead>
              <tbody>
                {s.labels.map((label) => (
                  <tr key={label.labelId}>
                    <td>
                      <LabelDot $color={label.color} aria-hidden="true" />
                      {label.title}
                    </td>
                    <td>{label.totalTasks}</td>
                    <td>{label.doneTasks}</td>
                    <td>
                      <Progress done={label.doneTasks} total={label.totalTasks} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </StyledTable>
          </TableScroll>
        </Panel>
      )}

      <TwoColumns>
        <Panel>
          <Heading as="h3">Recently completed</Heading>
          {s.recentlyCompleted.length === 0 ? (
            <Note>No tasks completed yet.</Note>
          ) : (
            <TaskList>
              {s.recentlyCompleted.map((task) => (
                <li key={task.id}>
                  <TaskTitle>{task.title}</TaskTitle>
                  <Meta>{assigneeNames(task)}</Meta>
                  <Meta>{task.completedAt ? formatDate(task.completedAt) : "date unknown"}</Meta>
                </li>
              ))}
            </TaskList>
          )}
        </Panel>
        <Panel>
          <Heading as="h3">Overdue</Heading>
          {s.overdue.length === 0 ? (
            <Note>Nothing is overdue.</Note>
          ) : (
            <TaskList>
              {s.overdue.map((task) => (
                <li key={task.id}>
                  <TaskTitle>{task.title}</TaskTitle>
                  {task.priority && <Badge tone={PRIORITY_TONES[task.priority]}>{PRIORITY_LABELS[task.priority]}</Badge>}
                  <Meta>{daysOverdue(task.deadline, s.generatedAt)}</Meta>
                  <Meta>{assigneeNames(task)}</Meta>
                </li>
              ))}
            </TaskList>
          )}
          {s.overdueTasks > s.overdue.length && (
            <Note>
              Showing the {s.overdue.length} most overdue of {s.overdueTasks}.
            </Note>
          )}
        </Panel>
      </TwoColumns>
    </Page>
  );
}

export default ProjectStatistics;
