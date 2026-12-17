package com.taskflow.rules;
import org.junit.jupiter.api.Test; import java.time.Instant; import java.time.temporal.ChronoUnit;
import static org.junit.jupiter.api.Assertions.*;
class RulesTest{
 @Test void rbacMatrix(){
   assertTrue(Permissions.canManageMembers(Role.ADMIN));
   assertFalse(Permissions.canManageMembers(Role.MANAGER));
   assertFalse(Permissions.canManageMembers(Role.MEMBER));
   assertTrue(Permissions.canInvite(Role.MANAGER)); assertFalse(Permissions.canInvite(Role.MEMBER));
   assertTrue(Permissions.canManageProjects(Role.MANAGER)); assertFalse(Permissions.canManageProjects(Role.MEMBER));
   assertTrue(Permissions.canCreateIssue(Role.MEMBER)); assertTrue(Permissions.canComment(Role.MEMBER));
   assertTrue(Permissions.canDeleteIssue(Role.MEMBER,true)); assertFalse(Permissions.canDeleteIssue(Role.MEMBER,false));
 }
 @Test void workflow(){
   assertTrue(IssueWorkflow.canTransition(IssueStatus.TODO,IssueStatus.IN_PROGRESS));
   assertFalse(IssueWorkflow.canTransition(IssueStatus.TODO,IssueStatus.IN_REVIEW));
   assertTrue(IssueWorkflow.canTransition(IssueStatus.DONE,IssueStatus.TODO));
 }
 @Test void scoringAndSla(){
   Instant now=Instant.now();
   assertEquals(24,PriorityScoring.slaHours(Priority.URGENT));
   assertTrue(PriorityScoring.isOverdue(IssueStatus.TODO,now.minus(1,ChronoUnit.HOURS),now));
   assertFalse(PriorityScoring.isOverdue(IssueStatus.DONE,now.minus(1,ChronoUnit.HOURS),now));
   assertTrue(PriorityScoring.score(Priority.URGENT,IssueStatus.TODO,now.minus(2,ChronoUnit.HOURS),now)
             >PriorityScoring.score(Priority.LOW,IssueStatus.TODO,now.plus(30,ChronoUnit.DAYS),now));
   assertEquals(0,PriorityScoring.score(Priority.URGENT,IssueStatus.DONE,now,now));
 }
 @Test void slugs(){
   assertEquals("acme-product",TenantSlug.slugify("Acme Product!"));
   assertTrue(TenantSlug.isValid("acme-product")); assertFalse(TenantSlug.isValid("-Bad Slug-"));
 }
}
