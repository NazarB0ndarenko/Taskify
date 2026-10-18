/**
 * What the signed-in user may do inside one project, derived from their project role
 * (`PublicProjectDto.projectRole`: OWNER, MANAGER, USER, or null for non-members).
 * These mirror the backend checks (ProjectServiceImpl / TaskServiceImpl); the backend stays authoritative.
 * Project roles are unrelated to the application roles USER / MODERATOR / ADMIN.
 */
export const PROJECT_ROLES = {
  OWNER: "OWNER",
  MANAGER: "MANAGER",
  USER: "USER",
};

export function projectPermissions(projectRole) {
  const isOwner = projectRole === PROJECT_ROLES.OWNER;
  const isManager = projectRole === PROJECT_ROLES.MANAGER;
  const isMember = Boolean(projectRole);

  return {
    projectRole: projectRole || null,
    isOwner,
    isMember,
    // task board, labels: every member
    canViewTasks: isMember,
    // every member sees assignees and comments, and may comment
    canComment: isMember,
    // create, edit, change status, delete, assign members, delete anyone's comment: owner and manager
    canManageTasks: isOwner || isManager,
    // settings, delete project, invitations, applications, removing members: owner only
    canManageProject: isOwner,
    // the owner cannot leave (they can only delete the project)
    canLeave: isMember && !isOwner,
  };
}

/** Comment authors may delete their own comments; owners and managers may delete any comment. */
export function canDeleteComment(permissions, comment, currentUserEmail) {
  if (permissions.canManageTasks) return true;
  return Boolean(
    permissions.isMember &&
    comment?.userInfo?.email &&
    comment.userInfo.email === currentUserEmail,
  );
}
