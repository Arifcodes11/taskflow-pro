package com.taskflow.config;
import com.taskflow.model.*; import com.taskflow.repository.*; import com.taskflow.rules.*;
import org.slf4j.*; import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner; import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component; import org.springframework.transaction.annotation.Transactional;
import java.time.Instant; import java.time.temporal.ChronoUnit; import java.util.*;
/** Idempotent demo seed: two tenants so isolation is visible the moment you log in. */
@Component
public class DataSeeder implements CommandLineRunner{
 private static final Logger log=LoggerFactory.getLogger(DataSeeder.class);
 private final UserRepository users; private final WorkspaceRepository workspaces;
 private final MembershipRepository memberships; private final ProjectRepository projects;
 private final LabelRepository labels; private final IssueRepository issues;
 private final CommentRepository comments; private final AuditLogRepository audit;
 private final PasswordEncoder encoder; private final boolean seed;
 public DataSeeder(UserRepository u,WorkspaceRepository w,MembershipRepository m,ProjectRepository p,
   LabelRepository l,IssueRepository i,CommentRepository c,AuditLogRepository a,PasswordEncoder e,
   @Value("${taskflow.seed-demo:true}") boolean seed){
   users=u;workspaces=w;memberships=m;projects=p;labels=l;issues=i;comments=c;audit=a;encoder=e;this.seed=seed; }
 @Override @Transactional public void run(String... args){
   if(!seed || users.existsByEmailIgnoreCase("admin@taskflow.app")) return;
   String pw=encoder.encode("Demo@123");
   User admin=users.save(new User("Aisha Admin","admin@taskflow.app",pw));
   User manager=users.save(new User("Rohan Manager","manager@taskflow.app",pw));
   User member=users.save(new User("Meera Member","member@taskflow.app",pw));
   User outsider=users.save(new User("Oliver Outsider","outsider@taskflow.app",pw));

   Workspace acme=workspaces.save(new Workspace("Acme Product","acme-product"));
   memberships.save(new Membership(acme,admin,Role.ADMIN));
   memberships.save(new Membership(acme,manager,Role.MANAGER));
   memberships.save(new Membership(acme,member,Role.MEMBER));

   Workspace globex=workspaces.save(new Workspace("Globex","globex"));
   memberships.save(new Membership(globex,outsider,Role.ADMIN));

   Map<String,Label> lab=new HashMap<>();
   for(String[] l:new String[][]{{"bug","#ef4444"},{"feature","#22c55e"},{"design","#ec4899"},{"backend","#6366f1"},{"urgent","#f97316"}})
     lab.put(l[0],labels.save(new Label(acme,l[0],l[1])));
   labels.save(new Label(globex,"bug","#ef4444"));

   Project web=projects.save(new Project(acme,"Web Platform","WEB","Customer-facing web app and marketing site","#6366f1"));
   Project api=projects.save(new Project(acme,"Core API","API","Spring Boot services, auth and integrations","#0ea5e9"));
   Project mobile=projects.save(new Project(acme,"Mobile App","MOB","Android and iOS companion app","#f59e0b"));
   Project globexProject=projects.save(new Project(globex,"Globex Internal","GLX","Globex-only project (tenant isolation demo)","#64748b"));

   Instant now=Instant.now();
   Object[][] seedIssues={
     {web,"Redesign onboarding flow","Three-step onboarding with progress indicator and empty states.",IssueStatus.IN_PROGRESS,Priority.HIGH,member,3,new String[]{"design","feature"}},
     {web,"Fix checkout button overlap on mobile","CTA overlaps the price summary below 380px width.",IssueStatus.TODO,Priority.URGENT,member,-1,new String[]{"bug","urgent"}},
     {web,"Add dark mode toggle","Persist preference per user, respect OS setting by default.",IssueStatus.IN_REVIEW,Priority.MEDIUM,manager,5,new String[]{"feature","design"}},
     {web,"Landing page performance budget","Keep LCP under 2.5s on mid-range Android.",IssueStatus.TODO,Priority.MEDIUM,null,10,new String[]{"feature"}},
     {api,"Refresh-token rotation with reuse detection","Rotate on every use; revoked-token reuse kills all sessions.",IssueStatus.DONE,Priority.HIGH,admin,-2,new String[]{"backend"}},
     {api,"Redis cache for dashboard stats","Cache per workspace, evict on issue writes.",IssueStatus.IN_PROGRESS,Priority.HIGH,manager,2,new String[]{"backend"}},
     {api,"Rate limit login endpoint","Token bucket per IP + per account, 429 with Retry-After.",IssueStatus.TODO,Priority.HIGH,null,6,new String[]{"backend","urgent"}},
     {api,"WebSocket live board updates","Broadcast issue changes to workspace members only.",IssueStatus.IN_REVIEW,Priority.MEDIUM,member,4,new String[]{"backend","feature"}},
     {api,"Audit log export to CSV","Admins can export the workspace audit trail.",IssueStatus.TODO,Priority.LOW,null,14,new String[]{"feature"}},
     {mobile,"Push notifications for assignments","FCM + APNs, deep link to the issue.",IssueStatus.TODO,Priority.MEDIUM,member,7,new String[]{"feature"}},
     {mobile,"Crash on Android 12 cold start","NPE in splash activity when cache is empty.",IssueStatus.IN_PROGRESS,Priority.URGENT,member,1,new String[]{"bug","urgent"}},
     {mobile,"Offline issue drafts","Queue mutations locally and sync on reconnect.",IssueStatus.DONE,Priority.MEDIUM,manager,-5,new String[]{"feature"}},
   };
   List<Issue> created=new ArrayList<>();
   for(Object[] s:seedIssues){
     Issue i=new Issue(acme,(Project)s[0],(String)s[1],admin);
     i.setDescription((String)s[2]); i.setStatus((IssueStatus)s[3]); i.setPriority((Priority)s[4]);
     i.setAssignee((User)s[5]); i.setDueDate(now.plus((Integer)s[6],ChronoUnit.DAYS));
     Set<Label> ls=new HashSet<>(); for(String name:(String[])s[7]) ls.add(lab.get(name));
     i.setLabels(ls); created.add(issues.save(i));
     audit.save(new AuditLog(acme,i,admin,"ISSUE_CREATED","Created \""+i.getTitle()+"\""));
   }
   comments.save(new Comment(created.get(0),manager,"Figma link is in the project doc — step 2 needs the new illustration."));
   comments.save(new Comment(created.get(0),member,"On it. Wiring the progress indicator today."));
   comments.save(new Comment(created.get(5),admin,"Upstash free tier should be plenty; key by workspace id."));
   comments.save(new Comment(created.get(10),manager,"Reproduced on Pixel 6 / Android 12. Stack trace attached in chat."));

   Issue secret=new Issue(globex,globexProject,"Globex confidential roadmap",outsider);
   secret.setDescription("Only Globex members can ever see this — tenant isolation demo.");
   secret.setPriority(Priority.HIGH); secret.setAssignee(outsider); secret.setDueDate(now.plus(9,ChronoUnit.DAYS));
   issues.save(secret);
   audit.save(new AuditLog(globex,secret,outsider,"ISSUE_CREATED","Created \""+secret.getTitle()+"\""));
   audit.save(new AuditLog(acme,null,admin,"WORKSPACE_CREATED","Created workspace Acme Product"));
   log.info("Seeded TaskFlow Pro demo data (admin/manager/member/outsider @taskflow.app, password Demo@123)");
 }
}
