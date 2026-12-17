package com.taskflow.rules;
import java.util.EnumMap; import java.util.EnumSet; import java.util.Map; import java.util.Set;
/** Allowed issue status transitions. Any open status may move forward/back one stage; DONE can reopen. */
public final class IssueWorkflow {
    private static final Map<IssueStatus,Set<IssueStatus>> ALLOWED=new EnumMap<IssueStatus,Set<IssueStatus>>(IssueStatus.class);
    static{
        ALLOWED.put(IssueStatus.TODO, EnumSet.of(IssueStatus.TODO,IssueStatus.IN_PROGRESS,IssueStatus.DONE));
        ALLOWED.put(IssueStatus.IN_PROGRESS, EnumSet.of(IssueStatus.TODO,IssueStatus.IN_PROGRESS,IssueStatus.IN_REVIEW,IssueStatus.DONE));
        ALLOWED.put(IssueStatus.IN_REVIEW, EnumSet.of(IssueStatus.IN_PROGRESS,IssueStatus.IN_REVIEW,IssueStatus.DONE));
        ALLOWED.put(IssueStatus.DONE, EnumSet.of(IssueStatus.DONE,IssueStatus.TODO,IssueStatus.IN_PROGRESS));
    }
    private IssueWorkflow(){}
    public static boolean canTransition(IssueStatus from, IssueStatus to){ return from==null||to==null||ALLOWED.get(from).contains(to); }
}
