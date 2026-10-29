import axios from "axios";
import toast from "react-hot-toast";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { MemoryRouter } from "react-router-dom";
import { AuthProvider } from "../../context/AuthContext";
import { ProjectContext } from "../../pages/Project";
import { projectPermissions } from "../projects/projectPermissions";
import TaskPopup from "./TaskPopup";
import TasksList from "./TasksList";
import { toInputDateTime } from "./TaskEditForm";
import { getProjectMembers } from "../services/apiProjects";
import * as tasksApi from "../services/apiTasks";
import { act, flush, render, waitFor } from "../../testUtils";

// axios ships as an ES module that CRA's Jest setup cannot load, so replace it entirely
jest.mock("axios", () => ({
  get: jest.fn(),
  post: jest.fn(),
  create: () => ({ interceptors: { request: { use: () => {} } } }),
}));
jest.mock("react-hot-toast", () => ({ error: jest.fn(), success: jest.fn() }));
jest.mock("../services/apiProjects", () => ({ getProjectMembers: jest.fn() }));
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
// TaskPopup normally lives inside a Modal
jest.mock("../../ui/Modal", () => ({
  ...jest.requireActual("../../ui/Modal"),
  useModalContext: () => ({ close: jest.fn(), open: jest.fn(), isOpen: true }),
}));

const TASK = {
  id: 5,
  title: "Write docs",
  description: "Old description",
  status: "IN_PROGRESS",
  priority: "LOW",
  deadline: "2026-03-01T12:00:00",
  projectId: 9,
};
const MEMBERS = [
  {
    userId: 1,
    projectMemberId: 10,
    firstName: "Ann",
    lastName: "Lee",
    email: "ann@x.lt",
    projectRole: "OWNER",
  },
  {
    userId: 2,
    projectMemberId: 11,
    firstName: "Bob",
    lastName: "Kim",
    email: "bob@x.lt",
    projectRole: "USER",
  },
  {
    userId: 3,
    projectMemberId: 12,
    firstName: "Cid",
    lastName: "Roe",
    email: "cid@x.lt",
    projectRole: "MANAGER",
  },
];

let queryClient;

function renderPopup(role = "OWNER", task = TASK, onTaskChange) {
  localStorage.setItem("jwt", JSON.stringify("session.jwt"));
  axios.get.mockResolvedValue({
    data: { id: 1, email: "ann@x.lt", role: "USER", emailVerified: true },
  });
  queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  });
  return render(
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <MemoryRouter>
          <ProjectContext.Provider
            value={{
              ...projectPermissions(role),
              userId: 1,
              project: { id: 9 },
            }}
          >
            <TaskPopup task={task} onTaskChange={onTaskChange} />
          </ProjectContext.Provider>
        </MemoryRouter>
      </AuthProvider>
    </QueryClientProvider>,
  );
}

const text = () => document.body.textContent;
const button = (label) =>
  [...document.querySelectorAll("button")].find(
    (b) => b.textContent.trim() === label,
  );
const click = (element) => act(async () => element.click());

function setValue(selector, value) {
  const element = document.querySelector(selector);
  const proto =
    element.tagName === "TEXTAREA"
      ? HTMLTextAreaElement
      : element.tagName === "SELECT"
        ? HTMLSelectElement
        : HTMLInputElement;
  const setter = Object.getOwnPropertyDescriptor(proto.prototype, "value").set;
  act(() => {
    setter.call(element, value);
    element.dispatchEvent(
      new Event(element.tagName === "SELECT" ? "change" : "input", {
        bubbles: true,
      }),
    );
  });
}

beforeEach(() => {
  jest.clearAllMocks();
  localStorage.clear();
  // CRA resets mock implementations before every test
  getProjectMembers.mockResolvedValue({ content: MEMBERS, totalPages: 1 });
  tasksApi.getAssignees.mockResolvedValue({
    assignees: [{ memberId: 11, email: "bob@x.lt" }],
  });
  tasksApi.getAllComments.mockResolvedValue([
    {
      id: 40,
      message: "Looks good",
      postedAt: "2026-01-02T10:00:00",
      userInfo: { firstName: "Cid", lastName: "Roe", email: "cid@x.lt" },
    },
  ]);
  tasksApi.updateTask.mockResolvedValue({ ...TASK });
  tasksApi.assignMember.mockResolvedValue({});
  tasksApi.unassignMember.mockResolvedValue();
  tasksApi.deleteComment.mockResolvedValue();
  tasksApi.addComment.mockResolvedValue({});
});

describe("task editing", () => {
  it("prefills the form and saves all editable fields, keeping the status", async () => {
    const { unmount } = renderPopup("MANAGER");
    await flush();

    await click(button("Edit"));
    expect(document.querySelector('input[name="title"]').value).toBe(
      "Write docs",
    );
    expect(document.querySelector('textarea[name="description"]').value).toBe(
      "Old description",
    );
    expect(document.querySelector('select[name="priority"]').value).toBe("LOW");
    expect(document.querySelector('input[name="deadline"]').value).toBe(
      "2026-03-01T12:00",
    );

    setValue('input[name="title"]', "  Write better docs ");
    setValue('select[name="priority"]', "HIGH");
    setValue('input[name="deadline"]', "2026-04-02T09:30");
    await click(button("Save changes"));

    expect(tasksApi.updateTask).toHaveBeenCalledWith(5, {
      title: "Write better docs",
      description: "Old description",
      status: "IN_PROGRESS",
      priority: "HIGH",
      deadline: "2026-04-02T09:30:00",
    });
    expect(toast.success).toHaveBeenCalledWith("Task updated");
    expect(button("Edit")).toBeDefined(); // back to the read view
    unmount();
  });

  it("requires a title", async () => {
    const { unmount } = renderPopup("OWNER");
    await flush();
    await click(button("Edit"));

    setValue('input[name="title"]', "   ");
    expect(button("Save changes").disabled).toBe(true);
    expect(tasksApi.updateTask).not.toHaveBeenCalled();
    unmount();
  });

  it("keeps the form open and shows the backend error when saving fails", async () => {
    tasksApi.updateTask.mockRejectedValue({
      response: { status: 400, data: { message: "Title cannot be empty" } },
    });
    const { unmount } = renderPopup("OWNER");
    await flush();
    await click(button("Edit"));
    await click(button("Save changes"));

    expect(toast.error).toHaveBeenCalledWith("Title cannot be empty");
    expect(button("Save changes")).toBeDefined();
    unmount();
  });

  it("is not offered to regular members", async () => {
    const { unmount } = renderPopup("USER");
    await flush();

    expect(button("Edit")).toBeUndefined();
    unmount();
  });

  it("shows the saved values in the open popup right away", async () => {
    tasksApi.updateTask.mockResolvedValue({ ...TASK, title: "Renamed" });
    const onTaskChange = jest.fn();
    const { unmount } = renderPopup("OWNER", TASK, onTaskChange);
    await flush();
    await click(button("Edit"));
    setValue('input[name="title"]', "Renamed");
    await click(button("Save changes"));

    expect(onTaskChange).toHaveBeenCalledWith(expect.objectContaining({ title: "Renamed" }));
    unmount();
  });

  it("converts backend dates for the date input", () => {
    expect(toInputDateTime("2026-03-01T12:00:00")).toBe("2026-03-01T12:00");
    expect(toInputDateTime(null)).toBe("");
  });
});

describe("assignees", () => {
  it("shows every assignee by name and offers only unassigned project members", async () => {
    tasksApi.getAssignees.mockResolvedValue({
      assignees: [
        { memberId: 11, email: "bob@x.lt" },
        { memberId: 12, email: "cid@x.lt" },
      ],
    });
    const { unmount } = renderPopup("OWNER");
    await waitFor(() => expect(text()).toContain("Bob Kim (bob@x.lt)"));

    expect(text()).toContain("Cid Roe (cid@x.lt)");
    const options = [
      ...document.querySelectorAll('select[name="assignee"] option'),
    ].map((o) => o.textContent);
    expect(options).toEqual(["Choose a member…", "Ann Lee (ann@x.lt)"]);
    unmount();
  });

  it("assigns the chosen member by project member id and refreshes the list", async () => {
    const { unmount } = renderPopup("MANAGER");
    await waitFor(() =>
      expect(
        document.querySelectorAll('select[name="assignee"] option').length,
      ).toBe(3),
    );

    setValue('select[name="assignee"]', "12");
    await click(button("Assign"));

    expect(tasksApi.assignMember).toHaveBeenCalledWith(5, 12);
    await waitFor(() => expect(tasksApi.getAssignees).toHaveBeenCalledTimes(2));
    unmount();
  });

  it("unassigns the right member", async () => {
    const { unmount } = renderPopup("OWNER");
    await waitFor(() => expect(text()).toContain("Bob Kim"));

    await click(
      document.querySelector('button[aria-label="Unassign bob@x.lt"]'),
    );

    expect(tasksApi.unassignMember).toHaveBeenCalledWith(5, 11);
    expect(toast.success).toHaveBeenCalledWith("Member unassigned");
    unmount();
  });

  it("reports a failed assignment", async () => {
    tasksApi.assignMember.mockRejectedValue({
      response: {
        status: 409,
        data: { message: "Member is already assigned to this task." },
      },
    });
    const { unmount } = renderPopup("OWNER");
    await waitFor(() =>
      expect(
        document.querySelectorAll('select[name="assignee"] option').length,
      ).toBe(3),
    );

    setValue('select[name="assignee"]', "10");
    await click(button("Assign"));

    expect(toast.error).toHaveBeenCalledWith(
      "Member is already assigned to this task.",
    );
    unmount();
  });
});

describe("comments", () => {
  it("shows author name and time, and posts new comments", async () => {
    const { unmount } = renderPopup("OWNER");
    await waitFor(() => expect(text()).toContain("Looks good"));
    expect(text()).toContain("Cid Roe ·");

    setValue('textarea[name="comment"]', "  Ship it  ");
    await click(button("Send"));

    expect(tasksApi.addComment).toHaveBeenCalledWith(5, { message: "Ship it" });
    unmount();
  });

  it("lets regular members delete only their own comments", async () => {
    tasksApi.getAllComments.mockResolvedValue([
      { id: 40, message: "Mine", postedAt: "2026-01-02T10:00:00", userInfo: { email: "ann@x.lt" } },
      { id: 41, message: "Theirs", postedAt: "2026-01-02T11:00:00", userInfo: { email: "cid@x.lt" } },
    ]);
    const { unmount } = renderPopup("USER");
    await waitFor(() => expect(text()).toContain("Theirs"));

    const commentDeletes = [...document.querySelectorAll("button")].filter((b) => b.textContent === "Delete");
    expect(commentDeletes).toHaveLength(1); // only next to "Mine" (the signed-in user is ann@x.lt)
    await click(commentDeletes[0]);
    await click(button("Confirm"));
    expect(tasksApi.deleteComment).toHaveBeenCalledWith(40);
    unmount();
  });

  it("deletes a comment only after confirmation", async () => {
    const { unmount } = renderPopup("MANAGER");
    await waitFor(() => expect(text()).toContain("Looks good"));

    // the popup has two "Delete" buttons: the task's and the comment's (the last one)
    const commentDelete = () =>
      [...document.querySelectorAll("button")]
        .filter((b) => b.textContent === "Delete")
        .pop();

    await click(commentDelete());
    await click(button("Cancel"));
    expect(tasksApi.deleteComment).not.toHaveBeenCalled();

    await click(commentDelete());
    await click(button("Confirm"));

    expect(tasksApi.deleteComment).toHaveBeenCalledWith(40);
    await waitFor(() =>
      expect(tasksApi.getAllComments).toHaveBeenCalledTimes(2),
    );
    unmount();
  });
});

describe("existing board actions still work", () => {
  it("creates tasks from the column", async () => {
    tasksApi.createTask.mockResolvedValue({});
    localStorage.setItem("jwt", JSON.stringify("session.jwt"));
    axios.get.mockResolvedValue({
      data: { id: 1, email: "ann@x.lt", role: "USER", emailVerified: true },
    });
    const client = new QueryClient();
    const { unmount } = render(
      <QueryClientProvider client={client}>
        <AuthProvider>
          <ProjectContext.Provider
            value={{
              ...projectPermissions("OWNER"),
              userId: 1,
              project: { id: 9 },
            }}
          >
            <TasksList
              heading="To Do"
              status="TODO"
              cards={[TASK]}
              projectId={9}
            />
          </ProjectContext.Provider>
        </AuthProvider>
      </QueryClientProvider>,
    );
    await flush();

    await click(button("Add a card"));
    setValue('input[name="title"]', "New task");
    await click(button("Confirm"));

    expect(tasksApi.createTask).toHaveBeenCalledWith(
      expect.objectContaining({
        title: "New task",
        status: "TODO",
        projectId: 9,
      }),
      expect.anything(),
    );
    unmount();
  });

  it("changes the status and deletes tasks", async () => {
    tasksApi.updateTaskStatus.mockResolvedValue({ ...TASK, status: "DONE" });
    tasksApi.deleteTask.mockResolvedValue();
    const onTaskChange = jest.fn();
    const { unmount } = renderPopup("OWNER", TASK, onTaskChange);
    await flush();

    setValue("select#status", "DONE");
    await flush();
    expect(tasksApi.updateTaskStatus).toHaveBeenCalledWith(5, "DONE");
    expect(onTaskChange).toHaveBeenCalledWith(expect.objectContaining({ status: "DONE" }));

    await click(button("Delete"));
    expect(tasksApi.deleteTask).toHaveBeenCalledWith(5);
    unmount();
  });
});
