export const ROLES = {
  USER: "USER",
  MODERATOR: "MODERATOR",
  ADMIN: "ADMIN",
};

/** Where each role starts: staff accounts cannot use the regular project pages. */
export function homePathFor(user) {
  if (user?.role === ROLES.ADMIN) return "/admin";
  if (user?.role === ROLES.MODERATOR) return "/moderation";
  return "/projects-all";
}
