/**
 * Google sign-in uses the backend's OAuth 2.0 authorization-code flow:
 * the browser goes to the backend, which redirects to Google and, once Google has confirmed the account,
 * redirects back to `/oauth2/callback#token=<JWT>` or `/oauth2/callback?error=<code>`.
 */
export const googleLoginUrl = () =>
  `${process.env.REACT_APP_BACKEND_DOMAIN}/oauth2/authorization/google`;

const ERROR_MESSAGES = {
  access_denied: "Google sign-in was cancelled.",
  email_not_verified:
    "An account with this email already exists, but Google has not verified the address. Sign in with your password instead.",
  missing_email: "Google did not share an email address for this account.",
  account_disabled: "This account has been disabled.",
};

export const googleLoginErrorMessage = (code) =>
  ERROR_MESSAGES[code] || "Google sign-in failed. Please try again.";

/** Reads the result the backend put into the callback URL. */
export function parseGoogleCallback(search, hash) {
  const error = new URLSearchParams(search).get("error");
  const token = new URLSearchParams(hash.replace(/^#/, "")).get("token");
  return { token: error ? null : token, error: error || (token ? null : "missing_token") };
}
