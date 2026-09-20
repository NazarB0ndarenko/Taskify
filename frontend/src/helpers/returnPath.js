// Remembers which page a signed-out user tried to open (e.g. an invitation link from an email),
// so they land there after signing in, also when the sign-in goes through Google's redirect.
const KEY = "returnPath";

export function saveReturnPath(path) {
  try {
    sessionStorage.setItem(KEY, path);
  } catch (e) {
    // storage unavailable: the user simply lands on their home page
  }
}

export function peekReturnPath() {
  try {
    return sessionStorage.getItem(KEY);
  } catch (e) {
    return null;
  }
}

export function clearReturnPath() {
  try {
    sessionStorage.removeItem(KEY);
  } catch (e) {
    // ignore
  }
}
