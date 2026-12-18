import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import type { FormEvent, ReactNode } from 'react';
import { ApiError, NetworkError, api, clearTokens, storedSession, wsUrl } from './api';
import { demo, resetDemo } from './demo';
import type {
  ActivityItem, AppNotification, Dashboard, InviteResult, Issue, IssueDetail, IssuePage,
  Label, Member, Priority, Project, Role, Status, User, Workspace,
} from './types';
import {
  PRIORITIES, STATUSES, avatarColor, fmtBytes, fmtDate, initials, isOverdue,
  priorityMeta, statusMeta, timeAgo,
} from './types';

/* ---------------------------------- icons ---------------------------------- */
const ICONS: Record<string, string> = {
  grid: 'M4 4h7v7H4zM13 4h7v7h-7zM4 13h7v7H4zM13 13h7v7h-7z',
  board: 'M4 4h4v16H4zM10 4h4v11h-4zM16 4h4v14h-4z',
  list: 'M8 6h13M8 12h13M8 18h13M3.5 6h.01M3.5 12h.01M3.5 18h.01',
  folder: 'M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z',
  users: 'M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM22 21v-2a4 4 0 0 0-3-3.9M16 3.1a4 4 0 0 1 0 7.8',
  pulse: 'M3 12h4l3 8 4-16 3 8h4',
  search: 'M11 19a8 8 0 1 0 0-16 8 8 0 0 0 0 16zM21 21l-4.3-4.3',
  bell: 'M18 8a6 6 0 1 0-12 0c0 7-3 9-3 9h18s-3-2-3-9M13.7 21a2 2 0 0 1-3.4 0',
  sun: 'M12 17a5 5 0 1 0 0-10 5 5 0 0 0 0 10zM12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4',
  moon: 'M21 12.8A9 9 0 1 1 11.2 3 7 7 0 0 0 21 12.8z',
  plus: 'M12 5v14M5 12h14',
  x: 'M18 6 6 18M6 6l12 12',
  check: 'M20 6 9 17l-5-5',
  shield: 'M12 22s8-3.6 8-10V5l-8-3-8 3v7c0 6.4 8 10 8 10z',
  zap: 'M13 2 3 14h7l-1 8 10-12h-7z',
  clock: 'M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM12 7v5l3 2',
  tag: 'M12 2H2v10l9.3 9.3a1 1 0 0 0 1.4 0l8.6-8.6a1 1 0 0 0 0-1.4zM7 7h.01',
  clip: 'M21 12.5l-8.5 8.5a5.5 5.5 0 0 1-7.8-7.8L13 5a3.7 3.7 0 0 1 5.2 5.2l-8.2 8.2a1.8 1.8 0 0 1-2.6-2.6L15 8.2',
  msg: 'M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z',
  trash: 'M3 6h18M8 6V4h8v2M19 6l-1 14H6L5 6M10 11v6M14 11v6',
  edit: 'M17 3a2.8 2.8 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5z',
  copy: 'M9 9h11v11H9zM5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1',
  logout: 'M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4M16 17l5-5-5-5M21 12H9',
  menu: 'M4 6h16M4 12h16M4 18h16',
  arrow: 'M5 12h14M13 6l6 6-6 6',
  layers: 'M12 2 2 7l10 5 10-5zM2 17l10 5 10-5M2 12l10 5 10-5',
  eye: 'M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7-10-7-10-7zM12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6z',
  download: 'M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4M7 10l5 5 5-5M12 15V3',
  mail: 'M4 4h16v16H4zM22 6l-10 7L2 6',
  lock: 'M5 11h14v10H5zM8 11V7a4 4 0 0 1 8 0v4',
  spark: 'M12 3l1.9 5.1L19 10l-5.1 1.9L12 17l-1.9-5.1L5 10l5.1-1.9zM19 15l.9 2.1L22 18l-2.1.9L19 21l-.9-2.1L16 18l2.1-.9z',
};

function Icon({ name, size = 18 }: { name: string; size?: number }) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor"
      strokeWidth="1.9" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      <path d={ICONS[name] ?? ICONS.grid} />
    </svg>
  );
}

function Logo({ compact = false }: { compact?: boolean }) {
  return (
    <span className="logo">
      <span className="logo-mark" aria-hidden="true">
        <svg width="21" height="21" viewBox="0 0 24 24" fill="none" aria-hidden="true">
          <path d="M4.5 15.8c2.6 2.9 4.4 4.6 6 6.1 2.7-4.7 5.6-9.4 9.2-14.2"
            stroke="#fff" strokeWidth="3.1" strokeLinecap="round" strokeLinejoin="round" />
          <circle cx="20.6" cy="5.2" r="1.9" fill="#fff" opacity="0.92" />
        </svg>
      </span>
      {!compact && <span className="logo-text">TaskFlow<em>PRO</em></span>}
    </span>
  );
}

function Avatar({ name, size = 30 }: { name?: string | null; size?: number }) {
  return (
    <span className="avatar" title={name ?? 'Unassigned'}
      style={{ width: size, height: size, background: avatarColor(name), fontSize: size * 0.38 }}>
      {initials(name)}
    </span>
  );
}

function PriorityPill({ priority }: { priority: Priority }) {
  const m = priorityMeta(priority);
  return <span className="pill" style={{ color: m.color, borderColor: `${m.color}55`, background: `${m.color}18` }}>
    <i className="dot" style={{ background: m.color }} />{m.label}
  </span>;
}

function StatusPill({ status }: { status: Status }) {
  const m = statusMeta(status);
  return <span className="pill" style={{ color: m.color, borderColor: `${m.color}55`, background: `${m.color}18` }}>
    <i className="dot" style={{ background: m.color }} />{m.label}
  </span>;
}

function LabelChips({ labels }: { labels?: Label[] }) {
  if (!labels?.length) return null;
  return (
    <span className="label-chips">
      {labels.map((l) => (
        <span key={l.id} className="label-chip" style={{ color: l.color, background: `${l.color}1c`, borderColor: `${l.color}44` }}>{l.name}</span>
      ))}
    </span>
  );
}

function Modal({ title, sub, onClose, children, wide }: {
  title: string; sub?: string; onClose: () => void; children: ReactNode; wide?: boolean;
}) {
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => { if (e.key === 'Escape') onClose(); };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onClose]);
  return (
    <div className="overlay" onMouseDown={(e) => { if (e.target === e.currentTarget) onClose(); }}>
      <div className={`modal glass ${wide ? 'modal-wide' : ''}`} role="dialog" aria-label={title}>
        <div className="modal-head">
          <div><h3>{title}</h3>{sub && <p>{sub}</p>}</div>
          <button className="icon-btn" onClick={onClose} aria-label="Close"><Icon name="x" /></button>
        </div>
        {children}
      </div>
    </div>
  );
}

function Empty({ icon, title, sub, action }: { icon: string; title: string; sub: string; action?: ReactNode }) {
  return (
    <div className="empty">
      <span className="empty-icon"><Icon name={icon} size={26} /></span>
      <h4>{title}</h4><p>{sub}</p>{action}
    </div>
  );
}

function Skeleton() {
  return (
    <div className="skeleton-wrap" aria-label="Loading">
      <div className="sk sk-title" /><div className="sk-row">
        <div className="sk sk-card" /><div className="sk sk-card" /><div className="sk sk-card" /><div className="sk sk-card" />
      </div><div className="sk sk-panel" />
    </div>
  );
}

interface Toast { id: number; title: string; body?: string; kind: 'ok' | 'info' | 'err' }

/* --------------------------------- landing --------------------------------- */
function Landing({ onStart, onDemo, onLogin, theme, toggleTheme }: {
  onStart: () => void; onDemo: () => void; onLogin: () => void;
  theme: string; toggleTheme: () => void;
}) {
  const mini: { col: string; color: string; cards: [string, string, string][] }[] = [
    { col: 'To do', color: '#8b93b8', cards: [['Push notifications', 'MOB', '#38bdf8'], ['Referral invite flow', 'GRO', '#ffb020']] },
    { col: 'In progress', color: '#ff5c39', cards: [['Login freeze on slow networks', 'MOB', '#ff5470'], ['Dark mode for the app', 'MOB', '#f472b6']] },
    { col: 'In review', color: '#ffb020', cards: [['One-tap UPI checkout', 'PAY', '#ff5470']] },
    { col: 'Done', color: '#00c48c', cards: [['Refund status page', 'PAY', '#34d399'], ['Invoice PDF download', 'PAY', '#38bdf8']] },
  ];
  const features: [string, string, string][] = [
    ['shield', 'Private by design', 'Every company gets its own workspace. One team’s data never leaks into another’s — enforced on every single request.'],
    ['users', 'Roles that make sense', 'Admins run the workspace, Managers run projects, Members get work done. Simple, clear, safe.'],
    ['zap', 'Live updates', 'Move a card and everyone sees it instantly over WebSockets — no refresh, no “is this the latest?”'],
    ['pulse', 'Full history', 'Every change is recorded in an audit trail. Who did what, and when — always answerable.'],
    ['search', 'Find anything fast', 'Search, filter by status, priority, project or person, with clean pagination for big lists.'],
    ['clip', 'Comments & files', 'Discuss inside the issue and attach screenshots, specs and PDFs right where the work lives.'],
  ];
  return (
    <div className="landing">
      <div className="mesh" aria-hidden="true"><i className="blob b1" /><i className="blob b2" /><i className="blob b3" /></div>
      <header className="land-nav">
        <Logo />
        <nav className="land-links">
          <a href="#features">Features</a><a href="#how">How it works</a><a href="#roles">Roles</a>
        </nav>
        <div className="land-actions">
          <button className="icon-btn" onClick={toggleTheme} aria-label="Toggle theme">
            <Icon name={theme === 'dark' ? 'sun' : 'moon'} />
          </button>
          <button className="btn btn-ghost" onClick={onLogin}>Log in</button>
          <button className="btn btn-primary" onClick={onStart}>Start free</button>
        </div>
      </header>

      <section className="hero">
        <span className="hero-badge"><i className="live-dot" /> Multi-tenant project management</span>
        <h1>Plan the work.<br />Ship it <span className="grad-text">in flow.</span></h1>
        <p className="hero-sub">
          TaskFlow Pro gives every company its own private workspace to plan projects,
          assign work and track issues on a board that updates live — with clear roles,
          comments, attachments and a complete history of every change.
        </p>
        <div className="hero-ctas">
          <button className="btn btn-primary btn-lg" onClick={onStart}>Start free <Icon name="arrow" size={17} /></button>
          <button className="btn btn-glass btn-lg" onClick={onDemo}><Icon name="eye" size={17} /> Explore live demo</button>
        </div>
        <p className="hero-note">Free to start · No card needed · Live demo runs instantly in your browser</p>
        <div className="trust-strip" aria-label="Platform guarantees">
          <span><Icon name="shield" size={15} /> Tenant-isolated workspaces</span>
          <span><Icon name="lock" size={15} /> Refresh-token rotation</span>
          <span><Icon name="pulse" size={15} /> Complete audit trail</span>
          <span><Icon name="zap" size={15} /> Real-time board updates</span>
        </div>

        <div className="hero-board glass" aria-hidden="true">
          <div className="hero-board-head">
            <span className="hb-dots"><i /><i /><i /></span>
            <strong>Acme Product</strong>
            <span className="hb-live"><i className="live-dot" /> Live</span>
            <span className="hb-avatars"><Avatar name="Arif Demo" size={24} /><Avatar name="Priya Nair" size={24} /><Avatar name="Sana Khan" size={24} /></span>
          </div>
          <div className="hb-toolbar">
            <span className="hb-tab on">Board</span><span className="hb-tab">Issues</span><span className="hb-tab">Activity</span>
            <span className="hb-search"><Icon name="search" size={13} /> Search issues</span>
            <span className="hb-new"><Icon name="plus" size={13} /> New issue</span>
          </div>
          <div className="hero-cols">
            {mini.map((c, ci) => (
              <div className="hero-col" key={c.col}>
                <div className="hero-col-head"><i className="dot" style={{ background: c.color }} />{c.col}<span>{c.cards.length}</span></div>
                {c.cards.map(([title, key, pc], i) => (
                  <div className={`hero-card ${ci === 1 && i === 0 ? 'hero-card-moving' : ''}`}
                    key={title} style={{ animationDelay: `${(ci * 2 + i) * 0.35}s` }}>
                    <span className="hero-card-key">{key}-{ci * 3 + i + 1}</span>
                    <p>{title}</p>
                    <div className="hero-card-foot">
                      <i className="dot" style={{ background: pc }} />
                      <span className="hero-bar"><i style={{ width: `${35 + ((ci + i) % 4) * 18}%` }} /></span>
                      <Avatar name={['Rohan Mehta', 'Sana Khan', 'Dev Patel', 'Priya Nair'][(ci + i) % 4]} size={20} />
                    </div>
                  </div>
                ))}
              </div>
            ))}
          </div>
          <div className="hero-chip hero-chip-left"><strong>12</strong><span>issues tracked<br />3 completed</span></div>
          <div className="hero-toast"><Icon name="zap" size={15} /> Sana moved “One-tap UPI checkout” to In review</div>
        </div>
      </section>

      <section className="land-section" id="features">
        <p className="eyebrow">Platform</p>
        <h2>Everything a team needs.<br /><span className="grad-text">Nothing it doesn’t.</span></h2>
        <div className="feature-grid">
          {features.map(([icon, title, sub]) => (
            <article className="feature glass" key={title}>
              <span className="feature-icon"><Icon name={icon} size={22} /></span>
              <h3>{title}</h3><p>{sub}</p>
            </article>
          ))}
        </div>
      </section>

      <section className="land-section" id="how">
        <p className="eyebrow">Getting started</p>
        <h2>Up and running in <span className="grad-text">three steps</span></h2>
        <div className="steps">
          {[
            ['1', 'Create your workspace', 'Name your company workspace. You become its Admin — your data stays private to your team.'],
            ['2', 'Invite your people', 'Send invites by email and pick a role for each person: Admin, Manager or Member.'],
            ['3', 'Plan and ship', 'Create projects, add issues, drag cards across the board and watch updates land live.'],
          ].map(([n, t, s]) => (
            <article className="step glass" key={n}><span className="step-n">{n}</span><h3>{t}</h3><p>{s}</p></article>
          ))}
        </div>
      </section>

      <section className="land-section" id="roles">
        <p className="eyebrow">Access control</p>
        <h2>Clear roles, <span className="grad-text">zero confusion</span></h2>
        <div className="roles-grid">
          {([
            ['ADMIN', '#e04a1f', 'Runs the workspace', ['Invite and remove members', 'Change anyone’s role', 'Everything Managers can do']],
            ['MANAGER', '#0e9f6e', 'Runs the projects', ['Create and edit projects', 'Invite members', 'Delete issues']],
            ['MEMBER', '#0284c7', 'Gets work done', ['Create and edit issues', 'Comment and attach files', 'Move cards on the board']],
          ] as [Role, string, string, string[]][]).map(([role, color, tag, items]) => (
            <article className="role-card glass" key={role}>
              <span className="pill" style={{ color, borderColor: `${color}55`, background: `${color}18` }}>{role}</span>
              <h3>{tag}</h3>
              <ul>{items.map((i) => <li key={i}><Icon name="check" size={15} />{i}</li>)}</ul>
            </article>
          ))}
        </div>
        <div className="land-cta glass">
          <h3>See it with real-looking data, right now.</h3>
          <p>The live demo runs fully in your browser — drag cards, comment, invite, switch workspaces.</p>
          <button className="btn btn-primary btn-lg" onClick={onDemo}>Explore live demo <Icon name="arrow" size={17} /></button>
        </div>
      </section>

      <footer className="land-footer">
        <Logo />
        <p>TaskFlow Pro — Java 21 · Spring Boot · PostgreSQL · Redis · WebSockets · React</p>
        <p className="muted">Built by Mohammed Arif · Bengaluru</p>
      </footer>
    </div>
  );
}

/* ---------------------------------- auth ---------------------------------- */
function Auth({ mode, setMode, onBack, onDemo, onLogin, onRegister, busy, error }: {
  mode: 'login' | 'signup'; setMode: (m: 'login' | 'signup') => void;
  onBack: () => void; onDemo: () => void;
  onLogin: (email: string, password: string) => void;
  onRegister: (name: string, email: string, password: string) => void;
  busy: boolean; error: string;
}) {
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const submit = (e: FormEvent) => {
    e.preventDefault();
    if (mode === 'login') onLogin(email.trim(), password);
    else onRegister(name.trim(), email.trim(), password);
  };
  return (
    <div className="auth-wrap">
      <div className="mesh" aria-hidden="true"><i className="blob b1" /><i className="blob b2" /></div>
      <button className="btn btn-ghost auth-back" onClick={onBack}>← Back to home</button>
      <div className="auth-card glass">
        <Logo />
        <h2>{mode === 'login' ? 'Welcome back' : 'Create your account'}</h2>
        <p className="muted">{mode === 'login'
          ? 'Log in to your workspaces and pick up right where you left off.'
          : 'Free forever for small teams. Create a workspace in the next step.'}</p>
        <form onSubmit={submit} className="form">
          {mode === 'signup' && (
            <label>Your name<input required value={name} onChange={(e) => setName(e.target.value)} placeholder="Mohammed Arif" autoComplete="name" /></label>
          )}
          <label>Email<input required type="email" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="you@company.com" autoComplete="email" /></label>
          <label>Password<input required type="password" value={password} onChange={(e) => setPassword(e.target.value)} placeholder="••••••••" minLength={mode === 'signup' ? 8 : undefined} autoComplete={mode === 'login' ? 'current-password' : 'new-password'} />{mode === 'signup' && <span className="muted small">At least 8 characters.</span>}</label>
          {error && <p className="form-error" role="alert">{error}</p>}
          <button className="btn btn-primary btn-lg btn-block" disabled={busy}>
            {busy ? 'Please wait…' : mode === 'login' ? 'Log in' : 'Create account'}
          </button>
        </form>
        {mode === 'login' && (
          <button className="demo-fill" onClick={() => { setEmail('admin@taskflow.app'); setPassword('Demo@123'); }}>
            <Icon name="spark" size={16} /> Fill demo account — admin@taskflow.app / Demo@123
          </button>
        )}
        <div className="auth-divider"><span>or</span></div>
        <button className="btn btn-glass btn-block" onClick={onDemo}><Icon name="eye" size={16} /> Explore live demo — no sign-up</button>
        <p className="auth-trust"><Icon name="shield" size={14} /> Tenant-isolated workspaces · Full audit trail · Live updates</p>
        <p className="auth-switch">
          {mode === 'login' ? 'New to TaskFlow Pro?' : 'Already have an account?'}{' '}
          <button onClick={() => setMode(mode === 'login' ? 'signup' : 'login')}>
            {mode === 'login' ? 'Create an account' : 'Log in'}
          </button>
        </p>
      </div>
    </div>
  );
}

/* ------------------------------- issue card ------------------------------- */
function IssueCard({ issue, onOpen, onDragStart }: {
  issue: Issue; onOpen: (i: Issue) => void; onDragStart: (i: Issue) => void;
}) {
  const overdue = isOverdue(issue);
  return (
    <article className="issue-card" draggable
      onDragStart={(e) => { onDragStart(issue); e.dataTransfer.effectAllowed = 'move'; e.dataTransfer.setData('text/plain', String(issue.id)); }}
      onClick={() => onOpen(issue)}>
      <div className="issue-card-top">
        <span className="issue-key">{issue.projectKey ?? 'ISS'}-{issue.id}</span>
        <PriorityPill priority={issue.priority} />
      </div>
      <h4>{issue.title}</h4>
      <LabelChips labels={issue.labels} />
      <div className="issue-card-foot">
        <span className={overdue ? 'due overdue' : 'due'}>
          <Icon name="clock" size={13} />{issue.dueDate ? fmtDate(issue.dueDate) : 'No due date'}
        </span>
        <span className="issue-meta">
          {!!issue.commentCount && <span><Icon name="msg" size={13} />{issue.commentCount}</span>}
          <Avatar name={issue.assigneeName} size={24} />
        </span>
      </div>
    </article>
  );
}

/* ------------------------------ issue detail ------------------------------ */
function IssueDetailDrawer({ detail, members, labels, projects, canDelete, onClose, onSave, onDelete, onComment, onUpload, onDownload }: {
  detail: IssueDetail; members: Member[]; labels: Label[]; projects: Project[];
  canDelete: boolean; onClose: () => void;
  onSave: (body: Partial<Issue> & { version?: number }) => Promise<void>;
  onDelete: () => void; onComment: (body: string) => Promise<void>;
  onUpload: (file: File) => Promise<void>;
  onDownload: (attachmentId: number, fileName: string, dataUrl?: string) => void;
}) {
  const [title, setTitle] = useState(detail.title);
  const [description, setDescription] = useState(detail.description ?? '');
  const [status, setStatus] = useState<Status>(detail.status);
  const [priority, setPriority] = useState<Priority>(detail.priority);
  const [projectId, setProjectId] = useState(detail.projectId);
  const [assigneeId, setAssigneeId] = useState<number | ''>(detail.assigneeId ?? '');
  const [dueDate, setDueDate] = useState(detail.dueDate?.slice(0, 10) ?? '');
  const [labelIds, setLabelIds] = useState<number[]>(detail.labelIds ?? detail.labels?.map((l) => l.id) ?? []);
  const [comment, setComment] = useState('');
  const [saving, setSaving] = useState(false);
  const fileRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    setTitle(detail.title); setDescription(detail.description ?? '');
    setStatus(detail.status); setPriority(detail.priority);
    setProjectId(detail.projectId); setAssigneeId(detail.assigneeId ?? '');
    setDueDate(detail.dueDate?.slice(0, 10) ?? '');
    setLabelIds(detail.labelIds ?? detail.labels?.map((l) => l.id) ?? []);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [detail.id]);

  const save = async () => {
    setSaving(true);
    try {
      await onSave({
        title: title.trim(), description, status, priority, projectId,
        assigneeId: assigneeId === '' ? null : assigneeId,
        dueDate: dueDate || null, labelIds, version: detail.version,
      });
    } finally { setSaving(false); }
  };

  return (
    <div className="overlay overlay-right" onMouseDown={(e) => { if (e.target === e.currentTarget) onClose(); }}>
      <aside className="drawer glass" role="dialog" aria-label="Issue details">
        <div className="drawer-head">
          <span className="issue-key big">{detail.projectKey ?? 'ISS'}-{detail.id}</span>
          <StatusPill status={detail.status} />
          <span className="spacer" />
          {canDelete && <button className="icon-btn danger" onClick={onDelete} aria-label="Delete issue"><Icon name="trash" /></button>}
          <button className="icon-btn" onClick={onClose} aria-label="Close"><Icon name="x" /></button>
        </div>
        <div className="drawer-body">
          <input className="drawer-title" value={title} onChange={(e) => setTitle(e.target.value)} aria-label="Issue title" />
          <p className="muted small">
            Reported by {detail.reporterName ?? '—'} · Created {fmtDate(detail.createdAt)} · Updated {timeAgo(detail.updatedAt)}
            {detail.version !== undefined && <> · Version {detail.version}</>}
          </p>
          <label className="field">Description
            <textarea rows={4} value={description} onChange={(e) => setDescription(e.target.value)}
              placeholder="What needs to happen? Keep it clear and simple." />
          </label>
          <div className="form-grid">
            <label className="field">Status
              <select value={status} onChange={(e) => setStatus(e.target.value as Status)}>
                {STATUSES.map((s) => <option key={s.value} value={s.value}>{s.label}</option>)}
              </select>
            </label>
            <label className="field">Priority
              <select value={priority} onChange={(e) => setPriority(e.target.value as Priority)}>
                {PRIORITIES.map((p) => <option key={p.value} value={p.value}>{p.label}</option>)}
              </select>
            </label>
            <label className="field">Project
              <select value={projectId} onChange={(e) => setProjectId(Number(e.target.value))}>
                {projects.map((p) => <option key={p.id} value={p.id}>{p.name} ({p.key})</option>)}
              </select>
            </label>
            <label className="field">Assignee
              <select value={assigneeId} onChange={(e) => setAssigneeId(e.target.value === '' ? '' : Number(e.target.value))}>
                <option value="">Unassigned</option>
                {members.map((m) => <option key={m.userId} value={m.userId}>{m.name}</option>)}
              </select>
            </label>
            <label className="field">Due date
              <input type="date" value={dueDate} onChange={(e) => setDueDate(e.target.value)} />
            </label>
          </div>
          <div className="field">Labels
            <div className="label-picker">
              {labels.map((l) => {
                const on = labelIds.includes(l.id);
                return (
                  <button key={l.id} type="button" className={`label-toggle ${on ? 'on' : ''}`}
                    style={{ color: l.color, borderColor: `${l.color}66`, background: on ? `${l.color}2b` : 'transparent' }}
                    onClick={() => setLabelIds(on ? labelIds.filter((x) => x !== l.id) : [...labelIds, l.id])}>
                    {on && <Icon name="check" size={12} />}{l.name}
                  </button>
                );
              })}
              {!labels.length && <span className="muted small">No labels yet in this workspace.</span>}
            </div>
          </div>
          <button className="btn btn-primary btn-block" onClick={save} disabled={saving || !title.trim()}>
            {saving ? 'Saving…' : 'Save changes'}
          </button>

          <section className="drawer-section">
            <h4><Icon name="clip" size={16} /> Attachments ({detail.attachments.length})</h4>
            {detail.attachments.map((a) => (
              <div className="attachment" key={a.id}>
                <span className="attachment-icon"><Icon name="clip" size={16} /></span>
                <div className="attachment-info">
                  <strong>{a.fileName}</strong>
                  <span className="muted small">{fmtBytes(a.size)}{a.uploadedByName ? ` · ${a.uploadedByName}` : ''}{a.createdAt ? ` · ${timeAgo(a.createdAt)}` : ''}</span>
                </div>
                <button className="icon-btn" aria-label={`Download ${a.fileName}`}
                  onClick={() => onDownload(a.id, a.fileName, a.dataUrl)}><Icon name="download" size={16} /></button>
              </div>
            ))}
            {!detail.attachments.length && <p className="muted small">No files yet. Attach a screenshot, spec or PDF.</p>}
            <input ref={fileRef} type="file" hidden
              onChange={async (e) => { const f = e.target.files?.[0]; if (f) await onUpload(f); e.target.value = ''; }} />
            <button className="btn btn-glass btn-sm" onClick={() => fileRef.current?.click()}>
              <Icon name="plus" size={15} /> Attach a file
            </button>
          </section>

          <section className="drawer-section">
            <h4><Icon name="msg" size={16} /> Comments ({detail.comments.length})</h4>
            {detail.comments.map((c) => (
              <div className="comment" key={c.id}>
                <Avatar name={c.authorName} size={30} />
                <div>
                  <p className="comment-head"><strong>{c.authorName ?? 'Someone'}</strong><span className="muted small">{timeAgo(c.createdAt)}</span></p>
                  <p>{c.body}</p>
                </div>
              </div>
            ))}
            {!detail.comments.length && <p className="muted small">No comments yet. Start the conversation.</p>}
            <form className="comment-form" onSubmit={async (e) => {
              e.preventDefault();
              if (!comment.trim()) return;
              await onComment(comment.trim());
              setComment('');
            }}>
              <input value={comment} onChange={(e) => setComment(e.target.value)} placeholder="Write a comment…" />
              <button className="btn btn-primary btn-sm" disabled={!comment.trim()}>Send</button>
            </form>
          </section>

          <section className="drawer-section">
            <h4><Icon name="pulse" size={16} /> History</h4>
            <div className="timeline">
              {detail.audit.map((a) => (
                <div className="timeline-item" key={a.id}>
                  <i className="timeline-dot" />
                  <div>
                    <p><strong>{a.actorName ?? 'Someone'}</strong> {a.detail ?? a.action.replace(/_/g, ' ').toLowerCase()}</p>
                    <span className="muted small">{a.action.replace(/_/g, ' ')} · {timeAgo(a.createdAt)}</span>
                  </div>
                </div>
              ))}
              {!detail.audit.length && <p className="muted small">No history recorded yet.</p>}
            </div>
          </section>
        </div>
      </aside>
    </div>
  );
}

/* --------------------------------- forms ---------------------------------- */
function IssueForm({ projects, members, labels, initialStatus, onClose, onSubmit }: {
  projects: Project[]; members: Member[]; labels: Label[]; initialStatus: Status;
  onClose: () => void; onSubmit: (body: Partial<Issue>) => Promise<void>;
}) {
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [projectId, setProjectId] = useState<number>(projects[0]?.id ?? 0);
  const [status, setStatus] = useState<Status>(initialStatus);
  const [priority, setPriority] = useState<Priority>('MEDIUM');
  const [assigneeId, setAssigneeId] = useState<number | ''>('');
  const [dueDate, setDueDate] = useState('');
  const [labelIds, setLabelIds] = useState<number[]>([]);
  const [busy, setBusy] = useState(false);
  return (
    <Modal title="New issue" sub="Give it a clear title — someone should understand it at a glance." onClose={onClose} wide>
      <form className="form" onSubmit={async (e) => {
        e.preventDefault(); setBusy(true);
        try {
          await onSubmit({
            title: title.trim(), description, projectId, status, priority,
            assigneeId: assigneeId === '' ? null : assigneeId, dueDate: dueDate || null, labelIds,
          });
        } finally { setBusy(false); }
      }}>
        <label>Title<input required autoFocus value={title} onChange={(e) => setTitle(e.target.value)} placeholder="e.g. Login button does nothing on Android" /></label>
        <label>Description<textarea rows={3} value={description} onChange={(e) => setDescription(e.target.value)} placeholder="What happens now, and what should happen instead?" /></label>
        <div className="form-grid">
          <label>Project
            <select required value={projectId} onChange={(e) => setProjectId(Number(e.target.value))}>
              {projects.map((p) => <option key={p.id} value={p.id}>{p.name} ({p.key})</option>)}
            </select>
          </label>
          <label>Status
            <select value={status} onChange={(e) => setStatus(e.target.value as Status)}>
              {STATUSES.map((s) => <option key={s.value} value={s.value}>{s.label}</option>)}
            </select>
          </label>
          <label>Priority
            <select value={priority} onChange={(e) => setPriority(e.target.value as Priority)}>
              {PRIORITIES.map((p) => <option key={p.value} value={p.value}>{p.label}</option>)}
            </select>
          </label>
          <label>Assignee
            <select value={assigneeId} onChange={(e) => setAssigneeId(e.target.value === '' ? '' : Number(e.target.value))}>
              <option value="">Unassigned</option>
              {members.map((m) => <option key={m.userId} value={m.userId}>{m.name}</option>)}
            </select>
          </label>
          <label>Due date<input type="date" value={dueDate} onChange={(e) => setDueDate(e.target.value)} /></label>
        </div>
        {!!labels.length && (
          <div className="field">Labels
            <div className="label-picker">
              {labels.map((l) => {
                const on = labelIds.includes(l.id);
                return (
                  <button key={l.id} type="button" className={`label-toggle ${on ? 'on' : ''}`}
                    style={{ color: l.color, borderColor: `${l.color}66`, background: on ? `${l.color}2b` : 'transparent' }}
                    onClick={() => setLabelIds(on ? labelIds.filter((x) => x !== l.id) : [...labelIds, l.id])}>
                    {on && <Icon name="check" size={12} />}{l.name}
                  </button>
                );
              })}
            </div>
          </div>
        )}
        <div className="modal-actions">
          <button type="button" className="btn btn-ghost" onClick={onClose}>Cancel</button>
          <button className="btn btn-primary" disabled={busy || !title.trim() || !projectId}>{busy ? 'Creating…' : 'Create issue'}</button>
        </div>
      </form>
    </Modal>
  );
}

const PROJECT_COLORS = ['#e04a1f', '#0e9f6e', '#ff8a3d', '#0284c7', '#db2777', '#d97706', '#65a30d', '#57534e'];

function ProjectForm({ initial, onClose, onSubmit }: {
  initial?: Project | null; onClose: () => void; onSubmit: (body: Partial<Project>) => Promise<void>;
}) {
  const [name, setName] = useState(initial?.name ?? '');
  const [key, setKey] = useState(initial?.key ?? '');
  const [description, setDescription] = useState(initial?.description ?? '');
  const [color, setColor] = useState(initial?.color ?? PROJECT_COLORS[0]);
  const [busy, setBusy] = useState(false);
  return (
    <Modal title={initial ? 'Edit project' : 'New project'} sub="A project groups related issues, like “Mobile App” or “Payments”." onClose={onClose}>
      <form className="form" onSubmit={async (e) => {
        e.preventDefault(); setBusy(true);
        try { await onSubmit({ name: name.trim(), key: key.trim().toUpperCase(), description, color }); }
        finally { setBusy(false); }
      }}>
        <label>Project name<input required autoFocus value={name} onChange={(e) => {
          setName(e.target.value);
          if (!initial) setKey(e.target.value.replace(/[^a-zA-Z ]/g, '').split(/\s+/).filter(Boolean).map((w) => w[0]).join('').slice(0, 4).toUpperCase());
        }} placeholder="Mobile App" /></label>
        <label>Short key <span className="muted">(shown on issues, e.g. MOB-12)</span>
          <input required maxLength={6} value={key} onChange={(e) => setKey(e.target.value.toUpperCase().replace(/[^A-Z0-9]/g, ''))} placeholder="MOB" />
        </label>
        <label>Description<textarea rows={2} value={description} onChange={(e) => setDescription(e.target.value)} placeholder="What is this project about?" /></label>
        <div className="field">Colour
          <div className="color-picker">
            {PROJECT_COLORS.map((c) => (
              <button key={c} type="button" aria-label={`Colour ${c}`}
                className={`color-dot ${color === c ? 'on' : ''}`} style={{ background: c }}
                onClick={() => setColor(c)}>{color === c && <Icon name="check" size={14} />}</button>
            ))}
          </div>
        </div>
        <div className="modal-actions">
          <button type="button" className="btn btn-ghost" onClick={onClose}>Cancel</button>
          <button className="btn btn-primary" disabled={busy || !name.trim() || !key.trim()}>{busy ? 'Saving…' : initial ? 'Save project' : 'Create project'}</button>
        </div>
      </form>
    </Modal>
  );
}

/* ----------------------------------- app ----------------------------------- */
type View = 'dashboard' | 'board' | 'issues' | 'projects' | 'members' | 'activity';
type Screen = 'landing' | 'auth' | 'app';

const NAV: { view: View; label: string; icon: string }[] = [
  { view: 'dashboard', label: 'Dashboard', icon: 'grid' },
  { view: 'board', label: 'Board', icon: 'board' },
  { view: 'issues', label: 'Issues', icon: 'list' },
  { view: 'projects', label: 'Projects', icon: 'folder' },
  { view: 'members', label: 'Members', icon: 'users' },
  { view: 'activity', label: 'Activity', icon: 'pulse' },
];

function computeDashboard(projects: Project[], issues: Issue[], activity: ActivityItem[]): Dashboard {
  const byStatus: Record<string, number> = {};
  const byPriority: Record<string, number> = {};
  issues.forEach((i) => {
    byStatus[i.status] = (byStatus[i.status] ?? 0) + 1;
    byPriority[i.priority] = (byPriority[i.priority] ?? 0) + 1;
  });
  return {
    totalProjects: projects.length, totalIssues: issues.length,
    openIssues: issues.filter((i) => i.status !== 'DONE').length,
    doneIssues: issues.filter((i) => i.status === 'DONE').length,
    overdueIssues: issues.filter(isOverdue).length,
    byStatus, byPriority, recentActivity: activity.slice(0, 8),
  };
}

export default function App() {
  const [theme, setTheme] = useState(() => localStorage.getItem('taskflow_theme') || 'dark');
  const [screen, setScreen] = useState<Screen>('landing');
  const [authMode, setAuthMode] = useState<'login' | 'signup'>('login');
  const [authBusy, setAuthBusy] = useState(false);
  const [authError, setAuthError] = useState('');
  const [user, setUser] = useState<User | null>(null);
  const [demoMode, setDemoMode] = useState(false);
  const [view, setView] = useState<View>('dashboard');
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [loading, setLoading] = useState(false);
  const [loadError, setLoadError] = useState('');
  const [live, setLive] = useState(false);
  const [toasts, setToasts] = useState<Toast[]>([]);

  const [workspaces, setWorkspaces] = useState<Workspace[]>([]);
  const [currentWsId, setCurrentWsId] = useState<number | null>(null);
  const [members, setMembers] = useState<Member[]>([]);
  const [projects, setProjects] = useState<Project[]>([]);
  const [labels, setLabels] = useState<Label[]>([]);
  const [allIssues, setAllIssues] = useState<Issue[]>([]);
  const [dashboard, setDashboard] = useState<Dashboard | null>(null);
  const [activity, setActivity] = useState<ActivityItem[]>([]);
  const [notifications, setNotifications] = useState<AppNotification[]>([]);
  const [showNotifications, setShowNotifications] = useState(false);
  const [showUserMenu, setShowUserMenu] = useState(false);

  const [detail, setDetail] = useState<IssueDetail | null>(null);
  const [issueFormStatus, setIssueFormStatus] = useState<Status | null>(null);
  const [projectForm, setProjectForm] = useState<Project | 'new' | null>(null);
  const [workspaceForm, setWorkspaceForm] = useState(false);
  const [newWorkspaceName, setNewWorkspaceName] = useState('');
  const [confirm, setConfirm] = useState<{ title: string; body: string; label: string; run: () => Promise<void> } | null>(null);

  const [globalSearch, setGlobalSearch] = useState('');
  const [boardProject, setBoardProject] = useState<number | ''>('');
  const [dragIssue, setDragIssue] = useState<Issue | null>(null);
  const [dragOver, setDragOver] = useState<Status | null>(null);

  const [filters, setFilters] = useState({ q: '', status: '', priority: '', projectId: '', assigneeId: '' });
  const [page, setPage] = useState(0);
  const [issuePage, setIssuePage] = useState<IssuePage | null>(null);
  const pageSize = 8;

  const [inviteEmail, setInviteEmail] = useState('');
  const [inviteRole, setInviteRole] = useState<Role>('MEMBER');
  const [inviteResult, setInviteResult] = useState<InviteResult | null>(null);
  const [inviteBusy, setInviteBusy] = useState(false);

  const toast = useCallback((title: string, body?: string, kind: Toast['kind'] = 'ok') => {
    const id = Date.now() + Math.random();
    setToasts((t) => [...t.slice(-3), { id, title, body, kind }]);
    window.setTimeout(() => setToasts((t) => t.filter((x) => x.id !== id)), 4500);
  }, []);

  useEffect(() => {
    document.documentElement.setAttribute('data-theme', theme);
    localStorage.setItem('taskflow_theme', theme);
  }, [theme]);
  const toggleTheme = () => setTheme((t) => (t === 'dark' ? 'light' : 'dark'));

  const currentWs = workspaces.find((w) => w.id === currentWsId) ?? null;
  const myRole: Role = currentWs?.role ?? 'MEMBER';
  const unread = notifications.filter((n) => !n.read).length;

  /* ------------------------------ data loading ------------------------------ */
  const loadWorkspace = useCallback(async (wid: number, isDemo: boolean, silent = false) => {
    if (!silent) setLoading(true);
    setLoadError('');
    try {
      if (isDemo) {
        const ms = demo.members(wid); const ps = demo.projects(wid);
        const ls = demo.labels(wid); const is = demo.allIssues(wid);
        const act = demo.activity(wid);
        setMembers(ms); setProjects(ps); setLabels(ls); setAllIssues(is);
        setActivity(act); setDashboard(demo.dashboard(wid));
        setNotifications(demo.notifications());
        setWorkspaces(demo.workspaces());
      } else {
        const [ms, ps, ls, pageRes, act, notifs, dash] = await Promise.all([
          api.members(wid), api.projects(wid), api.labels(wid),
          api.issues(wid, { page: 0, size: 200 }),
          api.activity(wid).catch(() => [] as ActivityItem[]),
          api.notifications().catch(() => [] as AppNotification[]),
          api.dashboard(wid).catch(() => null),
        ]);
        setMembers(ms); setProjects(ps); setLabels(ls);
        setAllIssues(pageRes.content); setActivity(act); setNotifications(notifs);
        setDashboard(dash ?? computeDashboard(ps, pageRes.content, act));
      }
    } catch (e) {
      if (e instanceof ApiError && e.status === 401) {
        clearTokens(); setUser(null); setScreen('auth');
        toast('Session expired', 'Please log in again.', 'err');
      } else {
        setLoadError(e instanceof NetworkError
          ? 'We could not reach the server. It may be waking up — wait a few seconds and retry, or explore the live demo.'
          : e instanceof Error ? e.message : 'Something went wrong while loading.');
      }
    } finally { setLoading(false); }
  }, [toast]);

  const bootstrap = useCallback(async (isDemo: boolean, u: User, preferWsId?: number) => {
    setUser(u); setDemoMode(isDemo); setScreen('app'); setView('dashboard');
    setLoading(true); setLoadError('');
    try {
      const ws = isDemo ? demo.workspaces() : await api.workspaces();
      setWorkspaces(ws);
      const saved = Number(localStorage.getItem('taskflow_workspace_id'));
      const pick = ws.find((w) => w.id === preferWsId) ?? ws.find((w) => w.id === saved) ?? ws[0];
      if (pick) {
        setCurrentWsId(pick.id);
        localStorage.setItem('taskflow_workspace_id', String(pick.id));
        await loadWorkspace(pick.id, isDemo);
      } else {
        setCurrentWsId(null); setLoading(false);
      }
      // Pending invite link (?invite=token)
      const token = new URLSearchParams(window.location.search).get('invite');
      if (token && !isDemo) {
        try {
          await api.acceptInvite(token);
          toast('Invite accepted', 'You have joined the workspace.');
          const ws2 = await api.workspaces();
          setWorkspaces(ws2);
        } catch { toast('Invite could not be accepted', 'It may have expired or already been used.', 'err'); }
        window.history.replaceState({}, '', window.location.pathname);
      }
    } catch (e) {
      setLoading(false);
      setLoadError(e instanceof NetworkError
        ? 'We could not reach the server. It may be waking up — retry in a few seconds, or explore the live demo.'
        : e instanceof Error ? e.message : 'Could not load your workspaces.');
    }
  }, [loadWorkspace, toast]);

  useEffect(() => {
    if (localStorage.getItem('taskflow_demo_active') === '1') {
      void bootstrap(true, demo.user());
    } else {
      const s = storedSession();
      if (s) void bootstrap(false, s.user);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const switchWorkspace = async (wid: number) => {
    setCurrentWsId(wid);
    localStorage.setItem('taskflow_workspace_id', String(wid));
    setDetail(null); setPage(0); setSidebarOpen(false);
    await loadWorkspace(wid, demoMode);
    const ws = workspaces.find((w) => w.id === wid);
    if (ws) toast(`Switched to ${ws.name}`, `You are ${ws.role.toLowerCase()} here. Only this workspace's data is shown.`, 'info');
  };

  const refresh = useCallback(async () => {
    if (currentWsId) await loadWorkspace(currentWsId, demoMode, true);
  }, [currentWsId, demoMode, loadWorkspace]);

  /* Issues page (server pagination in API mode, local in demo) */
  useEffect(() => {
    if (screen !== 'app' || !currentWsId || view !== 'issues') return;
    let cancelled = false;
    (async () => {
      try {
        if (demoMode) {
          if (!cancelled) setIssuePage(demo.issuesPage(currentWsId, {
            q: filters.q || undefined, status: filters.status || undefined,
            priority: filters.priority || undefined,
            projectId: filters.projectId ? Number(filters.projectId) : undefined,
            assigneeId: filters.assigneeId ? Number(filters.assigneeId) : undefined,
            page, size: pageSize,
          }));
        } else {
          const res = await api.issues(currentWsId, {
            q: filters.q || undefined, status: filters.status || undefined,
            priority: filters.priority || undefined,
            projectId: filters.projectId || undefined,
            assigneeId: filters.assigneeId || undefined,
            page, size: pageSize,
          });
          if (!cancelled) setIssuePage(res);
        }
      } catch (e) {
        if (!cancelled) toast('Could not load issues', e instanceof Error ? e.message : undefined, 'err');
      }
    })();
    return () => { cancelled = true; };
  }, [screen, currentWsId, view, filters, page, demoMode, allIssues, toast]);

  /* ------------------------------- live updates ------------------------------ */
  const refreshRef = useRef(refresh);
  refreshRef.current = refresh;
  useEffect(() => {
    if (screen !== 'app' || demoMode || !currentWsId) { setLive(false); return; }
    let ws: WebSocket | null = null;
    let closed = false;
    let attempt = 0;
    let timer = 0;
    let debounce = 0;
    const connect = () => {
      try { ws = new WebSocket(wsUrl(currentWsId)); } catch { schedule(); return; }
      ws.onopen = () => { attempt = 0; setLive(true); };
      ws.onmessage = (ev) => {
        let msg = 'Your workspace was just updated.';
        try {
          const data = JSON.parse(String(ev.data));
          msg = data.message || data.detail || data.title || msg;
        } catch { /* plain text */ }
        toast('Live update', msg, 'info');
        window.clearTimeout(debounce);
        debounce = window.setTimeout(() => { void refreshRef.current(); }, 400);
      };
      ws.onclose = () => { setLive(false); schedule(); };
      ws.onerror = () => { try { ws?.close(); } catch { /* noop */ } };
    };
    const schedule = () => {
      if (closed) return;
      attempt += 1;
      timer = window.setTimeout(connect, Math.min(15000, 1000 * 2 ** attempt));
    };
    connect();
    return () => { closed = true; window.clearTimeout(timer); window.clearTimeout(debounce); try { ws?.close(); } catch { /* noop */ } setLive(false); };
  }, [screen, demoMode, currentWsId, toast]);

  /* ---------------------------------- auth ---------------------------------- */
  const enterDemo = () => {
    localStorage.setItem('taskflow_demo_active', '1');
    void bootstrap(true, demo.user());
    toast('Welcome to the live demo', 'Everything works — data stays in your browser.', 'info');
  };
  const exitDemo = () => {
    localStorage.removeItem('taskflow_demo_active');
    setDemoMode(false); setUser(null); setScreen('landing'); setDetail(null);
  };
  const handleLogin = async (email: string, password: string) => {
    setAuthBusy(true); setAuthError('');
    try {
      const u = await api.login(email, password);
      localStorage.removeItem('taskflow_demo_active');
      await bootstrap(false, u);
      toast(`Welcome back, ${u.name.split(' ')[0]}`);
    } catch (e) {
      if (e instanceof NetworkError && email.toLowerCase() === 'admin@taskflow.app') {
        toast('Server is asleep', 'Opening the live demo instead — same data, in your browser.', 'info');
        enterDemo();
      } else {
        setAuthError(e instanceof NetworkError
          ? 'Could not reach the server. It may be waking up — try again in a few seconds, or explore the live demo.'
          : e instanceof ApiError && e.status === 401
            ? 'That email and password do not match. Try the demo account below.'
            : e instanceof Error ? e.message : 'Login failed.');
      }
    } finally { setAuthBusy(false); }
  };
  const handleRegister = async (name: string, email: string, password: string) => {
    setAuthBusy(true); setAuthError('');
    try {
      const u = await api.register(name, email, password);
      localStorage.removeItem('taskflow_demo_active');
      await bootstrap(false, u);
      toast('Account created', 'Now create your first workspace.');
      setWorkspaceForm(true);
    } catch (e) {
      setAuthError(e instanceof NetworkError
        ? 'Could not reach the server. It may be waking up — try again in a few seconds, or explore the live demo.'
        : e instanceof Error ? e.message : 'Sign-up failed.');
    } finally { setAuthBusy(false); }
  };
  const logout = async () => {
    if (demoMode) { exitDemo(); return; }
    await api.logout();
    setUser(null); setScreen('landing'); setDetail(null); setShowUserMenu(false);
    toast('Logged out', 'See you soon.', 'info');
  };

  /* -------------------------------- mutations -------------------------------- */
  const guard = async (fn: () => Promise<void>, okTitle?: string) => {
    try { await fn(); if (okTitle) toast(okTitle); }
    catch (e) {
      toast('Something went wrong', e instanceof Error ? e.message : undefined, 'err');
      throw e;
    }
  };

  const createWorkspace = async (e: FormEvent) => {
    e.preventDefault();
    const name = newWorkspaceName.trim();
    if (!name) return;
    await guard(async () => {
      const ws = demoMode ? demo.createWorkspace(name) : await api.createWorkspace(name);
      setWorkspaceForm(false); setNewWorkspaceName('');
      const all = demoMode ? demo.workspaces() : await api.workspaces();
      setWorkspaces(all);
      setCurrentWsId(ws.id);
      localStorage.setItem('taskflow_workspace_id', String(ws.id));
      await loadWorkspace(ws.id, demoMode);
    }, `Workspace “${name}” created`);
  };

  const openIssue = async (issue: Issue) => {
    if (!currentWsId) return;
    try {
      const d = demoMode ? demo.issue(currentWsId, issue.id) : await api.issue(currentWsId, issue.id);
      if (d) setDetail(d);
    } catch (e) { toast('Could not open issue', e instanceof Error ? e.message : undefined, 'err'); }
  };
  const reloadDetail = async (id: number) => {
    if (!currentWsId) return;
    const d = demoMode ? demo.issue(currentWsId, id) : await api.issue(currentWsId, id);
    if (d) setDetail(d);
  };

  const createIssue = async (body: Partial<Issue>) => {
    if (!currentWsId) return;
    await guard(async () => {
      if (demoMode) demo.createIssue(currentWsId, body);
      else await api.createIssue(currentWsId, body);
      setIssueFormStatus(null);
      await refresh();
    }, 'Issue created');
  };

  const saveIssue = async (body: Partial<Issue> & { version?: number }) => {
    if (!currentWsId || !detail) return;
    try {
      if (demoMode) demo.updateIssue(currentWsId, detail.id, body);
      else await api.updateIssue(currentWsId, detail.id, body);
      toast('Issue saved');
      await refresh();
      await reloadDetail(detail.id);
    } catch (e) {
      if (e instanceof ApiError && e.status === 409) {
        toast('Someone else updated this', 'We refreshed it for you — please review and save again.', 'err');
        await refresh();
        await reloadDetail(detail.id);
      } else {
        toast('Could not save', e instanceof Error ? e.message : undefined, 'err');
      }
    }
  };

  const moveIssue = async (issue: Issue, status: Status) => {
    if (!currentWsId || issue.status === status) return;
    setAllIssues((list) => list.map((i) => (i.id === issue.id ? { ...i, status } : i)));
    try {
      if (demoMode) demo.updateIssue(currentWsId, issue.id, { status });
      else await api.updateIssue(currentWsId, issue.id, { status, version: issue.version });
      toast(`Moved to ${statusMeta(status).label}`, issue.title);
      await refresh();
    } catch (e) {
      if (e instanceof ApiError && e.status === 409) {
        toast('Someone else updated this', 'The board has been refreshed.', 'err');
      } else toast('Could not move issue', e instanceof Error ? e.message : undefined, 'err');
      await refresh();
    }
  };

  const deleteIssue = () => {
    if (!detail || !currentWsId) return;
    const target = detail;
    setConfirm({
      title: 'Delete this issue?',
      body: `“${target.title}” and its comments will be removed for everyone in this workspace.`,
      label: 'Delete issue',
      run: async () => {
        if (demoMode) demo.deleteIssue(currentWsId, target.id);
        else await api.deleteIssue(currentWsId, target.id);
        setDetail(null);
        await refresh();
        toast('Issue deleted');
      },
    });
  };

  const addComment = async (body: string) => {
    if (!currentWsId || !detail) return;
    await guard(async () => {
      if (demoMode) demo.addComment(currentWsId, detail.id, body);
      else await api.addComment(currentWsId, detail.id, body);
      await reloadDetail(detail.id);
      await refresh();
    });
  };

  const uploadAttachment = async (file: File) => {
    if (!currentWsId || !detail) return;
    await guard(async () => {
      if (demoMode) {
        const dataUrl = file.size <= 400 * 1024
          ? await new Promise<string>((resolve) => {
            const r = new FileReader();
            r.onload = () => resolve(String(r.result));
            r.onerror = () => resolve('');
            r.readAsDataURL(file);
          })
          : undefined;
        demo.addAttachment(currentWsId, detail.id, file, dataUrl || undefined);
      } else {
        await api.uploadAttachment(currentWsId, detail.id, file);
      }
      await reloadDetail(detail.id);
    }, `Attached ${file.name}`);
  };

  const downloadAttachment = async (attachmentId: number, fileName: string, dataUrl?: string) => {
    if (!currentWsId || !detail) return;
    if (demoMode) {
      if (dataUrl) {
        const a = document.createElement('a');
        a.href = dataUrl; a.download = fileName; a.click();
      } else toast('Demo file', 'This sample attachment has no real file behind it.', 'info');
      return;
    }
    try { await api.downloadAttachment(currentWsId, detail.id, attachmentId, fileName); }
    catch (e) { toast('Download failed', e instanceof Error ? e.message : undefined, 'err'); }
  };

  const saveProject = async (body: Partial<Project>) => {
    if (!currentWsId) return;
    await guard(async () => {
      if (projectForm && projectForm !== 'new') {
        if (demoMode) demo.updateProject(currentWsId, projectForm.id, body);
        else await api.updateProject(currentWsId, projectForm.id, body);
      } else if (demoMode) demo.createProject(currentWsId, body);
      else await api.createProject(currentWsId, body);
      setProjectForm(null);
      await refresh();
    }, projectForm && projectForm !== 'new' ? 'Project saved' : 'Project created');
  };

  const deleteProject = (p: Project) => {
    if (!currentWsId) return;
    setConfirm({
      title: `Delete “${p.name}”?`,
      body: 'The project and all its issues will be removed for everyone in this workspace.',
      label: 'Delete project',
      run: async () => {
        if (demoMode) demo.deleteProject(currentWsId, p.id);
        else await api.deleteProject(currentWsId, p.id);
        await refresh();
        toast('Project deleted');
      },
    });
  };

  const sendInvite = async (e: FormEvent) => {
    e.preventDefault();
    if (!currentWsId || !inviteEmail.trim()) return;
    setInviteBusy(true); setInviteResult(null);
    try {
      const res = demoMode
        ? demo.invite(currentWsId, inviteEmail.trim(), inviteRole)
        : await api.invite(currentWsId, inviteEmail.trim(), inviteRole);
      setInviteResult(res);
      setInviteEmail('');
      toast(res.status === 'ACCEPTED' ? 'Member added' : 'Invite created',
        res.status === 'ACCEPTED' ? `${res.email} is now in this workspace.` : 'Share the invite link below with them.');
      await refresh();
    } catch (err) {
      toast('Invite failed', err instanceof Error ? err.message : undefined, 'err');
    } finally { setInviteBusy(false); }
  };

  const changeRole = async (m: Member, role: Role) => {
    if (!currentWsId) return;
    await guard(async () => {
      if (demoMode) demo.changeRole(currentWsId, m.userId, role);
      else await api.changeRole(currentWsId, m.userId, role);
      await refresh();
    }, `${m.name} is now ${role.toLowerCase()}`);
  };

  const removeMember = (m: Member) => {
    if (!currentWsId) return;
    setConfirm({
      title: `Remove ${m.name}?`,
      body: 'They will lose access to this workspace right away. Their past comments stay.',
      label: 'Remove member',
      run: async () => {
        if (demoMode) demo.removeMember(currentWsId, m.userId);
        else await api.removeMember(currentWsId, m.userId);
        await refresh();
        toast(`${m.name} removed`);
      },
    });
  };

  const markRead = async (n: AppNotification) => {
    if (n.read) return;
    setNotifications((list) => list.map((x) => (x.id === n.id ? { ...x, read: true } : x)));
    try {
      if (demoMode) demo.markNotificationRead(n.id);
      else await api.markNotificationRead(n.id);
    } catch { /* cosmetic */ }
  };

  const copyText = async (text: string, label: string) => {
    try { await navigator.clipboard.writeText(text); toast(`${label} copied`); }
    catch { toast('Copy failed', 'Select the text and copy it manually.', 'err'); }
  };

  /* --------------------------------- derived --------------------------------- */
  const myIssues = useMemo(
    () => allIssues.filter((i) => i.assigneeId === user?.id && i.status !== 'DONE'),
    [allIssues, user],
  );
  const boardIssues = useMemo(
    () => (boardProject === '' ? allIssues : allIssues.filter((i) => i.projectId === boardProject)),
    [allIssues, boardProject],
  );

  const toastsEl = (
    <div className="toasts" aria-live="polite">
      {toasts.map((t) => (
        <div key={t.id} className={`toast toast-${t.kind}`}>
          <Icon name={t.kind === 'err' ? 'x' : t.kind === 'info' ? 'zap' : 'check'} size={16} />
          <div><strong>{t.title}</strong>{t.body && <p>{t.body}</p>}</div>
        </div>
      ))}
    </div>
  );

  if (screen === 'landing') {
    return (
      <>
        <Landing theme={theme} toggleTheme={toggleTheme}
          onStart={() => { setAuthMode('signup'); setScreen('auth'); }}
          onLogin={() => { setAuthMode('login'); setScreen('auth'); }}
          onDemo={enterDemo} />
        {toastsEl}
      </>
    );
  }
  if (screen === 'auth') {
    return (
      <>
        <Auth mode={authMode} setMode={setAuthMode} busy={authBusy} error={authError}
          onBack={() => setScreen('landing')} onDemo={enterDemo}
          onLogin={handleLogin} onRegister={handleRegister} />
        {toastsEl}
      </>
    );
  }

  /* ---------------------------------- views ---------------------------------- */
  const donut = () => {
    const total = Math.max(1, dashboard?.totalIssues ?? 0);
    const r = 54; const c = 2 * Math.PI * r;
    let offset = 0;
    return (
      <svg viewBox="0 0 140 140" className="donut" role="img" aria-label="Issues by status">
        <circle cx="70" cy="70" r={r} className="donut-track" />
        {STATUSES.map((s) => {
          const v = dashboard?.byStatus[s.value] ?? 0;
          const frac = v / total;
          const el = (
            <circle key={s.value} cx="70" cy="70" r={r} fill="none" stroke={s.color} strokeWidth="16"
              strokeDasharray={`${Math.max(0, frac * c - 3)} ${c}`}
              strokeDashoffset={-offset * c} transform="rotate(-90 70 70)" strokeLinecap="round" />
          );
          offset += frac;
          return el;
        })}
        <text x="70" y="66" textAnchor="middle" className="donut-num">{dashboard?.totalIssues ?? 0}</text>
        <text x="70" y="86" textAnchor="middle" className="donut-label">issues</text>
      </svg>
    );
  };

  const activityIcon = (action: string) =>
    action.includes('COMMENT') ? 'msg' : action.includes('MEMBER') || action.includes('ROLE') || action.includes('INVITE')
      ? 'users' : action.includes('DELETE') ? 'trash' : action.includes('PROJECT') ? 'folder' : 'pulse';

  const dashboardView = (
    <>
      <div className="page-head">
        <div>
          <h2>Good to see you, {user?.name.split(' ')[0]} 👋</h2>
          <p className="muted">Here is what is happening in {currentWs?.name}.</p>
        </div>
        <button className="btn btn-primary" onClick={() => setIssueFormStatus('TODO')} disabled={!projects.length}>
          <Icon name="plus" size={16} /> New issue
        </button>
      </div>
      <div className="stat-grid">
        {[
          ['folder', 'Projects', dashboard?.totalProjects ?? 0, '#e04a1f', () => setView('projects')],
          ['list', 'Open issues', dashboard?.openIssues ?? 0, '#ff8a3d', () => setView('issues')],
          ['check', 'Done', dashboard?.doneIssues ?? 0, '#00c48c', () => setView('board')],
          ['clock', 'Overdue', dashboard?.overdueIssues ?? 0, '#ff5470', () => setView('issues')],
        ].map(([icon, label, value, color, go]) => (
          <button className="stat glass" key={label as string} onClick={go as () => void}>
            <span className="stat-icon" style={{ color: color as string, background: `${color}1c` }}>
              <Icon name={icon as string} size={20} />
            </span>
            <strong>{value as number}</strong><span className="muted">{label as string}</span>
          </button>
        ))}
      </div>
      <div className="dash-grid">
        <section className="panel glass">
          <h3>Issues by status</h3>
          <div className="donut-wrap">
            {donut()}
            <ul className="legend">
              {STATUSES.map((s) => (
                <li key={s.value}><i className="dot" style={{ background: s.color }} />{s.label}
                  <strong>{dashboard?.byStatus[s.value] ?? 0}</strong></li>
              ))}
            </ul>
          </div>
          <h3 className="panel-sub">By priority</h3>
          {PRIORITIES.map((p) => {
            const v = dashboard?.byPriority[p.value] ?? 0;
            const max = Math.max(1, ...PRIORITIES.map((x) => dashboard?.byPriority[x.value] ?? 0));
            return (
              <div className="bar-row" key={p.value}>
                <span>{p.label}</span>
                <span className="bar"><i style={{ width: `${(v / max) * 100}%`, background: p.color }} /></span>
                <strong>{v}</strong>
              </div>
            );
          })}
        </section>
        <section className="panel glass">
          <h3>Assigned to me</h3>
          {myIssues.length ? myIssues.slice(0, 6).map((i) => (
            <button className="mini-issue" key={i.id} onClick={() => void openIssue(i)}>
              <span className="issue-key">{i.projectKey}-{i.id}</span>
              <span className="mini-issue-title">{i.title}</span>
              <StatusPill status={i.status} />
            </button>
          )) : <Empty icon="check" title="All clear" sub="Nothing is assigned to you right now. Nice." />}
        </section>
        <section className="panel glass">
          <h3>Recent activity</h3>
          {(dashboard?.recentActivity ?? activity).slice(0, 7).map((a) => (
            <div className="activity-row" key={a.id}>
              <span className="activity-icon"><Icon name={activityIcon(a.action)} size={15} /></span>
              <p><strong>{a.actorName ?? 'Someone'}</strong> {a.detail ?? a.action.replace(/_/g, ' ').toLowerCase()}
                <span className="muted small"> · {timeAgo(a.createdAt)}</span></p>
            </div>
          ))}
          {!activity.length && <p className="muted">No activity yet. Create an issue to get started.</p>}
        </section>
      </div>
    </>
  );

  const boardView = (
    <>
      <div className="page-head">
        <div><h2>Board</h2><p className="muted">Drag a card to move it. Everyone sees the change live.</p></div>
        <div className="page-head-actions">
          <select className="select-inline" value={boardProject} aria-label="Filter by project"
            onChange={(e) => setBoardProject(e.target.value === '' ? '' : Number(e.target.value))}>
            <option value="">All projects</option>
            {projects.map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
          </select>
          <button className="btn btn-primary" onClick={() => setIssueFormStatus('TODO')} disabled={!projects.length}>
            <Icon name="plus" size={16} /> New issue
          </button>
        </div>
      </div>
      {!projects.length
        ? <Empty icon="folder" title="No projects yet" sub="Create your first project, then add issues to the board."
            action={<button className="btn btn-primary" onClick={() => setProjectForm('new')}>Create project</button>} />
        : (
          <div className="board">
            {STATUSES.map((s) => {
              const col = boardIssues.filter((i) => i.status === s.value);
              return (
                <section key={s.value} className={`board-col ${dragOver === s.value ? 'drag-over' : ''}`}
                  onDragOver={(e) => { e.preventDefault(); setDragOver(s.value); }}
                  onDragLeave={() => setDragOver(null)}
                  onDrop={(e) => {
                    e.preventDefault(); setDragOver(null);
                    if (dragIssue) void moveIssue(dragIssue, s.value);
                    setDragIssue(null);
                  }}>
                  <header>
                    <i className="dot" style={{ background: s.color }} /><strong>{s.label}</strong>
                    <span className="count-badge">{col.length}</span>
                    <span className="spacer" />
                    <button className="icon-btn small" aria-label={`Add issue to ${s.label}`}
                      onClick={() => setIssueFormStatus(s.value)}><Icon name="plus" size={15} /></button>
                  </header>
                  <div className="board-cards">
                    {col.map((i) => (
                      <IssueCard key={i.id} issue={i} onOpen={(x) => void openIssue(x)} onDragStart={setDragIssue} />
                    ))}
                    {!col.length && <p className="col-empty">Nothing here.<br />Drag a card in, or tap +.</p>}
                  </div>
                </section>
              );
            })}
          </div>
        )}
    </>
  );

  const issuesView = (
    <>
      <div className="page-head">
        <div><h2>Issues</h2><p className="muted">Search and filter everything in {currentWs?.name}.</p></div>
        <button className="btn btn-primary" onClick={() => setIssueFormStatus('TODO')} disabled={!projects.length}>
          <Icon name="plus" size={16} /> New issue
        </button>
      </div>
      <div className="filter-bar glass">
        <label className="search-box"><Icon name="search" size={16} />
          <input placeholder="Search issues…" value={filters.q}
            onChange={(e) => { setFilters({ ...filters, q: e.target.value }); setPage(0); }} />
        </label>
        <select value={filters.status} aria-label="Status filter"
          onChange={(e) => { setFilters({ ...filters, status: e.target.value }); setPage(0); }}>
          <option value="">All statuses</option>
          {STATUSES.map((s) => <option key={s.value} value={s.value}>{s.label}</option>)}
        </select>
        <select value={filters.priority} aria-label="Priority filter"
          onChange={(e) => { setFilters({ ...filters, priority: e.target.value }); setPage(0); }}>
          <option value="">All priorities</option>
          {PRIORITIES.map((p) => <option key={p.value} value={p.value}>{p.label}</option>)}
        </select>
        <select value={filters.projectId} aria-label="Project filter"
          onChange={(e) => { setFilters({ ...filters, projectId: e.target.value }); setPage(0); }}>
          <option value="">All projects</option>
          {projects.map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
        </select>
        <select value={filters.assigneeId} aria-label="Assignee filter"
          onChange={(e) => { setFilters({ ...filters, assigneeId: e.target.value }); setPage(0); }}>
          <option value="">Anyone</option>
          {members.map((m) => <option key={m.userId} value={m.userId}>{m.name}</option>)}
        </select>
      </div>
      <div className="panel glass table-panel">
        {issuePage?.content.length ? (
          <table className="table">
            <thead><tr><th>Issue</th><th>Status</th><th>Priority</th><th>Assignee</th><th>Due</th></tr></thead>
            <tbody>
              {issuePage.content.map((i) => (
                <tr key={i.id} onClick={() => void openIssue(i)}>
                  <td>
                    <span className="issue-key">{i.projectKey}-{i.id}</span>
                    <strong className="table-title">{i.title}</strong>
                    <LabelChips labels={i.labels} />
                  </td>
                  <td><StatusPill status={i.status} /></td>
                  <td><PriorityPill priority={i.priority} /></td>
                  <td><span className="assignee-cell"><Avatar name={i.assigneeName} size={24} />{i.assigneeName ?? 'Unassigned'}</span></td>
                  <td className={isOverdue(i) ? 'overdue' : ''}>{i.dueDate ? fmtDate(i.dueDate) : '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        ) : <Empty icon="search" title="No issues match" sub="Try a different search or clear the filters." />}
        {issuePage && issuePage.totalPages > 1 && (
          <div className="pagination">
            <button className="btn btn-glass btn-sm" disabled={page <= 0} onClick={() => setPage(page - 1)}>← Previous</button>
            <span className="muted">Page {page + 1} of {issuePage.totalPages} · {issuePage.totalElements} issues</span>
            <button className="btn btn-glass btn-sm" disabled={page >= issuePage.totalPages - 1}
              onClick={() => setPage(page + 1)}>Next →</button>
          </div>
        )}
      </div>
    </>
  );

  const projectsView = (
    <>
      <div className="page-head">
        <div><h2>Projects</h2><p className="muted">Each project groups related issues.</p></div>
        {myRole !== 'MEMBER' && (
          <button className="btn btn-primary" onClick={() => setProjectForm('new')}>
            <Icon name="plus" size={16} /> New project
          </button>
        )}
      </div>
      {projects.length ? (
        <div className="project-grid">
          {projects.map((p) => {
            const total = p.issueCount ?? allIssues.filter((i) => i.projectId === p.id).length;
            const open = p.openIssueCount ?? allIssues.filter((i) => i.projectId === p.id && i.status !== 'DONE').length;
            const done = Math.max(0, total - open);
            const pct = total ? Math.round((done / total) * 100) : 0;
            return (
              <article className="project-card glass" key={p.id} style={{ ['--pc' as string]: p.color }}>
                <div className="project-top">
                  <span className="project-badge" style={{ background: p.color }}>{p.key}</span>
                  <span className="spacer" />
                  {myRole !== 'MEMBER' && (
                    <>
                      <button className="icon-btn small" aria-label={`Edit ${p.name}`} onClick={() => setProjectForm(p)}><Icon name="edit" size={15} /></button>
                      <button className="icon-btn small danger" aria-label={`Delete ${p.name}`} onClick={() => deleteProject(p)}><Icon name="trash" size={15} /></button>
                    </>
                  )}
                </div>
                <h3>{p.name}</h3>
                <p className="muted">{p.description || 'No description yet.'}</p>
                <div className="progress"><i style={{ width: `${pct}%`, background: p.color }} /></div>
                <p className="muted small">{done} of {total} done · {open} open · {pct}%</p>
                <button className="btn btn-glass btn-sm" onClick={() => { setBoardProject(p.id); setView('board'); }}>
                  Open board <Icon name="arrow" size={14} />
                </button>
              </article>
            );
          })}
        </div>
      ) : (
        <Empty icon="folder" title="No projects yet"
          sub={myRole === 'MEMBER' ? 'Ask an Admin or Manager to create the first project.' : 'Create your first project to start adding issues.'}
          action={myRole !== 'MEMBER'
            ? <button className="btn btn-primary" onClick={() => setProjectForm('new')}>Create project</button> : undefined} />
      )}
    </>
  );

  const membersView = (
    <>
      <div className="page-head">
        <div><h2>Members</h2><p className="muted">People in {currentWs?.name} and what they can do.</p></div>
        <span className="pill role-pill">You are {myRole}</span>
      </div>
      <div className="members-grid">
        <section className="panel glass">
          <h3>Team ({members.length})</h3>
          {members.map((m) => (
            <div className="member-row" key={m.userId}>
              <Avatar name={m.name} size={38} />
              <div className="member-info">
                <strong>{m.name}{m.userId === user?.id && <span className="muted"> (you)</span>}</strong>
                <span className="muted small">{m.email}</span>
              </div>
              {myRole === 'ADMIN' && m.userId !== user?.id ? (
                <>
                  <select className="select-inline" value={m.role} aria-label={`Role for ${m.name}`}
                    onChange={(e) => void changeRole(m, e.target.value as Role)}>
                    <option value="ADMIN">Admin</option>
                    <option value="MANAGER">Manager</option>
                    <option value="MEMBER">Member</option>
                  </select>
                  <button className="icon-btn danger" aria-label={`Remove ${m.name}`} onClick={() => removeMember(m)}>
                    <Icon name="trash" size={16} />
                  </button>
                </>
              ) : (
                <span className={`pill role-${m.role.toLowerCase()}`}>{m.role}</span>
              )}
            </div>
          ))}
          {myRole === 'MEMBER' && (
            <p className="note"><Icon name="lock" size={15} /> You are a Member in this workspace, so roles and invites are read-only. Ask an Admin if you need a change.</p>
          )}
        </section>
        {myRole !== 'MEMBER' && (
          <section className="panel glass">
            <h3><Icon name="mail" size={17} /> Invite someone</h3>
            <p className="muted">They will get an invite for this workspace only — never access to your other workspaces.</p>
            <form className="form" onSubmit={sendInvite}>
              <label>Email<input required type="email" value={inviteEmail}
                onChange={(e) => setInviteEmail(e.target.value)} placeholder="teammate@company.com" /></label>
              <label>Role
                <select value={inviteRole} onChange={(e) => setInviteRole(e.target.value as Role)}>
                  <option value="MEMBER">Member — gets work done</option>
                  <option value="MANAGER">Manager — runs projects</option>
                  {myRole === 'ADMIN' && <option value="ADMIN">Admin — runs the workspace</option>}
                </select>
              </label>
              <button className="btn btn-primary" disabled={inviteBusy}>{inviteBusy ? 'Sending…' : 'Send invite'}</button>
            </form>
            {inviteResult && inviteResult.status !== 'ACCEPTED' && inviteResult.token && (
              <div className="invite-result">
                <p><strong>Invite ready for {inviteResult.email}</strong>
                  <span className="muted small"> · {inviteResult.status}{inviteResult.expiresAt ? ` · expires ${fmtDate(inviteResult.expiresAt)}` : ''}</span></p>
                <div className="copy-row">
                  <code>{`${window.location.origin}/?invite=${inviteResult.token}`}</code>
                  <button className="icon-btn" aria-label="Copy invite link"
                    onClick={() => void copyText(`${window.location.origin}/?invite=${inviteResult.token}`, 'Invite link')}>
                    <Icon name="copy" size={16} />
                  </button>
                </div>
                <p className="muted small">Share this link with them. They log in (or sign up) and the invite is accepted automatically.</p>
              </div>
            )}
            {inviteResult && inviteResult.status === 'ACCEPTED' && (
              <p className="note"><Icon name="check" size={15} /> {inviteResult.email} already had an account, so they were added straight away.</p>
            )}
          </section>
        )}
      </div>
    </>
  );

  const activityView = (
    <>
      <div className="page-head">
        <div><h2>Activity</h2><p className="muted">A full audit trail for {currentWs?.name} — who did what, and when.</p></div>
      </div>
      <section className="panel glass">
        {activity.length ? activity.map((a) => (
          <div className="activity-row" key={a.id}>
            <span className="activity-icon"><Icon name={activityIcon(a.action)} size={15} /></span>
            <Avatar name={a.actorName} size={30} />
            <p><strong>{a.actorName ?? 'Someone'}</strong> {a.detail ?? a.action.replace(/_/g, ' ').toLowerCase()}
              <span className="muted small"> · {a.action.replace(/_/g, ' ')} · {timeAgo(a.createdAt)}</span></p>
          </div>
        )) : <Empty icon="pulse" title="No activity yet" sub="Actions in this workspace will appear here." />}
      </section>
    </>
  );

  return (
    <div className="shell">
      <aside className={`sidebar ${sidebarOpen ? 'open' : ''}`}>
        <div className="sidebar-top">
          <Logo />
          <button className="icon-btn sidebar-close" onClick={() => setSidebarOpen(false)} aria-label="Close menu"><Icon name="x" /></button>
        </div>
        <div className="ws-switcher">
          <label className="muted small" htmlFor="ws-select">Workspace</label>
          <div className="ws-row">
            <select id="ws-select" value={currentWsId ?? ''} disabled={!workspaces.length}
              onChange={(e) => void switchWorkspace(Number(e.target.value))}>
              {workspaces.map((w) => <option key={w.id} value={w.id}>{w.name}</option>)}
              {!workspaces.length && <option value="">No workspace yet</option>}
            </select>
            <button className="icon-btn" aria-label="Create workspace" onClick={() => setWorkspaceForm(true)}>
              <Icon name="plus" size={16} />
            </button>
          </div>
          {currentWs && (
            <p className="muted small ws-meta">
              <span className={`pill role-${myRole.toLowerCase()}`}>{myRole}</span>
              {currentWs.memberCount ?? members.length} members · {currentWs.projectCount ?? projects.length} projects
            </p>
          )}
        </div>
        <nav className="side-nav">
          {NAV.map((n) => (
            <button key={n.view} className={view === n.view ? 'active' : ''}
              onClick={() => { setView(n.view); setSidebarOpen(false); }}>
              <Icon name={n.icon} size={18} />{n.label}
              {n.view === 'issues' && !!dashboard?.openIssues && <span className="count-badge">{dashboard.openIssues}</span>}
            </button>
          ))}
        </nav>
        <div className="sidebar-foot">
          <div className="live-status">
            <i className={`live-dot ${demoMode || live ? '' : 'off'}`} />
            {demoMode ? 'Demo mode' : live ? 'Live updates on' : 'Reconnecting…'}
          </div>
          <button className="side-user" onClick={() => void logout()}>
            <Avatar name={user?.name} size={32} />
            <span><strong>{user?.name}</strong><small>{user?.email}</small></span>
            <Icon name="logout" size={16} />
          </button>
        </div>
      </aside>
      {sidebarOpen && <div className="sidebar-scrim" onClick={() => setSidebarOpen(false)} />}

      <main className="main">
        <header className="topbar glass">
          <button className="icon-btn menu-btn" onClick={() => setSidebarOpen(true)} aria-label="Open menu"><Icon name="menu" /></button>
          <form className="top-search" onSubmit={(e) => {
            e.preventDefault();
            setFilters((f) => ({ ...f, q: globalSearch }));
            setPage(0); setView('issues');
          }}>
            <Icon name="search" size={16} />
            <input placeholder="Search issues…" value={globalSearch} onChange={(e) => setGlobalSearch(e.target.value)} />
          </form>
          <span className="spacer" />
          <span className="live-indicator" title={demoMode ? 'Demo mode' : live ? 'Live updates connected' : 'Live updates reconnecting'}>
            <i className={`live-dot ${demoMode || live ? '' : 'off'}`} />
            <span className="live-label">{demoMode ? 'Demo' : live ? 'Live' : 'Offline'}</span>
          </span>
          <button className="icon-btn" onClick={toggleTheme} aria-label="Toggle theme">
            <Icon name={theme === 'dark' ? 'sun' : 'moon'} />
          </button>
          <div className="dropdown-wrap">
            <button className="icon-btn" aria-label="Notifications"
              onClick={() => { setShowNotifications(!showNotifications); setShowUserMenu(false); }}>
              <Icon name="bell" />
              {!!unread && <span className="badge">{unread}</span>}
            </button>
            {showNotifications && (
              <div className="dropdown glass">
                <h4>Notifications</h4>
                {notifications.length ? notifications.map((n) => (
                  <button key={n.id} className={`notif ${n.read ? '' : 'unread'}`} onClick={() => void markRead(n)}>
                    <i className="dot" style={{ background: n.read ? 'transparent' : '#ff5c39' }} />
                    <span><strong>{n.title}</strong>{n.body && <small>{n.body}</small>}
                      <small className="muted">{timeAgo(n.createdAt)}</small></span>
                  </button>
                )) : <p className="muted small">Nothing new. You are all caught up.</p>}
              </div>
            )}
          </div>
          <div className="dropdown-wrap">
            <button className="avatar-btn" aria-label="Account menu"
              onClick={() => { setShowUserMenu(!showUserMenu); setShowNotifications(false); }}>
              <Avatar name={user?.name} size={34} />
            </button>
            {showUserMenu && (
              <div className="dropdown glass dropdown-user">
                <p><strong>{user?.name}</strong><small className="muted">{user?.email}</small></p>
                <button onClick={toggleTheme}><Icon name={theme === 'dark' ? 'sun' : 'moon'} size={16} /> {theme === 'dark' ? 'Light theme' : 'Dark theme'}</button>
                <button onClick={() => void logout()}><Icon name="logout" size={16} /> {demoMode ? 'Exit demo' : 'Log out'}</button>
              </div>
            )}
          </div>
        </header>

        {demoMode && (
          <div className="demo-banner">
            <Icon name="eye" size={16} />
            <span><strong>Demo mode</strong> — data stays in your browser. Drag cards, comment, invite, switch workspaces.</span>
            <span className="spacer" />
            <button className="btn btn-glass btn-sm" onClick={() => {
              resetDemo();
              void bootstrap(true, demo.user());
              toast('Demo reset', 'Fresh sample data loaded.', 'info');
            }}>Reset demo</button>
            <button className="btn btn-primary btn-sm" onClick={exitDemo}>Exit demo</button>
          </div>
        )}

        <div className="page">
          {loadError ? (
            <div className="panel glass error-panel">
              <Empty icon="zap" title="We hit a snag" sub={loadError}
                action={(
                  <div className="row-actions">
                    <button className="btn btn-primary" onClick={() => { if (user) void bootstrap(demoMode, user, currentWsId ?? undefined); }}>Retry</button>
                    {!demoMode && <button className="btn btn-glass" onClick={enterDemo}>Explore live demo</button>}
                  </div>
                )} />
            </div>
          ) : loading ? <Skeleton />
            : !currentWs ? (
              <div className="panel glass">
                <Empty icon="layers" title="Create your first workspace"
                  sub="A workspace is your company's private space for projects and issues."
                  action={<button className="btn btn-primary" onClick={() => setWorkspaceForm(true)}>Create workspace</button>} />
              </div>
            ) : (
              <>
                {view === 'dashboard' && dashboardView}
                {view === 'board' && boardView}
                {view === 'issues' && issuesView}
                {view === 'projects' && projectsView}
                {view === 'members' && membersView}
                {view === 'activity' && activityView}
              </>
            )}
        </div>
      </main>

      {detail && (
        <IssueDetailDrawer detail={detail} members={members} labels={labels} projects={projects}
          canDelete={myRole !== 'MEMBER' || detail.reporterId === user?.id}
          onClose={() => setDetail(null)} onSave={saveIssue} onDelete={deleteIssue}
          onComment={addComment} onUpload={uploadAttachment} onDownload={downloadAttachment} />
      )}
      {issueFormStatus && (
        <IssueForm projects={projects} members={members} labels={labels} initialStatus={issueFormStatus}
          onClose={() => setIssueFormStatus(null)} onSubmit={createIssue} />
      )}
      {projectForm && (
        <ProjectForm initial={projectForm === 'new' ? null : projectForm}
          onClose={() => setProjectForm(null)} onSubmit={saveProject} />
      )}
      {workspaceForm && (
        <Modal title="Create a workspace" sub="Your company's private space. You will be its Admin." onClose={() => setWorkspaceForm(false)}>
          <form className="form" onSubmit={createWorkspace}>
            <label>Workspace name
              <input required autoFocus value={newWorkspaceName} onChange={(e) => setNewWorkspaceName(e.target.value)}
                placeholder="e.g. Acme Product" />
            </label>
            <p className="muted small">Only people you invite can see this workspace. Your other workspaces stay completely separate.</p>
            <div className="modal-actions">
              <button type="button" className="btn btn-ghost" onClick={() => setWorkspaceForm(false)}>Cancel</button>
              <button className="btn btn-primary" disabled={!newWorkspaceName.trim()}>Create workspace</button>
            </div>
          </form>
        </Modal>
      )}
      {confirm && (
        <Modal title={confirm.title} onClose={() => setConfirm(null)}>
          <p className="muted">{confirm.body}</p>
          <div className="modal-actions">
            <button className="btn btn-ghost" onClick={() => setConfirm(null)}>Keep it</button>
            <button className="btn btn-danger" onClick={async () => {
              const run = confirm.run;
              setConfirm(null);
              try { await run(); } catch (e) { toast('Something went wrong', e instanceof Error ? e.message : undefined, 'err'); }
            }}>{confirm.label}</button>
          </div>
        </Modal>
      )}
      {toastsEl}
    </div>
  );
}
