import axios from "axios";
import toast from "react-hot-toast";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { AuthProvider } from "../../context/AuthContext";
import OAuthCallback from "../../pages/OAuthCallback";
import GoogleLoginButton from "./GoogleLoginButton";
import ProtectedRoute from "./ProtectedRoute";
import { googleLoginErrorMessage, parseGoogleCallback } from "./googleLogin";
import { act, flush, render } from "../../testUtils";

// axios ships as an ES module that CRA's Jest setup cannot load, so replace it entirely
jest.mock("axios", () => ({ get: jest.fn(), post: jest.fn() }));
jest.mock("react-hot-toast", () => ({ error: jest.fn(), success: jest.fn() }));

const USER = { id: 1, email: "ann@gmail.com", role: "USER", emailVerified: true };
const originalLocation = window.location;

function App({ path }) {
  return (
    <AuthProvider>
      <MemoryRouter initialEntries={[path]}>
        <Routes>
          <Route path="/oauth2/callback" element={<OAuthCallback />} />
          <Route path="/login" element={<p>login page</p>} />
          <Route path="/verify-email" element={<p>verify email page</p>} />
          <Route
            path="/dashboard"
            element={
              <ProtectedRoute>
                <p>dashboard</p>
              </ProtectedRoute>
            }
          />
        </Routes>
      </MemoryRouter>
    </AuthProvider>
  );
}

beforeEach(() => {
  jest.clearAllMocks();
  localStorage.clear();
  process.env.REACT_APP_BACKEND_DOMAIN = "http://localhost:8080";
  process.env.REACT_APP_API_URL = "http://localhost:8080/api/v1";
});

afterEach(() => {
  window.location = originalLocation;
});

describe("GoogleLoginButton", () => {
  beforeEach(() => {
    delete window.location;
    window.location = { ...originalLocation, assign: jest.fn() };
  });

  it("starts the backend OAuth flow once and shows a loading state", () => {
    const { unmount } = render(<GoogleLoginButton />);
    const button = document.querySelector("button");
    expect(button.textContent).toContain("Continue with Google");
    expect(button.type).toBe("button"); // never submits the surrounding email/password form

    act(() => button.click());
    act(() => button.click());

    expect(window.location.assign).toHaveBeenCalledTimes(1);
    expect(window.location.assign).toHaveBeenCalledWith(
      "http://localhost:8080/oauth2/authorization/google"
    );
    expect(button.disabled).toBe(true);
    expect(button.textContent).toContain("Redirecting to Google");
    unmount();
  });
});

describe("OAuth callback", () => {
  it("stores the JWT, verifies it and enters the app", async () => {
    axios.get.mockResolvedValue({ data: USER });

    const { container, unmount } = render(
      <App path="/oauth2/callback#token=app.jwt.token" />
    );
    expect(container.textContent).toContain("Signing you in with Google");
    await flush();
    await flush();

    expect(JSON.parse(localStorage.getItem("jwt"))).toBe("app.jwt.token");
    expect(axios.get).toHaveBeenCalledWith(
      "http://localhost:8080/api/v1/identity",
      { headers: { Authorization: "Bearer app.jwt.token" } }
    );
    expect(container.textContent).toContain("dashboard");
    expect(toast.success).toHaveBeenCalledWith("Signed in with Google");
    unmount();
  });

  it("sends Google users with an unverified email to the verification page", async () => {
    axios.get.mockResolvedValue({ data: { ...USER, emailVerified: false } });

    const { container, unmount } = render(
      <App path="/oauth2/callback#token=app.jwt.token" />
    );
    await flush();
    await flush();

    expect(container.textContent).toContain("verify email page");
    expect(container.textContent).not.toContain("dashboard");
    unmount();
  });

  it("shows the backend's error reason and returns to the login page", async () => {
    const { container, unmount } = render(
      <App path="/oauth2/callback?error=account_disabled" />
    );
    await flush();

    expect(toast.error).toHaveBeenCalledWith("This account has been disabled.");
    expect(container.textContent).toContain("login page");
    expect(localStorage.getItem("jwt")).toBeNull();
    expect(axios.get).not.toHaveBeenCalled();
    unmount();
  });

  it("returns to login when the received token is rejected", async () => {
    axios.get.mockRejectedValue({ response: { status: 403 } });

    const { container, unmount } = render(
      <App path="/oauth2/callback#token=bad.token" />
    );
    await flush();
    await flush();

    expect(container.textContent).toContain("login page");
    expect(localStorage.getItem("jwt")).toBeNull();
    unmount();
  });
});

describe("Session handling", () => {
  it("keeps a valid stored session after a page refresh", async () => {
    localStorage.setItem("jwt", JSON.stringify("stored.jwt"));
    axios.get.mockResolvedValue({ data: USER });

    const { container, unmount } = render(<App path="/dashboard" />);
    await flush();

    expect(container.textContent).toContain("dashboard");
    unmount();
  });

  it("clears an expired stored session instead of loading forever", async () => {
    localStorage.setItem("jwt", JSON.stringify("expired.jwt"));
    axios.get.mockRejectedValue({ response: { status: 403 } });

    const { container, unmount } = render(<App path="/dashboard" />);
    await flush();

    expect(container.textContent).toContain("login page");
    expect(localStorage.getItem("jwt")).toBeNull();
    expect(toast.error).toHaveBeenCalledWith(
      "Your session has expired. Please sign in again."
    );
    unmount();
  });

  it("redirects anonymous visitors of protected pages to login", async () => {
    const { container, unmount } = render(<App path="/dashboard" />);
    await flush();

    expect(container.textContent).toContain("login page");
    expect(axios.get).not.toHaveBeenCalled();
    unmount();
  });
});

describe("googleLogin helpers", () => {
  it("parses success and error callbacks", () => {
    expect(parseGoogleCallback("", "#token=a.b.c")).toEqual({
      token: "a.b.c",
      error: null,
    });
    expect(parseGoogleCallback("?error=access_denied", "")).toEqual({
      token: null,
      error: "access_denied",
    });
    expect(parseGoogleCallback("", "")).toEqual({
      token: null,
      error: "missing_token",
    });
  });

  it("maps unknown error codes to a generic message", () => {
    expect(googleLoginErrorMessage("access_denied")).toBe(
      "Google sign-in was cancelled."
    );
    expect(googleLoginErrorMessage("<script>")).toBe(
      "Google sign-in failed. Please try again."
    );
  });
});
