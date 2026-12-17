package com.taskflow.rules;
public enum IssueStatus { TODO, IN_PROGRESS, IN_REVIEW, DONE;
    public boolean isOpen(){ return this!=DONE; }
    public static IssueStatus parse(String s){ return s==null?TODO:valueOf(s.trim().toUpperCase()); }
}
