package com.taskflow.rules;
/** Workspace role. Ordinal order is privilege order: MEMBER &lt; MANAGER &lt; ADMIN. */
public enum Role { MEMBER, MANAGER, ADMIN;
    public boolean atLeast(Role other){ return ordinal()>=other.ordinal(); }
    public static Role parse(String s){ return s==null?MEMBER:valueOf(s.trim().toUpperCase()); }
}
