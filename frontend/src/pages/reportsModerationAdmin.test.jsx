import axios from "axios";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { AuthProvider } from "../context/AuthContext";
import RequireRole from "../features/authentication/RequireRole";
import Dashboard from "./Dashboard";
import Reports from "./Reports";
import Moderation from "./Moderation";
import Admin from "./Admin";
import Sidebar from "../ui/Sidebar";
import { ROLES } from "../helpers/roles";
import { validateFiles } from "../features/reports/ReportForm";
import { getMyReports, submitReport } from "../features/services/apiReports";
import { getReportDetail, searchReports, validateReport } from "../features/services/apiModeration";
import { addModerator, disableUser, getModerators, removeModerator } from "../features/services/apiAdmin";
import { act, flush, render, waitFor } from "../testUtils";

// axios ships as an ES module that CRA's Jest setup cannot load, so replace it entirely
jest.mock("axios", () => ({ get: jest.fn(), post: jest.fn() }));
jest.mock("react-hot-toast", () => ({ error: jest.fn(), success: jest.fn() }));
jest.mock("../features/services/apiReports", () => ({ submitReport: jest.fn(), getMyReports: jest.fn() }));
jest.mock("../features/services/apiModeration", () => ({
  searchReports: jest.fn(),
  getReportDetail: jest.fn(),
  validateReport: jest.fn(),
}));
jest.mock("../features/services/apiAdmin", () => ({
  getModerators: jest.fn(),
  addModerator: jest.fn(),
  removeModerator: jest.fn(),
  disableUser: jest.fn(),
}));

const account = (role) => ({ id: 1, email: "ann@x.lt", role, emailVerified: true });

function renderApp(path, role) {
  localStorage.setItem("jwt", JSON.stringify("session.jwt"));
  axios.get.mockResolvedValue({ data: account(role) });
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <MemoryRouter initialEntries={[path]}>
          <Sidebar />
          <Routes>
            <Route path="/" element={<Dashboard />} />
            <Route element={<RequireRole role={ROLES.USER} />}>
              <Route path="/projects-all" element={<p>projects page</p>} />
              <Route path="/reports" element={<Reports />} />
            </Route>
            <Route element={<RequireRole role={ROLES.MODERATOR} />}>
              <Route path="/moderation" element={<Moderation />} />
            </Route>
            <Route element={<RequireRole role={ROLES.ADMIN} />}>
              <Route path="/admin" element={<Admin />} />
            </Route>
          </Routes>
        </MemoryRouter>
      </AuthProvider>
    </QueryClientProvider>
  );
}

const button = (text) =>
  [...document.querySelectorAll("button")].find((b) => b.textContent.trim() === text);
const click = async (element) => act(async () => element.click());

function type(selector, value) {
  const element = document.querySelector(selector);
  const prototype = element.tagName === "TEXTAREA" ? HTMLTextAreaElement : HTMLInputElement;
  const setValue = Object.getOwnPropertyDescriptor(prototype.prototype, "value").set;
  act(() => {
    setValue.call(element, value);
    element.dispatchEvent(new Event("input", { bubbles: true }));
  });
}

function select(selector, value) {
  const element = document.querySelector(selector);
  act(() => {
    element.value = value;
    element.dispatchEvent(new Event("change", { bubbles: true }));
  });
}

beforeEach(() => {
  jest.clearAllMocks();
  localStorage.clear();
});

describe("role-based navigation", () => {
  it.each([
    [ROLES.USER, "projects page"],
    [ROLES.MODERATOR, "Moderation"],
    [ROLES.ADMIN, "Administration"],
  ])("sends %s to their own home page", async (role, expected) => {
    searchReports.mockResolvedValue([]);
    getModerators.mockResolvedValue([]);
    const { container, unmount } = renderApp("/", role);
    await flush();

    expect(container.textContent).toContain(expected);
    unmount();
  });

  it("keeps staff out of user pages and users out of staff pages", async () => {
    searchReports.mockResolvedValue([]);
    let view = renderApp("/reports", ROLES.MODERATOR);
    await flush();
    expect(view.container.textContent).toContain("Moderation");
    expect(view.container.textContent).not.toContain("Report a user");
    view.unmount();

    view = renderApp("/admin", ROLES.USER);
    await flush();
    expect(view.container.textContent).toContain("projects page");
    view.unmount();
  });

  it("shows only the navigation entries of the user's role", async () => {
    const { unmount } = renderApp("/projects-all", ROLES.USER);
    await flush();
    const links = [...document.querySelectorAll("a")].map((a) => a.textContent);

    expect(links).toEqual(["All Projects", "My Projects", "Interactions", "Reports"]);
    unmount();
  });
});

describe("Reports page (USER)", () => {
  it("submits a report and lists the user's reports", async () => {
    getMyReports.mockResolvedValue([
      { id: 3, accused: { id: 2, name: "Bob Smith" }, reportType: "SPAM", reportStatus: "IN_REVIEW", createdAt: "2026-01-02T10:00:00" },
    ]);
    submitReport.mockResolvedValue();
    const { container, unmount } = renderApp("/reports", ROLES.USER);
    await waitFor(() => expect(container.textContent).toContain("Bob Smith"));
    expect(container.textContent).toContain("In review");

    type('input[name="accused"]', "bob@x.lt");
    select('select[name="reportType"]', "OFFENSIVE");
    type('textarea[name="description"]', "Insults in comments");
    await click(button("Send report"));

    expect(submitReport).toHaveBeenCalledWith(
      { accused: "bob@x.lt", reportType: "OFFENSIVE", description: "Insults in comments", files: [] },
      expect.anything()
    );
    unmount();
  });

  it("shows an empty state when the user has no reports", async () => {
    getMyReports.mockResolvedValue([]);
    const { container, unmount } = renderApp("/reports", ROLES.USER);
    await waitFor(() => expect(container.textContent).toContain("No reports for display"));
    unmount();
  });

  it("enforces the attachment limits before uploading", () => {
    const file = (name, size) => ({ name, size });
    expect(validateFiles([file("a.png", 10)])).toBeNull();
    expect(validateFiles([1, 2, 3, 4].map((i) => file(`${i}.png`, 1)))).toBe("You can attach up to 3 files.");
    expect(validateFiles([file("big.pdf", 2 * 1024 * 1024 + 1)])).toBe("big.pdf is larger than 2 MB.");
  });
});

describe("Moderation page (MODERATOR)", () => {
  const queue = [{ id: 7, accused: { id: 2, name: "Bob Smith" }, reportType: "SPAM", reportStatus: "OPEN", createdAt: "2026-01-02T10:00:00" }];
  const detail = {
    id: 7,
    reporter: { id: 1, name: "Ann Lee" },
    accused: { id: 2, name: "Bob Smith" },
    reportType: "SPAM",
    reportStatus: "IN_REVIEW",
    description: "Ads everywhere",
    evidencesUrls: ["https://bucket/1.png"],
    createdAt: "2026-01-02T10:00:00",
  };

  async function openReview() {
    searchReports.mockResolvedValue(queue);
    getReportDetail.mockResolvedValue(detail);
    validateReport.mockResolvedValue();
    const view = renderApp("/moderation", ROLES.MODERATOR);
    await waitFor(() => expect(button("Review")).toBeDefined());
    await click(button("Review"));
    await waitFor(() => expect(view.container.textContent).toContain("Report #7"));
    return view;
  }

  it("lists open reports oldest first and filters by status and reason", async () => {
    searchReports.mockResolvedValue(queue);
    const { container, unmount } = renderApp("/moderation", ROLES.MODERATOR);
    await waitFor(() => expect(container.textContent).toContain("Bob Smith"));
    expect(searchReports).toHaveBeenLastCalledWith(
      expect.objectContaining({ reportStatus: "OPEN", reportType: null, sortOrder: "asc", page: 0, size: 10 })
    );

    const [statusSelect, reasonSelect] = document.querySelectorAll("select");
    act(() => {
      statusSelect.value = "RESOLVED";
      statusSelect.dispatchEvent(new Event("change", { bubbles: true }));
    });
    act(() => {
      reasonSelect.value = "SPAM";
      reasonSelect.dispatchEvent(new Event("change", { bubbles: true }));
    });
    await waitFor(() =>
      expect(searchReports).toHaveBeenLastCalledWith(
        expect.objectContaining({ reportStatus: "RESOLVED", reportType: "SPAM" })
      )
    );
    unmount();
  });

  it("shows the report details with reporter, accused, description and evidence", async () => {
    const { container, unmount } = await openReview();

    expect(getReportDetail).toHaveBeenCalledWith(7);
    expect(container.textContent).toContain("Ann Lee (ID 1)");
    expect(container.textContent).toContain("Bob Smith (ID 2)");
    expect(container.textContent).toContain("Ads everywhere");
    expect(document.querySelector('a[href="https://bucket/1.png"]')).not.toBeNull();
    unmount();
  });

  it("dismisses a report", async () => {
    const { unmount } = await openReview();
    await click(button("Dismiss"));

    expect(validateReport).toHaveBeenCalledWith({ reportId: 7, reportStatus: "DISMISSED", userPunishment: "NONE" });
    unmount();
  });

  it("releases the report when the moderator goes back without a decision", async () => {
    const { unmount } = await openReview();
    await click(button("Back without decision"));
    await flush();

    expect(validateReport).toHaveBeenCalledTimes(1);
    expect(validateReport).toHaveBeenCalledWith({ reportId: 7, reportStatus: "OPEN", userPunishment: "NOT_DEFINED" });
    unmount();
  });

  it("bans only after confirmation, and Cancel does nothing", async () => {
    const { unmount } = await openReview();

    await click(button("Ban user"));
    await click(button("Cancel"));
    expect(validateReport).not.toHaveBeenCalled();

    await click(button("Ban user"));
    await click(button("Confirm"));
    expect(validateReport).toHaveBeenCalledWith({ reportId: 7, reportStatus: "RESOLVED", userPunishment: "BAN" });
    unmount();
  });
});

describe("Admin page (ADMIN)", () => {
  it("lists moderators and adds or removes them after confirmation", async () => {
    getModerators.mockResolvedValue([{ id: 4, firstName: "Alice", lastName: "Williams", email: "alice@x.lt" }]);
    addModerator.mockResolvedValue();
    removeModerator.mockResolvedValue();
    const { container, unmount } = renderApp("/admin", ROLES.ADMIN);
    await waitFor(() => expect(container.textContent).toContain("Alice Williams"));

    type('input[name="moderatorEmail"]', "new@x.lt");
    await click(button("Make moderator"));
    await click(button("Confirm"));
    expect(addModerator).toHaveBeenCalledWith("new@x.lt", expect.anything());

    await click(button("Remove"));
    await click(button("Confirm"));
    expect(removeModerator).toHaveBeenCalledWith("alice@x.lt", expect.anything());
    unmount();
  });

  it("disables an account only after confirmation", async () => {
    getModerators.mockResolvedValue([]);
    disableUser.mockResolvedValue();
    const { container, unmount } = renderApp("/admin", ROLES.ADMIN);
    await waitFor(() => expect(container.textContent).toContain("No moderators for display"));
    type('input[name="disableEmail"]', "spammer@x.lt");
    await click(button("Disable account"));
    await click(button("Cancel"));
    expect(disableUser).not.toHaveBeenCalled();

    await click(button("Disable account"));
    await click(button("Confirm"));
    expect(disableUser).toHaveBeenCalledWith("spammer@x.lt");
    unmount();
  });
});
