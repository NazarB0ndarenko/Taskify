import axios from "axios";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { AuthProvider } from "../../context/AuthContext";
import { ProjectContext } from "../../pages/Project";
import { projectPermissions } from "../projects/projectPermissions";
import Tasks from "./Tasks";
import AssigneeChips from "./AssigneeChips";
import Members from "../projects/Members";
import { changeMemberRole, getProjectMembers } from "../services/apiProjects";
import * as tasksApi from "../services/apiTasks";
import { act, flush, render, waitFor } from "../../testUtils";

// axios ships as an ES module that CRA's Jest setup cannot load, so replace it entirely
jest.mock("axios", () => ({
  get: jest.fn(),
  post: jest.fn(),
  create: () => ({ interceptors: { request: { use: () => {} } } }),
}));
jest.mock("react-hot-toast", () => ({ error: jest.fn(), success: jest.fn() }));
jest.mock("../services/apiProjects", () => ({
  getProjectMembers: jest.fn(),
  changeMemberRole: jest.fn(),
  kickMember: jest.fn(),
}));
jest.mock("../services/apiTasks", () => ({
  getAll: jest.fn(),
  createTask: jest.fn(),
  updateTask: jest.fn(),
  deleteTask: jest.fn(),
  updateTaskStatus: jest.fn(),
  getAssignees: jest.fn(),
  assignMember: jest.fn(),
  unassignMember: jest.fn(),
  getAllComments: jest.fn(),
  addComment: jest.fn(),
  deleteComment: jest.fn(),
}));

const TASK = {
  id: 5,
  title: "Write docs",
  status: "TODO",
  priority: "LOW",
  projectId: 9,
  assignees: [
    { memberId: 11, email: "bob@x.lt", firstName: "Bob", lastName: "Kim" },
    { memberId: 12, email: "cid@x.lt", firstName: "Cid", lastName: "Roe" },
  ],
};

function renderInProject(role, ui, path = "/projects/9/tasks") {
  localStorage.setItem("jwt", JSON.stringify("session.jwt"));
  axios.get.mockResolvedValue({ data: { id: 1, email: "ann@x.lt", role: "USER", emailVerified: true } });
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <MemoryRouter initialEntries={[path]}>
          <ProjectContext.Provider value={{ ...projectPermissions(role), userId: 1, project: { id: 9 } }}>
            <Routes>
              <Route path="/projects/:id/tasks" element={ui} />
              <Route path="/projects/:id/members" element={ui} />
            </Routes>
          </ProjectContext.Provider>
        </MemoryRouter>
      </AuthProvider>
    </QueryClientProvider>
  );
}

const text = () => document.body.textContent;

beforeEach(() => {
  jest.clearAllMocks();
  localStorage.clear();
  // CRA resets mock implementations before every test
  tasksApi.getAll.mockImplementation((status) =>
    Promise.resolve(status === "todo" ? [TASK] : [])
  );
  tasksApi.getAssignees.mockResolvedValue({ assignees: TASK.assignees });
  tasksApi.getAllComments.mockResolvedValue([]);
  tasksApi.updateTaskStatus.mockResolvedValue({ ...TASK, status: "DONE" });
  getProjectMembers.mockResolvedValue({ content: [], totalPages: 1 });
});

describe("task cards", () => {
  it("show the assignees' initials", async () => {
    const { unmount } = renderInProject("USER", <Tasks />);
    await waitFor(() => expect(text()).toContain("Write docs"));

    const card = [...document.querySelectorAll("button")].find((b) => b.textContent.includes("Write docs"));
    expect(card.textContent).toContain("BK");
    expect(card.textContent).toContain("CR");
    expect(card.querySelector('[aria-label="Assigned to Bob Kim, Cid Roe"]')).not.toBeNull();
    unmount();
  });

  it("summarise long assignee lists", () => {
    const many = [1, 2, 3, 4, 5].map((i) => ({ memberId: i, firstName: `F${i}`, lastName: "L", email: `${i}@x.lt` }));
    const { container, unmount } = render(<AssigneeChips assignees={many} />);

    expect(container.textContent).toBe("FLFLFL+2");
    unmount();
  });
});

describe("task popup on the board", () => {
  it("stays open after a status change moves the task to another column", async () => {
    const { unmount } = renderInProject("OWNER", <Tasks />);
    await waitFor(() => expect(text()).toContain("Write docs"));

    const card = [...document.querySelectorAll("button")].find((b) => b.textContent.includes("Write docs"));
    await act(async () => card.click());
    const dialog = () => document.querySelector('[role="dialog"]');
    expect(dialog()).not.toBeNull();

    const status = dialog().querySelector("select#status");
    act(() => {
      status.value = "DONE";
      status.dispatchEvent(new Event("change", { bubbles: true }));
    });
    await flush();

    expect(tasksApi.updateTaskStatus).toHaveBeenCalledWith(5, "DONE");
    expect(dialog()).not.toBeNull();
    expect(dialog().querySelector("select#status").value).toBe("DONE");
    unmount();
  });

  it("closes with its close button", async () => {
    const { unmount } = renderInProject("USER", <Tasks />);
    await waitFor(() => expect(text()).toContain("Write docs"));
    const card = [...document.querySelectorAll("button")].find((b) => b.textContent.includes("Write docs"));
    await act(async () => card.click());

    await act(async () => document.querySelector('[aria-label="Close"]').click());
    expect(document.querySelector('[role="dialog"]')).toBeNull();
    unmount();
  });
});

describe("member roles", () => {
  const MEMBERS = [
    { userId: 1, projectMemberId: 10, firstName: "Ann", lastName: "Lee", email: "ann@x.lt", projectRole: "OWNER" },
    { userId: 2, projectMemberId: 11, firstName: "Bob", lastName: "Kim", email: "bob@x.lt", projectRole: "USER" },
  ];

  it("lets the owner make a member a manager", async () => {
    getProjectMembers.mockResolvedValue({ content: MEMBERS, totalPages: 1 });
    changeMemberRole.mockResolvedValue();
    const { unmount } = renderInProject("OWNER", <Members />, "/projects/9/members");
    await waitFor(() => expect(text()).toContain("Bob"));

    expect(document.querySelector('select[aria-label="Role of ann@x.lt"]')).toBeNull(); // the owner's own role
    const select = document.querySelector('select[aria-label="Role of bob@x.lt"]');
    act(() => {
      select.value = "MANAGER";
      select.dispatchEvent(new Event("change", { bubbles: true }));
    });
    await flush();

    expect(changeMemberRole).toHaveBeenCalledWith(9, 11, "MANAGER", expect.anything());
    unmount();
  });

  it("shows roles as text to everyone else", async () => {
    getProjectMembers.mockResolvedValue({ content: MEMBERS, totalPages: 1 });
    const { unmount } = renderInProject("MANAGER", <Members />, "/projects/9/members");
    await waitFor(() => expect(text()).toContain("Bob"));

    expect(document.querySelector('select[aria-label^="Role of"]')).toBeNull();
    expect(text()).toContain("Member");
    expect(text()).toContain("Owner");
    unmount();
  });
});
