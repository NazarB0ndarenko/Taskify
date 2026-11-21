import axios from "axios";
import toast from "react-hot-toast";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { AuthProvider } from "../context/AuthContext";
import ProtectedRoute from "../features/authentication/ProtectedRoute";
import {
  requestVerificationCode,
  submitVerificationCode,
} from "../features/services/apiUser";
import VerifyEmail from "./VerifyEmail";
import { act, flush, render } from "../testUtils";

// axios ships as an ES module that CRA's Jest setup cannot load, so replace it entirely
jest.mock("axios", () => ({ get: jest.fn(), post: jest.fn() }));
jest.mock("react-hot-toast", () => ({ error: jest.fn(), success: jest.fn() }));
jest.mock("../features/services/apiUser", () => ({
  requestVerificationCode: jest.fn(),
  submitVerificationCode: jest.fn(),
}));

const UNVERIFIED = { id: 1, email: "ann@x.lt", role: "USER", emailVerified: false };
const VERIFIED = { ...UNVERIFIED, emailVerified: true };

function App({ path }) {
  return (
    <AuthProvider>
      <MemoryRouter initialEntries={[path]}>
        <Routes>
          <Route path="/verify-email" element={<VerifyEmail />} />
          <Route path="/login" element={<p>login page</p>} />
          <Route
            path="/"
            element={
              <ProtectedRoute>
                <p>app home</p>
              </ProtectedRoute>
            }
          />
        </Routes>
      </MemoryRouter>
    </AuthProvider>
  );
}

const button = (text) =>
  [...document.querySelectorAll("button")].find((b) => b.textContent.includes(text));

function typeCode(value) {
  const input = document.querySelector("#verification-code");
  const setValue = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, "value").set;
  act(() => {
    setValue.call(input, value);
    input.dispatchEvent(new Event("input", { bubbles: true }));
  });
}

beforeEach(() => {
  jest.clearAllMocks();
  localStorage.clear();
  localStorage.setItem("jwt", JSON.stringify("session.jwt"));
});

it("sends unverified users from the app to the verification page", async () => {
  axios.get.mockResolvedValue({ data: UNVERIFIED });

  const { container, unmount } = render(<App path="/" />);
  await flush();

  expect(container.textContent).toContain("Verify your email");
  expect(container.textContent).toContain("ann@x.lt");
  expect(container.textContent).not.toContain("app home");
  unmount();
});

it("lets verified users use the app and skips the verification page", async () => {
  axios.get.mockResolvedValue({ data: VERIFIED });

  const { container, unmount } = render(<App path="/verify-email" />);
  await flush();

  expect(container.textContent).toContain("app home");
  unmount();
});

it("sends and resends the code", async () => {
  axios.get.mockResolvedValue({ data: UNVERIFIED });
  requestVerificationCode.mockResolvedValue();

  const { unmount } = render(<App path="/verify-email" />);
  await flush();
  await act(async () => button("Send code").click());

  expect(requestVerificationCode).toHaveBeenCalledTimes(1);
  expect(toast.success).toHaveBeenCalledWith("We sent a verification code to ann@x.lt");
  expect(button("Resend code")).toBeDefined();
  unmount();
});

it("shows the error for a wrong or expired code and stays on the page", async () => {
  axios.get.mockResolvedValue({ data: UNVERIFIED });
  submitVerificationCode.mockRejectedValue({
    response: { status: 400, data: { message: "The verification code is invalid or has expired." } },
  });

  const { container, unmount } = render(<App path="/verify-email" />);
  await flush();
  typeCode("000000");
  await act(async () => button("Verify").click());

  expect(submitVerificationCode).toHaveBeenCalledWith("000000");
  expect(toast.error).toHaveBeenCalledWith("The verification code is invalid or has expired.");
  expect(container.textContent).toContain("Verify your email");
  unmount();
});

it("enters the app after a successful verification", async () => {
  axios.get.mockResolvedValueOnce({ data: UNVERIFIED }).mockResolvedValueOnce({ data: VERIFIED });
  submitVerificationCode.mockResolvedValue();

  const { container, unmount } = render(<App path="/verify-email" />);
  await flush();
  typeCode("123456");
  await act(async () => button("Verify").click());
  await flush();

  expect(toast.success).toHaveBeenCalledWith("Your email is verified!");
  expect(axios.get).toHaveBeenCalledTimes(2); // the identity was refreshed
  expect(container.textContent).toContain("app home");
  unmount();
});
