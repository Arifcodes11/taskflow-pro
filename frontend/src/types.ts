export type Role = 'ADMIN' | 'MANAGER' | 'MEMBER';
export type Status = 'TODO' | 'IN_PROGRESS' | 'IN_REVIEW' | 'DONE';
export type Priority = 'LOW' | 'MEDIUM' | 'HIGH' | 'URGENT';

export interface User { id: number; name: string; email: string; }

export interface Workspace {
  id: number; name: string; slug?: string; role: Role;
  memberCount?: number; projectCount?: number; createdAt?: string;
}

export interface Member { userId: number; name: string; email: string; role: Role; joinedAt?: string; }

export interface Label { id: number; name: string; color: string; }

export interface Project {
  id: number; name: string; key: string; description?: string; color: string;
  issueCount?: number; openIssueCount?: number; createdAt?: string;
}

export interface Issue {
  id: number; projectId: number; projectKey?: string; projectName?: string;
  title: string; description?: string; status: Status; priority: Priority;
  assigneeId?: number | null; assigneeName?: string | null;
  reporterId?: number; reporterName?: string;
  dueDate?: string | null; labelIds?: number[]; labels?: Label[];
  commentCount?: number; version?: number; createdAt?: string; updatedAt?: string;
}

export interface IssueComment {
  id: number; body: string; authorId?: number; authorName?: string; createdAt?: string;
}

export interface Attachment {
  id: number; fileName: string; contentType?: string; size?: number;
  uploadedByName?: string; createdAt?: string; dataUrl?: string;
}

export interface AuditEntry {
  id: number; action: string; detail?: string; actorName?: string; createdAt?: string;
}

export interface IssueDetail extends Issue {
  comments: IssueComment[]; attachments: Attachment[]; audit: AuditEntry[];
}

export interface ActivityItem {
  id: number; action: string; detail?: string; actorName?: string; createdAt?: string;
}

export interface Dashboard {
  totalProjects: number; totalIssues: number; openIssues: number;
  doneIssues: number; overdueIssues: number;
  byStatus: Record<string, number>; byPriority: Record<string, number>;
  recentActivity: ActivityItem[];
}

export interface AppNotification {
  id: number; title: string; body?: string; read: boolean; createdAt?: string;
}

export interface InviteResult {
  id: number; email: string; role: Role; token?: string; status: string; expiresAt?: string;
}

export interface IssuePage {
  content: Issue[]; totalElements: number; totalPages: number; number: number; size: number;
}

export const STATUSES: { value: Status; label: string; color: string }[] = [
  { value: 'TODO', label: 'To do', color: '#8b93b8' },
  { value: 'IN_PROGRESS', label: 'In progress', color: '#7c5cff' },
  { value: 'IN_REVIEW', label: 'In review', color: '#ffb020' },
  { value: 'DONE', label: 'Done', color: '#00c48c' },
];

export const PRIORITIES: { value: Priority; label: string; color: string }[] = [
  { value: 'LOW', label: 'Low', color: '#38bdf8' },
  { value: 'MEDIUM', label: 'Medium', color: '#00d4c5' },
  { value: 'HIGH', label: 'High', color: '#ffb020' },
  { value: 'URGENT', label: 'Urgent', color: '#ff5470' },
];

export const statusMeta = (s: Status) => STATUSES.find((x) => x.value === s) ?? STATUSES[0];
export const priorityMeta = (p: Priority) => PRIORITIES.find((x) => x.value === p) ?? PRIORITIES[1];

export function initials(name?: string | null): string {
  if (!name) return '?';
  return name.trim().split(/\s+/).slice(0, 2).map((w) => w[0]?.toUpperCase()).join('') || '?';
}

const AVATAR_COLORS = ['#7c5cff', '#00b8a9', '#ff7a59', '#38bdf8', '#f472b6', '#ffb020', '#34d399', '#818cf8'];
export function avatarColor(name?: string | null): string {
  if (!name) return '#8b93b8';
  let h = 0;
  for (let i = 0; i < name.length; i++) h = (h * 31 + name.charCodeAt(i)) >>> 0;
  return AVATAR_COLORS[h % AVATAR_COLORS.length];
}

export function fmtDate(iso?: string | null): string {
  if (!iso) return '—';
  const d = new Date(iso.length <= 10 ? `${iso}T00:00:00` : iso);
  if (Number.isNaN(d.getTime())) return iso;
  return d.toLocaleDateString(undefined, { day: 'numeric', month: 'short', year: 'numeric' });
}

export function timeAgo(iso?: string | null): string {
  if (!iso) return '';
  const t = new Date(iso).getTime();
  if (Number.isNaN(t)) return '';
  const s = Math.max(0, Math.floor((Date.now() - t) / 1000));
  if (s < 60) return 'just now';
  if (s < 3600) return `${Math.floor(s / 60)}m ago`;
  if (s < 86400) return `${Math.floor(s / 3600)}h ago`;
  if (s < 86400 * 30) return `${Math.floor(s / 86400)}d ago`;
  return fmtDate(iso);
}

export function isOverdue(issue: Issue): boolean {
  if (!issue.dueDate || issue.status === 'DONE') return false;
  const d = new Date(`${issue.dueDate.slice(0, 10)}T23:59:59`);
  return d.getTime() < Date.now();
}

export function fmtBytes(n?: number): string {
  if (!n && n !== 0) return '';
  if (n < 1024) return `${n} B`;
  if (n < 1024 * 1024) return `${(n / 1024).toFixed(1)} KB`;
  return `${(n / (1024 * 1024)).toFixed(1)} MB`;
}
