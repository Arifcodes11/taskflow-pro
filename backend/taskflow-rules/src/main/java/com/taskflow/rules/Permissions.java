package com.taskflow.rules;
/**
 * Role permission matrix — the single source of truth for RBAC.
 * ADMIN: everything. MANAGER: projects, invites, delete issues. MEMBER: create/edit issues, comment.
 */
public final class Permissions {
    private Permissions(){}
    public static boolean canManageWorkspace(Role r){ return r==Role.ADMIN; }
    public static boolean canManageMembers(Role r){ return r==Role.ADMIN; }
    public static boolean canInvite(Role r){ return r!=null && r.atLeast(Role.MANAGER); }
    public static boolean canManageProjects(Role r){ return r!=null && r.atLeast(Role.MANAGER); }
    public static boolean canDeleteIssue(Role r, boolean isReporter){ return isReporter || (r!=null && r.atLeast(Role.MANAGER)); }
    public static boolean canCreateIssue(Role r){ return r!=null; }
    public static boolean canEditIssue(Role r){ return r!=null; }
    public static boolean canComment(Role r){ return r!=null; }
    public static boolean canManageLabels(Role r){ return r!=null && r.atLeast(Role.MANAGER); }
}
