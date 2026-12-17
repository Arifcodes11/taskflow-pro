import type {
  AppNotification, Dashboard, InviteResult, Issue, IssueDetail, IssuePage,
  Label, Member, Project, Role, User, Workspace, ActivityItem,
} from './types';

export const API_URL = (import.meta.env.VITE_API_URL as string | undefined)?.replace(/\/$/, '')
  || 'http://localhost:8080';

const ACCESS_KEY = 'taskflow_access_token';
const REFRESH_KEY = 'taskflow_refresh_token';
const USER_KEY = 'taskflow_user';

export class ApiError extends Error {
  status: number;
  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

/** Thrown when the server cannot be reached at all (offline / asleep backend). */
export class NetworkError extends Error {}

export function storedSession(): { user: User } | null {
  try {
    const raw = localStorage.getItem(USER_KEY);
    const token = localStorage.getItem(ACCESS_KEY);
    if (!raw || !token) return null;
    return { user: JSON.parse(raw) as User };
  } catch { return null; }
}

export function accessToken(): string | null {
  try { return localStorage.getItem(ACCESS_KEY); } catch { return null; }
}

function saveTokens(access: string, refresh: string, user?: User) {
  localStorage.setItem(ACCESS_KEY, access);
  localStorage.setItem(REFRESH_KEY, refresh);
  if (user) localStorage.setItem(USER_KEY, JSON.stringify(user));
}

export function clearTokens() {
  localStorage.removeItem(ACCESS_KEY);
  localStorage.removeItem(REFRESH_KEY);
  localStorage.removeItem(USER_KEY);
}

let refreshInFlight: Promise<boolean> | null = null;

async function tryRefresh(): Promise<boolean> {
  if (refreshInFlight) return refreshInFlight;
  refreshInFlight = (async () => {
    const refresh = localStorage.getItem(REFRESH_KEY);
    if (!refresh) return false;
    try {
      const res = await fetch(`${API_URL}/api/auth/refresh`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ refreshToken: refresh }),
      });
      if (!res.ok) return false;
      const data = await res.json();
      // Refresh-token rotation: the old refresh token is now dead — store the new pair.
      saveTokens(data.accessToken, data.refreshToken, data.user);
      return true;
    } catch { return false; }
  })();
  try { return await refreshInFlight; } finally { refreshInFlight = null; }
}

async function request<T>(path: string, init: RequestInit = {}, retry = true): Promise<T> {
  let res: Response;
  const token = accessToken();
  const headers = new Headers(init.headers);
  if (token) headers.set('Authorization', `Bearer ${token}`);
  if (init.body && !(init.body instanceof FormData) && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }
  try {
    res = await fetch(`${API_URL}${path}`, { ...init, headers });
  } catch {
    throw new NetworkError('Could not reach the TaskFlow Pro server.');
  }
  if (res.status === 401 && retry && !path.startsWith('/api/auth/')) {
    if (await tryRefresh()) return request<T>(path, init, false);
  }
  if (!res.ok) {
    let message = `Request failed (${res.status})`;
    try {
      const data = await res.json();
      message = data.message || data.error || message;
    } catch { /* keep default */ }
    throw new ApiError(res.status, message);
  }
  if (res.status === 204) return undefined as T;
  const text = await res.text();
  return (text ? JSON.parse(text) : undefined) as T;
}

const json = (body: unknown): RequestInit => ({ method: 'POST', body: JSON.stringify(body) });

/* ---------------- Normalizers (tolerate small backend naming differences) ---------------- */
// eslint-disable-next-line @typescript-eslint/no-explicit-any
type Any = any;

function normIssue(i: Any): Issue {
  return {
    ...i,
    labelIds: i.labelIds ?? (i.labels ?? []).map((l: Any) => l.id),
    labels: i.labels ?? [],
    commentCount: i.commentCount ?? i.comments?.length ?? 0,
  };
}

function normDetail(d: Any): IssueDetail {
  return {
    ...normIssue(d),
    comments: (d.comments ?? []).map((c: Any) => ({
      id: c.id, body: c.body, authorId: c.authorId, authorName: c.authorName ?? c.author?.name, createdAt: c.createdAt,
    })),
    attachments: (d.attachments ?? []).map((a: Any) => ({
      id: a.id, fileName: a.fileName ?? a.name ?? a.filename ?? 'file',
      contentType: a.contentType, size: a.size ?? a.fileSize,
      uploadedByName: a.uploadedByName ?? a.uploadedBy?.name, createdAt: a.createdAt,
    })),
    audit: (d.audit ?? d.auditHistory ?? []).map((a: Any) => ({
      id: a.id, action: a.action, detail: a.detail, actorName: a.actorName ?? a.actor?.name, createdAt: a.createdAt,
    })),
  };
}

/* ---------------- API ---------------- */

export const api = {
  async register(name: string, email: string, password: string): Promise<User> {
    const data = await request<Any>('/api/auth/register', json({ name, email, password }));
    saveTokens(data.accessToken, data.refreshToken, data.user);
    return data.user as User;
  },
  async login(email: string, password: string): Promise<User> {
    const data = await request<Any>('/api/auth/login', json({ email, password }));
    saveTokens(data.accessToken, data.refreshToken, data.user);
    return data.user as User;
  },
  async logout(): Promise<void> {
    const refresh = localStorage.getItem(REFRESH_KEY);
    try {
      if (refresh) await request('/api/auth/logout', json({ refreshToken: refresh }));
    } catch { /* local logout regardless */ }
    clearTokens();
  },
  me: () => request<User>('/api/auth/me'),

  workspaces: () => request<Workspace[]>('/api/workspaces'),
  createWorkspace: (name: string) => request<Workspace>('/api/workspaces', json({ name })),
  renameWorkspace: (id: number, name: string) =>
    request<Workspace>(`/api/workspaces/${id}`, { method: 'PATCH', body: JSON.stringify({ name }) }),

  members: (wid: number) => request<Member[]>(`/api/workspaces/${wid}/members`),
  invite: (wid: number, email: string, role: Role) =>
    request<InviteResult>(`/api/workspaces/${wid}/invites`, json({ email, role })),
  acceptInvite: (token: string) => request<Any>('/api/invites/accept', json({ token })),
  changeRole: (wid: number, userId: number, role: Role) =>
    request<Member>(`/api/workspaces/${wid}/members/${userId}`, { method: 'PATCH', body: JSON.stringify({ role }) }),
  removeMember: (wid: number, userId: number) =>
    request<void>(`/api/workspaces/${wid}/members/${userId}`, { method: 'DELETE' }),

  dashboard: (wid: number) => request<Dashboard>(`/api/workspaces/${wid}/dashboard`),
  activity: async (wid: number, page = 0, size = 30): Promise<ActivityItem[]> => {
    const data = await request<Any>(`/api/workspaces/${wid}/activity?page=${page}&size=${size}`);
    return (Array.isArray(data) ? data : data.content ?? []) as ActivityItem[];
  },
  labels: (wid: number) => request<Label[]>(`/api/workspaces/${wid}/labels`),
  createLabel: (wid: number, name: string, color: string) =>
    request<Label>(`/api/workspaces/${wid}/labels`, json({ name, color })),

  projects: (wid: number) => request<Project[]>(`/api/workspaces/${wid}/projects`),
  createProject: (wid: number, body: Partial<Project>) =>
    request<Project>(`/api/workspaces/${wid}/projects`, json(body)),
  updateProject: (wid: number, pid: number, body: Partial<Project>) =>
    request<Project>(`/api/workspaces/${wid}/projects/${pid}`, { method: 'PATCH', body: JSON.stringify(body) }),
  deleteProject: (wid: number, pid: number) =>
    request<void>(`/api/workspaces/${wid}/projects/${pid}`, { method: 'DELETE' }),

  issues: async (wid: number, params: Record<string, string | number | undefined>): Promise<IssuePage> => {
    const qs = new URLSearchParams();
    Object.entries(params).forEach(([k, v]) => { if (v !== undefined && v !== '') qs.set(k, String(v)); });
    const data = await request<Any>(`/api/workspaces/${wid}/issues?${qs.toString()}`);
    if (Array.isArray(data)) {
      return { content: data.map(normIssue), totalElements: data.length, totalPages: 1, number: 0, size: data.length };
    }
    return { ...data, content: (data.content ?? []).map(normIssue) } as IssuePage;
  },
  issue: async (wid: number, id: number): Promise<IssueDetail> =>
    normDetail(await request<Any>(`/api/workspaces/${wid}/issues/${id}`)),
  createIssue: async (wid: number, body: Any): Promise<Issue> =>
    normIssue(await request<Any>(`/api/workspaces/${wid}/issues`, json(body))),
  updateIssue: async (wid: number, id: number, body: Any): Promise<Issue> =>
    normIssue(await request<Any>(`/api/workspaces/${wid}/issues/${id}`, { method: 'PATCH', body: JSON.stringify(body) })),
  deleteIssue: (wid: number, id: number) =>
    request<void>(`/api/workspaces/${wid}/issues/${id}`, { method: 'DELETE' }),
  addComment: (wid: number, id: number, body: string) =>
    request<Any>(`/api/workspaces/${wid}/issues/${id}/comments`, json({ body })),
  uploadAttachment: (wid: number, id: number, file: File) => {
    const form = new FormData();
    form.append('file', file);
    return request<Any>(`/api/workspaces/${wid}/issues/${id}/attachments`, { method: 'POST', body: form });
  },
  async downloadAttachment(wid: number, issueId: number, attachmentId: number, fileName: string): Promise<void> {
    const token = accessToken();
    const res = await fetch(
      `${API_URL}/api/workspaces/${wid}/issues/${issueId}/attachments/${attachmentId}`,
      { headers: token ? { Authorization: `Bearer ${token}` } : {} },
    );
    if (!res.ok) throw new ApiError(res.status, 'Download failed');
    const blob = await res.blob();
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url; a.download = fileName; a.click();
    URL.revokeObjectURL(url);
  },

  notifications: () => request<AppNotification[]>('/api/notifications'),
  markNotificationRead: (id: number) =>
    request<void>(`/api/notifications/${id}/read`, { method: 'PATCH' }),
};

export function wsUrl(workspaceId: number): string {
  const base = API_URL.replace(/^http/, 'ws');
  return `${base}/ws?token=${encodeURIComponent(accessToken() ?? '')}&workspaceId=${workspaceId}`;
}
