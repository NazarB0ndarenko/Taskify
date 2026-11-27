import axios from "axios";
import toast from "react-hot-toast";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { AuthProvider } from "../../context/AuthContext";
import Project, { ProjectContext } from "../../pages/Project";
import ProtectedRoute from "../authentication/ProtectedRoute";
import { LoginForm } from "../authentication/LoginForm";
import TasksList from "../tasks/TasksList";
import TaskPopup from "../tasks/TaskPopup";
import Tasks from "../tasks/Tasks";
import Members from "./Members";
import InvitationForm from "./InvitationForm";
import { UserInvitations } from "../interactions/UserInvitations";
import { projectPermissions } from "./projectPermissions";
import { getProjectInfo, getProjectMembers, sendInvitation } from "../services/apiProjects";
import { act, flush, render, waitFor } from "../../testUtils";

// axios ships as an ES module that CRA's Jest setup cannot load, so replace it entirely
jest.mock("axios", () => ({
  get: jest.fn(),
  post: jest.fn(),
  create: () => ({ interceptors: { request: { use: () => {} } } }),
}));
jest.mock("react-hot-toast", () => ({ error: jest.fn(), success: jest.fn() }));
jest.mock("../services/apiProjects", () => ({
  ...jest.requireActual("../services/apiProjects"),
  getProjectInfo: jest.fn(),
  getProjectMembers: jest.fn(),
  sendInvitation: jest.fn(),
  leaveProject: jest.fn(),
  kickMember: jest.fn(),
}));
jest.mock("../services/apiTasks", () => ({
  getAll: jest.fn(),
  getAssignees: jest.fn(),
  getAllComments: jest.fn(),
  createTask: jest.fn(),
  deleteTask: jest.fn(),
  updateTaskStatus: jest.fn(),
  assignMember: jest.fn(),
  addComment: jest.fn(),
}));
// TaskPopup normally lives inside a Modal
jest.mock("../../ui/Modal", () => ({
  ...jest.requireActual("../../ui/Modal"),
  useModalContext: () => ({ close: jest.fn(), open: jest.fn(), isOpen: true }),
}));

const ME = { id: 1, email: "me@x.lt", role: "USER", emailVerified: true };
const TASK = { id: 5, title: "Write docs", status: "TODO", priority: "LOW", projectId: 9 };

function renderWithAuth(ui, path = "/") {
  localStorage.setItem("jwt", JSON.stringify("session.jwt"));
  axios.get.mockResolvedValue({ data: ME });
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <MemoryRouter initialEntries={[path]}>{ui}</MemoryRouter>
      </AuthProvider>
    </QueryClientProvider>
  );
}

function withProjectRole(role, ui) {
  return (
    <ProjectContext.Provider
      value={{ ...projectPermissions(role), userId: ME.id, project: { id: 9, title: "Demo" } }}
    >
      {ui}
    </ProjectContext.Provider>
  );
}

const text = () => document.body.textContent;
// buttons and button-styled links (project navigation such as "Tasks" or "Owner Panel" is a link)
const button = (label) =>
  [...document.querySelectorAll("button, a")].find((b) => b.textContent.trim() === label);

beforeEach(() => {
  jest.clearAllMocks();
  localStorage.clear();
  sessionStorage.clear();
  // CRA resets mock implementations before every test
  const tasksApi = require("../services/apiTasks");
  tasksApi.getAll.mockResolvedValue([]);
  tasksApi.getAssignees.mockResolvedValue({ assignees: [] });
  tasksApi.getAllComments.mockResolvedValue([]);
  getProjectMembers.mockResolvedValue({ content: [], totalPages: 1 });
});

describe("projectPermissions mirrors the backend rules", () => {
  it.each([
    ["OWNER", { canViewTasks: true, canComment: true, canManageTasks: true, canManageProject: true, canLeave: false }],
    ["MANAGER", { canViewTasks: true, canComment: true, canManageTasks: true, canManageProject: false, canLeave: true }],
    ["USER", { canViewTasks: true, canComment: true, canManageTasks: false, canManageProject: false, canLeave: true }],
    [null, { canViewTasks: false, canComment: false, canManageTasks: false, canManageProject: false, canLeave: false }],
  ])("%s", (role, expected) => {
    expect(projectPermissions(role)).toMatchObject(expected);
  });
});

describe("task board controls", () => {
  it.each([
    ["OWNER", true],
    ["MANAGER", true],
    ["USER", false],
  ])("'Add a card' for %s: %s", async (role, visible) => {
    const { unmount } = renderWithAuth(
      withProjectRole(role, <TasksList heading="To Do" status="TODO" cards={[]} projectId={9} />)
    );
    await flush();

    expect(Boolean(button("Add a card"))).toBe(visible);
    unmount();
  });

  it("owners and managers can delete, change status, assign and see comments", async () => {
    const { unmount } = renderWithAuth(withProjectRole("MANAGER", <TaskPopup task={TASK} />));
    await flush();

    expect(button("Delete")).toBeDefined();
    expect(document.querySelector("select#status")).not.toBeNull();
    expect(text()).toContain("Assignee");
    unmount();
  });

  it("regular members see assignees and comments, but no task management controls", async () => {
    const { getAssignees, getAllComments } = require("../services/apiTasks");
    const { unmount } = renderWithAuth(withProjectRole("USER", <TaskPopup task={TASK} />));
    await flush();

    expect(button("Delete")).toBeUndefined();
    expect(button("Edit")).toBeUndefined();
    expect(document.querySelector("select#status")).toBeNull();
    expect(text()).toContain("To Do"); // status shown as text
    expect(text()).toContain("Assignees");
    expect(document.querySelector('select[name="assignee"]')).toBeNull();
    expect(getAssignees).toHaveBeenCalledWith(5);
    expect(getAllComments).toHaveBeenCalledWith(5);
    expect(document.querySelector('textarea[name="comment"]')).not.toBeNull();
    unmount();
  });

  it("sends visitors who are not members from the task board to the members list", async () => {
    const { unmount } = renderWithAuth(
      withProjectRole(
        null,
        <Routes>
          <Route path="/projects/:id">
            <Route path="tasks" element={<Tasks />} />
            <Route path="members" element={<p>members list</p>} />
          </Route>
        </Routes>
      ),
      "/projects/9/tasks"
    );

    await waitFor(() => expect(text()).toContain("members list"));
    unmount();
  });
});

describe("project page and members", () => {
  async function openProjectAs(projectRole) {
    getProjectInfo.mockResolvedValue({
      id: 9,
      title: "Demo",
      member: Boolean(projectRole),
      projectRole,
      owner: { userId: 2, firstName: "O", lastName: "W", email: "o@x.lt" },
      createdAt: "2026-01-01T00:00:00",
    });
    const view = renderWithAuth(
      <Routes>
        <Route path="/projects/:id" element={<Project />} />
      </Routes>,
      "/projects/9"
    );
    await waitFor(() => expect(text()).toContain("Demo"));
    return view;
  }

  it("shows the owner panel only to the owner", async () => {
    let view = await openProjectAs("OWNER");
    expect(button("Owner Panel")).toBeDefined();
    expect(button("Leave")).toBeUndefined();
    view.unmount();

    view = await openProjectAs("MANAGER");
    expect(button("Owner Panel")).toBeUndefined();
    expect(button("Leave")).toBeDefined();
    expect(button("Tasks")).toBeDefined();
    expect(text()).toContain("Your role: Manager");
    view.unmount();
  });

  it("hides the task board from visitors of a public project", async () => {
    const view = await openProjectAs(null);
    expect(button("Tasks")).toBeUndefined();
    expect(button("Leave")).toBeUndefined();
    expect(button("Project members")).toBeDefined();
    view.unmount();
  });

  it.each([
    ["OWNER", true],
    ["MANAGER", false],
  ])("removing members is available to %s: %s", async (role, visible) => {
    getProjectMembers.mockResolvedValue({
      content: [
        { userId: 1, projectMemberId: 10, email: "me@x.lt", projectRole: role },
        { userId: 3, projectMemberId: 11, email: "bob@x.lt", projectRole: "USER" },
      ],
      totalPages: 1,
    });
    const { unmount } = renderWithAuth(withProjectRole(role, <Members />));
    try {
      await waitFor(() => expect(document.querySelectorAll("tbody tr")).toHaveLength(2));

      expect(Boolean(button("Remove from project"))).toBe(visible);
      expect([...document.querySelectorAll("th")].some((th) => th.textContent === "Action")).toBe(visible);
    } finally {
      unmount();
    }
  });
});

describe("sending invitations", () => {
  function typeEmail(value) {
    const input = document.querySelector('input[name="inviteEmail"]');
    const setValue = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, "value").set;
    act(() => {
      setValue.call(input, value);
      input.dispatchEvent(new Event("input", { bubbles: true }));
    });
  }

  it("sends the invitation for the project and clears the field", async () => {
    sendInvitation.mockResolvedValue();
    const { unmount } = renderWithAuth(<InvitationForm projectId={9} />);
    await flush();

    typeEmail(" bob@x.lt ");
    await act(async () => button("Send invitation").click());

    expect(sendInvitation).toHaveBeenCalledWith(9, "bob@x.lt", expect.anything());
    expect(document.querySelector('input[name="inviteEmail"]').value).toBe("");
    unmount();
  });

  it("rejects an obviously invalid address before calling the backend", async () => {
    const { unmount } = renderWithAuth(<InvitationForm projectId={9} />);
    await flush();

    typeEmail("not-an-email");
    await act(async () => button("Send invitation").click());

    expect(sendInvitation).not.toHaveBeenCalled();
    expect(toast.error).toHaveBeenCalledWith("Enter a valid email address.");
    unmount();
  });

  it("shows the backend's reason when the invitation is refused", async () => {
    sendInvitation.mockRejectedValue({
      response: { status: 409, data: { message: "User already has a pending invitiation / application." } },
    });
    const { unmount } = renderWithAuth(<InvitationForm projectId={9} />);
    await flush();

    typeEmail("bob@x.lt");
    await act(async () => button("Send invitation").click());

    expect(toast.error).toHaveBeenCalledWith("User already has a pending invitiation / application.");
    expect(document.querySelector('input[name="inviteEmail"]').value).toBe("bob@x.lt");
    unmount();
  });
});

describe("the invitation link from the email", () => {
  const invitation = (id) => ({
    id,
    project: { id: 9, title: "Demo" },
    owner: { firstName: "O", lastName: "W", email: "o@x.lt" },
    initAt: "2026-01-01T00:00:00",
  });

  it("highlights the linked invitation", async () => {
    const { unmount } = renderWithAuth(
      <UserInvitations invitations={[invitation(54), invitation(55)]} />,
      "/interactions/invitations?invitation=55"
    );
    await flush();

    const current = document.querySelector('tr[aria-current="true"]');
    expect(current).not.toBeNull();
    expect(current.textContent).toContain("Demo");
    expect(text()).not.toContain("no longer pending");
    unmount();
  });

  it("explains when the linked invitation is no longer pending", async () => {
    const { unmount } = renderWithAuth(
      <UserInvitations invitations={[]} />,
      "/interactions/invitations?invitation=55"
    );
    await flush();

    expect(text()).toContain("This invitation is no longer pending");
    unmount();
  });

  it("brings a signed-out user back to the invitation after signing in", async () => {
    // signed out: the protected invitations page sends them to login and remembers the page
    const app = (
      <Routes>
        <Route
          path="/interactions/invitations"
          element={
            <ProtectedRoute>
              <p>invitations page</p>
            </ProtectedRoute>
          }
        />
        <Route path="/login" element={<LoginForm />} />
      </Routes>
    );
    const queryClient = new QueryClient();
    let view = render(
      <QueryClientProvider client={queryClient}>
        <AuthProvider>
          <MemoryRouter initialEntries={["/interactions/invitations?invitation=55"]}>{app}</MemoryRouter>
        </AuthProvider>
      </QueryClientProvider>
    );
    await flush();
    expect(sessionStorage.getItem("returnPath")).toBe("/interactions/invitations?invitation=55");
    view.unmount();

    // signed in on the login page: redirected to the remembered page, which is then forgotten
    view = renderWithAuth(app, "/login");
    await waitFor(() => expect(text()).toContain("invitations page"));
    expect(sessionStorage.getItem("returnPath")).toBeNull();
    view.unmount();
  });
});
