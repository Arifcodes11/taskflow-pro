package com.taskflow.rules;
import java.time.Instant; import java.time.temporal.ChronoUnit;
/** Priority score + SLA logic used to sort the board and flag overdue work. */
public final class PriorityScoring {
    private PriorityScoring(){}
    public static long slaHours(Priority p){
        switch(p){ case URGENT: return 24; case HIGH: return 72; case MEDIUM: return 168; default: return 336; }
    }
    public static boolean isOverdue(IssueStatus s, Instant due, Instant now){ return s!=null && s.isOpen() && due!=null && due.isBefore(now); }
    public static int score(Priority p, IssueStatus s, Instant due, Instant now){
        if(s==IssueStatus.DONE) return 0;
        int score=p.weight();
        if(due!=null){
            long hours=ChronoUnit.HOURS.between(now,due);
            if(hours<0) score+=50; else if(hours<=24) score+=30; else if(hours<=72) score+=15;
        }
        if(s==IssueStatus.IN_REVIEW) score+=5;
        return score;
    }
}
