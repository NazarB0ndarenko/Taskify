import apiClient from "./apiClient";

/** Emails a new 6-digit verification code to the signed-in user (valid for 5 minutes). */
export async function requestVerificationCode() {
  await apiClient.post("/user/email-request");
}

/** Rejects with a 400 error when the code is wrong or has expired. */
export async function submitVerificationCode(code) {
  await apiClient.post("/user/email-code", null, { params: { code } });
}
