import axios from "axios";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { AuthProvider } from "../../context/AuthContext";
import ProjectStatistics from "./ProjectStatistics";
import { getProjectStatistics } from "../services/apiProjects";
import { render, waitFor } from "../../testUtils";

// axios ships as an ES module that CRA's Jest setup cannot load, so replace it entirely
jest.mock("axios", () => ({
  get: jest.fn(),
  post: jest.fn(),
  create: () => ({ interceptors: { request: { use: () => {} } } }),
}));
jest.mock("react-hot-toast", () => ({ error: jest.fn(), success: jest.fn() }));
jest.mock("../services/apiProjects", () => ({
  getProjectStatistics: jest.fn(),
}));

const weeks = (counts) =>
  counts.map((completedTasks, i) => ({
    weekStart: `2026-11-${String(2 + i * 7).padStart(2, "0")}`,
    completedTasks,
  }));

const STATISTICS = {
  projectId: 9,
  generatedAt: "2026-12-03T12:00:00",
  totalTasks: 5,
  doneTasks: 2,
  completionPercent: 40,
  overdueTasks: 1,
  tasksByStatus: { TODO: 1, IN_PROGRESS: 1, FOR_REVIEW: 1, DONE: 2 },
  openTasksByPriority: { LOW: 0, MEDIUM: 1, HIGH: 1, CRITICAL: 1 },
  completedPerWeek: weeks([0, 0, 0, 1, 0]),
  doneWithoutCompletionDate: 1,
  members: [
    { memberId: 1, firstName: "Ann", lastName: "Lee", email: "ann@x.lt", projectRole: "OWNER", assignedTasks: 4, doneTasks: 1, overdueTasks: 1 },
    { memberId: 2, firstName: "Bob", lastName: "Kim", email: "bob@x.lt", projectRole: "USER", assignedTasks: 0, doneTasks: 0, overdueTasks: 0 },
  ],
  labels: [{ labelId: 3, title: "backend", color: "#123456", totalTasks: 2, doneTasks: 1 }],
  recentlyCompleted: [
    { id: 11, title: "Ship login", status: "DONE", completedAt: "2026-12-02T09:30:00", assignees: [{ memberId: 1, firstName: "Ann", lastName: "Lee" }] },
    { id: 12, title: "Old task", status: "DONE", completedAt: null, assignees: [] },
  ],
  overdue: [
    { id: 13, title: "Fix checkout", status: "TODO", priority: "CRITICAL", deadline: "2026-11-30T12:00:00", assignees: [] },
  ],
};

function renderStatistics() {
  localStorage.setItem("jwt", JSON.stringify("session.jwt"));
  axios.get.mockResolvedValue({ data: { id: 1, email: "ann@x.lt", role: "USER", emailVerified: true } });
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <MemoryRouter initialEntries={["/projects/9/statistics"]}>
          <Routes>
            <Route path="/projects/:id/statistics" element={<ProjectStatistics />} />
          </Routes>
        </MemoryRouter>
      </AuthProvider>
    </QueryClientProvider>
  );
}

const text = () => document.body.textContent;

beforeEach(() => {
  jest.clearAllMocks();
  localStorage.clear();
  document.body.innerHTML = "";
});

test("shows the summary, breakdowns and task lists", async () => {
  getProjectStatistics.mockResolvedValue(STATISTICS);
  const view = renderStatistics();

  await waitFor(() => expect(text()).toContain("Tasks by status"));
  expect(getProjectStatistics).toHaveBeenCalledWith(9);
  expect(text()).toContain("40%");
  expect(text()).toContain("2 of 5 tasks done");
  expect(text()).toContain("Done: 2 (40%)");
  expect(text()).toContain("Ann Lee");
  expect(text()).toContain("backend");
  expect(text()).toContain("Ship login");
  expect(text()).toContain("date unknown");
  expect(text()).toContain("Fix checkout");
  expect(text()).toContain("3 days overdue");
  expect(text()).toContain("1 task was finished before completion dates were recorded");
  // a member without tasks gets no progress bar
  expect(document.querySelectorAll('[role="progressbar"]')).toHaveLength(2);
  expect(document.querySelectorAll('[role="listitem"]')).toHaveLength(5);
  view.unmount();
});

test("an empty project shows placeholders instead of charts", async () => {
  getProjectStatistics.mockResolvedValue({
    ...STATISTICS,
    totalTasks: 0,
    doneTasks: 0,
    completionPercent: 0,
    overdueTasks: 0,
    tasksByStatus: { TODO: 0, IN_PROGRESS: 0, FOR_REVIEW: 0, DONE: 0 },
    openTasksByPriority: { LOW: 0, MEDIUM: 0, HIGH: 0, CRITICAL: 0 },
    completedPerWeek: weeks([0, 0, 0, 0, 0]),
    doneWithoutCompletionDate: 0,
    labels: [],
    recentlyCompleted: [],
    overdue: [],
  });
  const view = renderStatistics();

  await waitFor(() => expect(text()).toContain("No tasks for display"));
  expect(text()).toContain("No tasks completed yet.");
  expect(text()).toContain("Nothing is overdue.");
  expect(text()).toContain("No open tasks.");
  expect(text()).not.toContain("Labels");
  view.unmount();
});

test("a failed request shows a message", async () => {
  getProjectStatistics.mockRejectedValue(new Error("boom"));
  const view = renderStatistics();

  await waitFor(() => expect(text()).toContain("No statistics for display"));
  view.unmount();
});
