import type {
  ActivityItem, AppNotification, Dashboard, InviteResult, Issue, IssueDetail,
  IssuePage, Label, Member, Priority, Project, Role, Status, User, Workspace,
} from './types';

/**
 * Fully interactive local demo. Same shapes as the real API, persisted in
 * localStorage, so the public demo works even when the free backend is asleep.
 */

export interface DemoIssue extends IssueDetail {}
interface DemoDb {
  user: User;
  workspaces: Workspace[];
  members: Record<number, Member[]>;
  projects: Record<number, Project[]>;
  labels: Record<number, Label[]>;
  issues: Record<number, DemoIssue[]>;
  activity: Record<number, ActivityItem[]>;
  notifications: AppNotification[];
  nextId: number;
}

const KEY = 'taskflow_demo_db_v1';
const DAY = 86400000;
const iso = (offsetDays: number) => new Date(Date.now() + offsetDays * DAY).toISOString();
const dateOnly = (offsetDays: number) => iso(offsetDays).slice(0, 10);

function seed(): DemoDb {
  const user: User = { id: 1, name: 'Arif Demo', email: 'admin@taskflow.app' };
  const members1: Member[] = [
    { userId: 1, name: 'Arif Demo', email: 'admin@taskflow.app', role: 'ADMIN', joinedAt: iso(-90) },
    { userId: 2, name: 'Priya Nair', email: 'manager@taskflow.app', role: 'MANAGER', joinedAt: iso(-80) },
    { userId: 3, name: 'Rohan Mehta', email: 'member@taskflow.app', role: 'MEMBER', joinedAt: iso(-70) },
    { userId: 4, name: 'Sana Khan', email: 'sana@taskflow.app', role: 'MEMBER', joinedAt: iso(-40) },
    { userId: 5, name: 'Dev Patel', email: 'dev@taskflow.app', role: 'MEMBER', joinedAt: iso(-20) },
  ];
  const labels1: Label[] = [
    { id: 1, name: 'bug', color: '#ff5470' },
    { id: 2, name: 'feature', color: '#7c5cff' },
    { id: 3, name: 'design', color: '#f472b6' },
    { id: 4, name: 'backend', color: '#00b8a9' },
    { id: 5, name: 'urgent-fix', color: '#ffb020' },
  ];
  const projects1: Project[] = [
    { id: 1, name: 'Mobile App', key: 'MOB', description: 'Customer app for Android and iOS', color: '#7c5cff', createdAt: iso(-60) },
    { id: 2, name: 'Payments', key: 'PAY', description: 'Checkout, UPI and refunds', color: '#00b8a9', createdAt: iso(-55) },
    { id: 3, name: 'Growth', key: 'GRO', description: 'Onboarding, referrals and campaigns', color: '#ff7a59', createdAt: iso(-30) },
  ];
  let aid = 1;
  const audit = (action: string, detail: string, actorName: string, days: number) =>
    ({ id: aid++, action, detail, actorName, createdAt: iso(days) });
  const mk = (
    id: number, project: Project, title: string, status: Status, priority: Priority,
    assignee: Member | null, due: number | null, labelIds: number[], description: string,
    comments: [string, string, number][] = [],
  ): DemoIssue => ({
    id, projectId: project.id, projectKey: project.key, projectName: project.name,
    title, description, status, priority,
    assigneeId: assignee?.userId ?? null, assigneeName: assignee?.name ?? null,
    reporterId: 2, reporterName: 'Priya Nair',
    dueDate: due === null ? null : dateOnly(due),
    labelIds, labels: labels1.filter((l) => labelIds.includes(l.id)),
    commentCount: comments.length, version: 1,
    createdAt: iso(-12 + id), updatedAt: iso(-1),
    comments: comments.map(([body, authorName, d], i) => ({ id: id * 100 + i, body, authorName, createdAt: iso(d) })),
    attachments: id === 2
      ? [{ id: 201, fileName: 'checkout-wireframe.pdf', contentType: 'application/pdf', size: 184320, uploadedByName: 'Sana Khan', createdAt: iso(-2) }]
      : [],
    audit: [
      audit('CREATED', `Created in ${project.name}`, 'Priya Nair', -6),
      audit('STATUS_CHANGED', `Moved to ${status.replace('_', ' ').toLowerCase()}`, assignee?.name ?? 'Priya Nair', -1),
    ],
  });
  const [arif, priya, rohan, sana, dev] = members1;
  const issues1: DemoIssue[] = [
    mk(1, projects1[0], 'Login screen freezes on slow networks', 'IN_PROGRESS', 'HIGH', rohan, 2, [1, 4],
      'On 3G the login spinner never stops. Add a timeout, a retry button and a clear message in plain words.',
      [['Reproduced on a throttled connection — the token call has no timeout.', 'Rohan Mehta', -2], ['Please keep the message simple: “Connection is slow, try again.”', 'Priya Nair', -1]]),
    mk(2, projects1[1], 'One-tap UPI checkout', 'IN_REVIEW', 'URGENT', sana, 1, [2, 5],
      'Let returning customers pay with one tap. Show the amount clearly before they confirm.'),
    mk(3, projects1[0], 'Push notifications for order updates', 'TODO', 'MEDIUM', dev, 6, [2],
      'Notify customers when their order is packed, shipped and delivered.'),
    mk(4, projects1[2], 'Referral invite flow', 'TODO', 'MEDIUM', sana, 9, [2, 3],
      'Share a personal invite link, track who joined, reward both sides.'),
    mk(5, projects1[1], 'Refund status page', 'DONE', 'HIGH', arif, -3, [2, 4],
      'Customers can see exactly where their refund is, step by step.',
      [['Shipped. Support tickets about refunds dropped this week.', 'Arif Demo', -3]]),
    mk(6, projects1[0], 'Dark mode for the whole app', 'IN_PROGRESS', 'LOW', sana, 12, [3],
      'Follow the phone theme, with a manual toggle in settings.'),
    mk(7, projects1[2], 'Welcome checklist for new users', 'DONE', 'MEDIUM', priya, -5, [2, 3],
      'Three friendly steps that help new users finish setup.'),
    mk(8, projects1[1], 'Payment retry when bank is down', 'TODO', 'HIGH', rohan, -1, [1, 4],
      'If the bank times out, retry once automatically and never charge twice. Idempotency key required.'),
    mk(9, projects1[0], 'Search feels slow with many items', 'IN_REVIEW', 'MEDIUM', dev, 3, [1, 4],
      'Add an index and cache popular searches in Redis.'),
    mk(10, projects1[2], 'Festival offer banner', 'TODO', 'LOW', null, 15, [3],
      'A bright banner on the home screen for the festival sale.'),
    mk(11, projects1[1], 'Invoice PDF download', 'DONE', 'LOW', dev, -8, [2],
      'One-click GST invoice from the orders page.'),
    mk(12, projects1[0], 'Crash on opening old notifications', 'IN_PROGRESS', 'URGENT', arif, 0, [1, 5],
      'Tapping a notification older than 30 days crashes the app. Guard the deep link.'),
  ];
  const activity1: ActivityItem[] = [
    { id: 1, action: 'STATUS_CHANGED', detail: '“One-tap UPI checkout” moved to In review', actorName: 'Sana Khan', createdAt: iso(-0.1) },
    { id: 2, action: 'COMMENTED', detail: 'commented on “Login screen freezes on slow networks”', actorName: 'Priya Nair', createdAt: iso(-0.4) },
    { id: 3, action: 'CREATED', detail: 'created “Crash on opening old notifications”', actorName: 'Priya Nair', createdAt: iso(-1) },
    { id: 4, action: 'MEMBER_INVITED', detail: 'invited dev@taskflow.app as Member', actorName: 'Arif Demo', createdAt: iso(-2) },
    { id: 5, action: 'STATUS_CHANGED', detail: '“Refund status page” moved to Done', actorName: 'Arif Demo', createdAt: iso(-3) },
  ];

  const members2: Member[] = [
    { userId: 6, name: 'Maya Iyer', email: 'maya@novastudio.app', role: 'ADMIN', joinedAt: iso(-50) },
    { userId: 1, name: 'Arif Demo', email: 'admin@taskflow.app', role: 'MEMBER', joinedAt: iso(-25) },
    { userId: 7, name: 'Kabir Shah', email: 'kabir@novastudio.app', role: 'MANAGER', joinedAt: iso(-45) },
  ];
  const labels2: Label[] = [
    { id: 11, name: 'client', color: '#38bdf8' },
    { id: 12, name: 'branding', color: '#f472b6' },
  ];
  const projects2: Project[] = [
    { id: 11, name: 'Brand Refresh', key: 'BRD', description: 'New logo and colours for a client', color: '#f472b6', createdAt: iso(-20) },
    { id: 12, name: 'Website Redesign', key: 'WEB', description: 'Marketing site, phase 2', color: '#38bdf8', createdAt: iso(-15) },
  ];
  const issues2: DemoIssue[] = [
    { ...mk(21, projects2[0], 'Final logo options for client review', 'IN_REVIEW', 'HIGH', members2[0], 2, [], 'Three directions, one recommendation.'), labels: [labels2[1]], labelIds: [12] },
    { ...mk(22, projects2[1], 'Homepage hero copy', 'TODO', 'MEDIUM', members2[1], 5, [], 'Short, clear headline. No jargon.'), labels: [labels2[0]], labelIds: [11] },
    { ...mk(23, projects2[1], 'Pricing page layout', 'DONE', 'MEDIUM', members2[2], -2, [], 'Three plans, monthly/yearly toggle.'), labels: [], labelIds: [] },
  ];

  return {
    user,
    workspaces: [
      { id: 1, name: 'Acme Product', slug: 'acme-product', role: 'ADMIN', memberCount: 5, projectCount: 3, createdAt: iso(-90) },
      { id: 2, name: 'Nova Studio', slug: 'nova-studio', role: 'MEMBER', memberCount: 3, projectCount: 2, createdAt: iso(-50) },
    ],
    members: { 1: members1, 2: members2 },
    projects: { 1: projects1, 2: projects2 },
    labels: { 1: labels1, 2: labels2 },
    issues: { 1: issues1, 2: issues2 },
    activity: { 1: activity1, 2: [
      { id: 21, action: 'STATUS_CHANGED', detail: '“Final logo options” moved to In review', actorName: 'Maya Iyer', createdAt: iso(-0.5) },
    ] },
    notifications: [
      { id: 1, title: 'You were assigned an issue', body: '“Crash on opening old notifications” is due today.', read: false, createdAt: iso(-0.2) },
      { id: 2, title: 'New comment', body: 'Priya Nair commented on “Login screen freezes on slow networks”.', read: false, createdAt: iso(-0.4) },
      { id: 3, title: 'Workspace invite accepted', body: 'Dev Patel joined Acme Product.', read: true, createdAt: iso(-2) },
    ],
    nextId: 1000,
  };
}

function load(): DemoDb {
  try {
    const raw = localStorage.getItem(KEY);
    if (raw) return JSON.parse(raw) as DemoDb;
  } catch { /* reseed */ }
  const db = seed();
  save(db);
  return db;
}
function save(db: DemoDb) {
  try { localStorage.setItem(KEY, JSON.stringify(db)); } catch { /* storage full: keep in-memory only */ }
}
export function resetDemo() { localStorage.removeItem(KEY); }

function log(db: DemoDb, wid: number, action: string, detail: string) {
  db.activity[wid] = [
    { id: db.nextId++, action, detail, actorName: db.user.name, createdAt: new Date().toISOString() },
    ...(db.activity[wid] ?? []),
  ];
}
function refreshCounts(db: DemoDb) {
  db.workspaces.forEach((w) => {
    w.memberCount = db.members[w.id]?.length ?? 0;
    w.projectCount = db.projects[w.id]?.length ?? 0;
  });
  Object.values(db.projects).flat().forEach((p) => {
    const all = Object.values(db.issues).flat().filter((i) => i.projectId === p.id);
    p.issueCount = all.length;
    p.openIssueCount = all.filter((i) => i.status !== 'DONE').length;
  });
}

const strip = (i: DemoIssue): Issue => {
  const { comments: _c, attachments: _a, audit: _au, ...rest } = i;
  return { ...rest, commentCount: i.comments.length };
};

export const demo = {
  user(): User { return load().user; },
  workspaces(): Workspace[] { const db = load(); refreshCounts(db); return db.workspaces; },
  createWorkspace(name: string): Workspace {
    const db = load();
    const id = db.nextId++;
    const ws: Workspace = {
      id, name, slug: name.toLowerCase().replace(/[^a-z0-9]+/g, '-'),
      role: 'ADMIN', memberCount: 1, projectCount: 0, createdAt: new Date().toISOString(),
    };
    db.workspaces.push(ws);
    db.members[id] = [{ userId: db.user.id, name: db.user.name, email: db.user.email, role: 'ADMIN', joinedAt: ws.createdAt }];
    db.projects[id] = []; db.issues[id] = []; db.activity[id] = [];
    db.labels[id] = [
      { id: db.nextId++, name: 'bug', color: '#ff5470' },
      { id: db.nextId++, name: 'feature', color: '#7c5cff' },
    ];
    log(db, id, 'WORKSPACE_CREATED', `created workspace “${name}”`);
    save(db);
    return ws;
  },
  members(wid: number): Member[] { return load().members[wid] ?? []; },
  invite(wid: number, email: string, role: Role): InviteResult {
    const db = load();
    log(db, wid, 'MEMBER_INVITED', `invited ${email} as ${role.toLowerCase()}`);
    save(db);
    return {
      id: db.nextId, email, role, status: 'PENDING',
      token: `demo-${Math.random().toString(36).slice(2, 10)}`,
      expiresAt: iso(7),
    };
  },
  changeRole(wid: number, userId: number, role: Role) {
    const db = load();
    const m = db.members[wid]?.find((x) => x.userId === userId);
    if (m) { m.role = role; log(db, wid, 'ROLE_CHANGED', `changed ${m.name}'s role to ${role.toLowerCase()}`); }
    save(db);
  },
  removeMember(wid: number, userId: number) {
    const db = load();
    const m = db.members[wid]?.find((x) => x.userId === userId);
    db.members[wid] = (db.members[wid] ?? []).filter((x) => x.userId !== userId);
    if (m) log(db, wid, 'MEMBER_REMOVED', `removed ${m.name} from the workspace`);
    save(db);
  },
  labels(wid: number): Label[] { return load().labels[wid] ?? []; },
  createLabel(wid: number, name: string, color: string): Label {
    const db = load();
    const label = { id: db.nextId++, name, color };
    db.labels[wid] = [...(db.labels[wid] ?? []), label];
    save(db);
    return label;
  },
  projects(wid: number): Project[] { const db = load(); refreshCounts(db); return db.projects[wid] ?? []; },
  createProject(wid: number, body: Partial<Project>): Project {
    const db = load();
    const p: Project = {
      id: db.nextId++, name: body.name ?? 'Untitled', key: (body.key ?? 'PRJ').toUpperCase(),
      description: body.description ?? '', color: body.color ?? '#7c5cff',
      issueCount: 0, openIssueCount: 0, createdAt: new Date().toISOString(),
    };
    db.projects[wid] = [...(db.projects[wid] ?? []), p];
    log(db, wid, 'PROJECT_CREATED', `created project “${p.name}”`);
    save(db);
    return p;
  },
  updateProject(wid: number, pid: number, body: Partial<Project>) {
    const db = load();
    const p = db.projects[wid]?.find((x) => x.id === pid);
    if (p) Object.assign(p, body, { key: (body.key ?? p.key).toUpperCase() });
    save(db);
  },
  deleteProject(wid: number, pid: number) {
    const db = load();
    db.projects[wid] = (db.projects[wid] ?? []).filter((x) => x.id !== pid);
    db.issues[wid] = (db.issues[wid] ?? []).filter((x) => x.projectId !== pid);
    save(db);
  },
  allIssues(wid: number): Issue[] { return (load().issues[wid] ?? []).map(strip); },
  issuesPage(wid: number, f: { q?: string; status?: string; priority?: string; projectId?: number; assigneeId?: number; page: number; size: number }): IssuePage {
    let list = demo.allIssues(wid);
    if (f.q) { const q = f.q.toLowerCase(); list = list.filter((i) => i.title.toLowerCase().includes(q) || (i.description ?? '').toLowerCase().includes(q)); }
    if (f.status) list = list.filter((i) => i.status === f.status);
    if (f.priority) list = list.filter((i) => i.priority === f.priority);
    if (f.projectId) list = list.filter((i) => i.projectId === f.projectId);
    if (f.assigneeId) list = list.filter((i) => i.assigneeId === f.assigneeId);
    const total = list.length;
    const start = f.page * f.size;
    return {
      content: list.slice(start, start + f.size), totalElements: total,
      totalPages: Math.max(1, Math.ceil(total / f.size)), number: f.page, size: f.size,
    };
  },
  issue(wid: number, id: number): IssueDetail | null {
    return load().issues[wid]?.find((x) => x.id === id) ?? null;
  },
  createIssue(wid: number, body: Partial<Issue>): Issue {
    const db = load();
    const project = db.projects[wid]?.find((p) => p.id === body.projectId);
    const assignee = db.members[wid]?.find((m) => m.userId === body.assigneeId);
    const issue: DemoIssue = {
      id: db.nextId++, projectId: body.projectId ?? 0,
      projectKey: project?.key, projectName: project?.name,
      title: body.title ?? 'Untitled issue', description: body.description ?? '',
      status: body.status ?? 'TODO', priority: body.priority ?? 'MEDIUM',
      assigneeId: body.assigneeId ?? null, assigneeName: assignee?.name ?? null,
      reporterId: db.user.id, reporterName: db.user.name,
      dueDate: body.dueDate ?? null,
      labelIds: body.labelIds ?? [],
      labels: (db.labels[wid] ?? []).filter((l) => (body.labelIds ?? []).includes(l.id)),
      commentCount: 0, version: 1,
      createdAt: new Date().toISOString(), updatedAt: new Date().toISOString(),
      comments: [], attachments: [],
      audit: [{ id: db.nextId++, action: 'CREATED', detail: `Created in ${project?.name ?? 'project'}`, actorName: db.user.name, createdAt: new Date().toISOString() }],
    };
    db.issues[wid] = [issue, ...(db.issues[wid] ?? [])];
    log(db, wid, 'CREATED', `created “${issue.title}”`);
    save(db);
    return strip(issue);
  },
  updateIssue(wid: number, id: number, body: Partial<Issue>) {
    const db = load();
    const issue = db.issues[wid]?.find((x) => x.id === id);
    if (!issue) return;
    const before = issue.status;
    Object.assign(issue, body);
    const project = db.projects[wid]?.find((p) => p.id === issue.projectId);
    issue.projectKey = project?.key; issue.projectName = project?.name;
    issue.assigneeName = db.members[wid]?.find((m) => m.userId === issue.assigneeId)?.name ?? null;
    issue.labels = (db.labels[wid] ?? []).filter((l) => (issue.labelIds ?? []).includes(l.id));
    issue.version = (issue.version ?? 1) + 1;
    issue.updatedAt = new Date().toISOString();
    issue.audit = [{
      id: db.nextId++, action: before !== issue.status ? 'STATUS_CHANGED' : 'UPDATED',
      detail: before !== issue.status
        ? `Moved from ${before.replace('_', ' ').toLowerCase()} to ${issue.status.replace('_', ' ').toLowerCase()}`
        : 'Updated issue details',
      actorName: db.user.name, createdAt: new Date().toISOString(),
    }, ...issue.audit];
    log(db, wid, before !== issue.status ? 'STATUS_CHANGED' : 'UPDATED', `updated “${issue.title}”`);
    save(db);
  },
  deleteIssue(wid: number, id: number) {
    const db = load();
    const issue = db.issues[wid]?.find((x) => x.id === id);
    db.issues[wid] = (db.issues[wid] ?? []).filter((x) => x.id !== id);
    if (issue) log(db, wid, 'DELETED', `deleted “${issue.title}”`);
    save(db);
  },
  addComment(wid: number, id: number, body: string) {
    const db = load();
    const issue = db.issues[wid]?.find((x) => x.id === id);
    if (!issue) return;
    issue.comments = [...issue.comments, {
      id: db.nextId++, body, authorId: db.user.id, authorName: db.user.name,
      createdAt: new Date().toISOString(),
    }];
    issue.audit = [{ id: db.nextId++, action: 'COMMENTED', detail: 'Added a comment', actorName: db.user.name, createdAt: new Date().toISOString() }, ...issue.audit];
    log(db, wid, 'COMMENTED', `commented on “${issue.title}”`);
    save(db);
  },
  addAttachment(wid: number, id: number, file: File, dataUrl?: string) {
    const db = load();
    const issue = db.issues[wid]?.find((x) => x.id === id);
    if (!issue) return;
    issue.attachments = [...issue.attachments, {
      id: db.nextId++, fileName: file.name, contentType: file.type, size: file.size,
      uploadedByName: db.user.name, createdAt: new Date().toISOString(), dataUrl,
    }];
    issue.audit = [{ id: db.nextId++, action: 'ATTACHMENT_ADDED', detail: `Attached ${file.name}`, actorName: db.user.name, createdAt: new Date().toISOString() }, ...issue.audit];
    save(db);
  },
  dashboard(wid: number): Dashboard {
    const db = load();
    const issues = db.issues[wid] ?? [];
    const byStatus: Record<string, number> = {};
    const byPriority: Record<string, number> = {};
    issues.forEach((i) => {
      byStatus[i.status] = (byStatus[i.status] ?? 0) + 1;
      byPriority[i.priority] = (byPriority[i.priority] ?? 0) + 1;
    });
    return {
      totalProjects: db.projects[wid]?.length ?? 0,
      totalIssues: issues.length,
      openIssues: issues.filter((i) => i.status !== 'DONE').length,
      doneIssues: issues.filter((i) => i.status === 'DONE').length,
      overdueIssues: issues.filter((i) => i.dueDate && i.status !== 'DONE' && new Date(`${i.dueDate}T23:59:59`).getTime() < Date.now()).length,
      byStatus, byPriority,
      recentActivity: (db.activity[wid] ?? []).slice(0, 8),
    };
  },
  activity(wid: number): ActivityItem[] { return load().activity[wid] ?? []; },
  notifications(): AppNotification[] { return load().notifications; },
  markNotificationRead(id: number) {
    const db = load();
    const n = db.notifications.find((x) => x.id === id);
    if (n) n.read = true;
    save(db);
  },
};
