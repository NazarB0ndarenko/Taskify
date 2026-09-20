import toast from "react-hot-toast";
import { errorParser } from "./functions";
import { isSessionExpired } from "../hooks/useLogoutOnSessionExpiry";

jest.mock("react-hot-toast", () => ({ error: jest.fn(), success: jest.fn() }));

describe("errorParser", () => {
  beforeEach(() => jest.clearAllMocks());

  it("reports an unreachable server", () => {
    errorParser({ code: "ERR_NETWORK" });
    expect(toast.error).toHaveBeenCalledWith(
      "Service is currently unavailable! Please, try again later!"
    );
  });

  it("shows the first field of a validation error", () => {
    errorParser({
      response: { data: { errors: { title: "must not be blank", other: "x" } } },
    });
    expect(toast.error).toHaveBeenCalledWith("title: must not be blank");
  });

  it("falls back to the {error} body, then the {message} body", () => {
    errorParser({ response: { data: { error: "Email already in use" } } });
    expect(toast.error).toHaveBeenLastCalledWith("Email already in use");

    errorParser({ response: { data: { message: "You are not the owner" } } });
    expect(toast.error).toHaveBeenLastCalledWith("You are not the owner");
  });

  it("uses a generic message when the response has no details", () => {
    errorParser({});
    expect(toast.error).toHaveBeenCalledWith("Wrong input. Check and try again!");
  });
});

describe("isSessionExpired", () => {
  it("detects an expired JWT message", () => {
    expect(
      isSessionExpired({ response: { data: { message: "JWT expired at ..." } } })
    ).toBe(true);
  });

  it("ignores other errors and missing responses", () => {
    expect(isSessionExpired({ response: { data: { message: "Forbidden" } } })).toBe(false);
    expect(isSessionExpired(undefined)).toBe(false);
  });
});
