import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Activity,
  AlertCircle,
  BrainCircuit,
  CheckCircle2,
  ClipboardList,
  Code2,
  Database,
  Save,
  Settings,
  Shield,
  Users,
} from 'lucide-react';
import { Navbar } from '../components/Navbar';
import { adminService } from '../services/adminService';
import { extractApiError } from '../services/apiClient';
import {
  AdminDashboardData,
  AdminUserItem,
  SystemSettingsData,
} from '../types/admin';
import { ExamPack } from '../types/exam';

export const AdminDashboardPage: React.FC = () => {
  const [dashboard, setDashboard] = useState<AdminDashboardData | null>(null);
  const [users, setUsers] = useState<AdminUserItem[]>([]);
  const [packs, setPacks] = useState<ExamPack[]>([]);
  const [settings, setSettings] = useState<SystemSettingsData | null>(null);

  const [tab, setTab] = useState<'overview' | 'users' | 'exams' | 'settings' | 'logs'>('overview');
  const [editingPack, setEditingPack] = useState<ExamPack | null>(null);
  const [savingMsg, setSavingMsg] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const loadAll = useCallback(async () => {
    setError(null);
    try {
      const [d, u, p, s] = await Promise.all([
        adminService.getDashboard(),
        adminService.listUsers(),
        adminService.listExamPacks(),
        adminService.getSettings(),
      ]);
      setDashboard(d);
      setUsers(u);
      setPacks(p);
      setSettings(s);
    } catch (err) {
      setError(extractApiError(err).message);
    }
  }, []);

  useEffect(() => {
    void loadAll();
  }, [loadAll]);

  const handleUserToggle = async (u: AdminUserItem, changes: { enabled?: boolean; role?: 'ROLE_CANDIDATE' | 'ROLE_ADMIN' }) => {
    setError(null);
    try {
      await adminService.updateUser(u.id, changes);
      setSavingMsg(`Updated user ${u.email}.`);
      await loadAll();
    } catch (err) {
      setError(extractApiError(err).message);
    }
  };

  const handleSaveSettings = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!settings) return;
    setError(null);
    try {
      const updated = await adminService.updateSettings(settings);
      setSettings(updated);
      setSavingMsg('System settings & API governance thresholds saved.');
      await loadAll();
    } catch (err) {
      setError(extractApiError(err).message);
    }
  };

  const handleSavePack = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!editingPack) return;
    setError(null);
    try {
      await adminService.updateExamPack(editingPack.id, {
        totalDurationMinutes: editingPack.totalDurationMinutes,
        examMode: editingPack.examMode,
        sectionNavigationLocked: editingPack.sectionNavigationLocked,
        shuffleOptions: editingPack.shuffleOptions,
        negativeMarkingEnabled: editingPack.negativeMarkingEnabled,
        active: true,
        sections: editingPack.sections.map((s) => ({
          sectionId: s.id,
          questionCount: s.questionCount,
          durationMinutes: s.durationMinutes,
          marksPerQuestion: s.marksPerQuestion,
          negativeMarksPerQuestion: s.negativeMarksPerQuestion,
        })),
      });
      setSavingMsg(`Saved configuration for ${editingPack.title}.`);
      setEditingPack(null);
      await loadAll();
    } catch (err) {
      setError(extractApiError(err).message);
    }
  };

  return (
    <div className="min-h-screen bg-canvas">
      <Navbar />

      <main className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
        <div className="flex flex-wrap items-center justify-between gap-4 border-b border-borderSubtle pb-6">
          <div>
            <p className="font-mono text-xs uppercase tracking-wider text-indigo-400">
              Platform Administration · Phase 8
            </p>
            <h1 className="mt-1 text-2xl font-bold text-white">Admin Governance Console</h1>
            <p className="mt-1 text-sm text-slate-400">
              Manage users, exam timers & marks, API quotas, coding monitoring, and security audit logs.
            </p>
          </div>
          <div className="flex gap-2">
            <Link to="/admin/questions" className="btn-secondary text-xs">
              <Database className="h-4 w-4" />
              Question Bank
            </Link>
            <Link to="/admin/ai" className="btn-primary text-xs">
              <BrainCircuit className="h-4 w-4" />
              AI Engine
            </Link>
          </div>
        </div>

        {/* Navigation Tabs */}
        <div className="mt-6 flex flex-wrap gap-2 border-b border-borderSubtle pb-3">
          {(
            [
              ['overview', 'Overview', Activity],
              ['users', 'Users', Users],
              ['exams', 'Exam Packs & Timers', ClipboardList],
              ['settings', 'API & Pool Settings', Settings],
              ['logs', 'Coding Monitor & Audit Logs', Shield],
            ] as const
          ).map(([key, label, Icon]) => (
            <button
              key={key}
              type="button"
              onClick={() => setTab(key)}
              className={tab === key ? 'btn-primary px-3.5 py-2 text-xs' : 'btn-secondary px-3.5 py-2 text-xs'}
            >
              <Icon className="h-3.5 w-3.5" />
              {label}
            </button>
          ))}
        </div>

        {error && (
          <div className="mt-4 flex items-center gap-2 rounded-lg border border-rose-500/40 bg-rose-500/10 p-3 text-xs text-rose-200">
            <AlertCircle className="h-4 w-4 shrink-0" />
            <span>{error}</span>
          </div>
        )}

        {savingMsg && (
          <div className="mt-4 flex items-center gap-2 rounded-lg border border-emerald-500/40 bg-emerald-500/10 p-3 text-xs text-emerald-200">
            <CheckCircle2 className="h-4 w-4 shrink-0" />
            <span>{savingMsg}</span>
          </div>
        )}

        {tab === 'overview' && dashboard && (
          <div className="mt-6 space-y-6">
            <section className="grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
              <div className="card-panel p-5">
                <span className="text-xs text-slate-400">Registered Users</span>
                <p className="mt-2 text-2xl font-bold text-white">{dashboard.totalUsers}</p>
                <p className="mt-1 text-xs text-slate-400">{dashboard.activeUsers} active</p>
              </div>
              <div className="card-panel p-5">
                <span className="text-xs text-slate-400">Exam Attempts</span>
                <p className="mt-2 text-2xl font-bold text-indigo-300">{dashboard.totalExamAttempts}</p>
                <p className="mt-1 text-xs text-slate-400">{dashboard.submittedAttempts} submitted</p>
              </div>
              <div className="card-panel p-5">
                <span className="text-xs text-slate-400">Question Bank</span>
                <p className="mt-2 text-2xl font-bold text-emerald-300">{dashboard.approvedQuestions}</p>
                <p className="mt-1 text-xs text-slate-400">{dashboard.pendingQuestions} pending review</p>
              </div>
              <div className="card-panel p-5">
                <span className="text-xs text-slate-400">Coding Submissions</span>
                <p className="mt-2 text-2xl font-bold text-white">{dashboard.totalCodingSubmissions}</p>
                <p className="mt-1 text-xs text-slate-400">{dashboard.acceptedCodingSubmissions} accepted</p>
              </div>
              <div className="card-panel p-5">
                <span className="text-xs text-slate-400">Gemini API Usage</span>
                <p className="mt-2 text-2xl font-bold text-amber-300">
                  {dashboard.geminiRequestsToday} / {dashboard.dailyGeminiLimit}
                </p>
                <p className="mt-1 text-xs text-slate-400">Today's quota</p>
              </div>
            </section>
          </div>
        )}

        {tab === 'users' && (
          <div className="card-panel mt-6 overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead className="border-b border-borderSubtle bg-canvas/80 text-slate-400">
                  <tr>
                    <th className="px-4 py-3">User</th>
                    <th className="px-4 py-3">Role</th>
                    <th className="px-4 py-3">Status</th>
                    <th className="px-4 py-3">Joined</th>
                    <th className="px-4 py-3 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-borderSubtle">
                  {users.map((u) => (
                    <tr key={u.id} className="text-slate-200">
                      <td className="px-4 py-3">
                        <p className="font-semibold text-white">{u.fullName}</p>
                        <p className="font-mono text-slate-400">{u.email}</p>
                      </td>
                      <td className="px-4 py-3 font-mono">{u.role}</td>
                      <td className="px-4 py-3">
                        <span
                          className={`rounded border px-2 py-0.5 font-mono text-[11px] ${
                            u.enabled
                              ? 'border-emerald-500/30 bg-emerald-500/10 text-emerald-300'
                              : 'border-rose-500/30 bg-rose-500/10 text-rose-300'
                          }`}
                        >
                          {u.enabled ? 'ACTIVE' : 'DISABLED'}
                        </span>
                      </td>
                      <td className="px-4 py-3 text-slate-400">
                        {new Date(u.createdAt).toLocaleDateString()}
                      </td>
                      <td className="px-4 py-3 text-right">
                        <div className="flex justify-end gap-2">
                          <button
                            type="button"
                            onClick={() =>
                              void handleUserToggle(u, {
                                role: u.role === 'ROLE_ADMIN' ? 'ROLE_CANDIDATE' : 'ROLE_ADMIN',
                              })
                            }
                            className="btn-secondary px-2.5 py-1 text-[11px]"
                          >
                            {u.role === 'ROLE_ADMIN' ? 'Make Candidate' : 'Promote Admin'}
                          </button>
                          <button
                            type="button"
                            onClick={() => void handleUserToggle(u, { enabled: !u.enabled })}
                            className="btn-secondary px-2.5 py-1 text-[11px]"
                          >
                            {u.enabled ? 'Disable' : 'Enable'}
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}

        {tab === 'exams' && (
          <div className="mt-6 grid gap-5 md:grid-cols-2">
            {packs.map((p) => (
              <div key={p.id} className="card-panel p-5 text-xs">
                <div className="flex items-center justify-between">
                  <h2 className="text-base font-bold text-white">{p.title}</h2>
                  <button
                    type="button"
                    onClick={() => setEditingPack(JSON.parse(JSON.stringify(p)))}
                    className="btn-secondary px-3 py-1 text-[11px]"
                  >
                    Configure
                  </button>
                </div>
                <p className="mt-1 text-slate-400">
                  {p.totalDurationMinutes} mins · Section lock:{' '}
                  {p.sectionNavigationLocked ? 'ON' : 'OFF'} · Negative marking:{' '}
                  {p.negativeMarkingEnabled ? 'ON' : 'OFF'}
                </p>
                <ul className="mt-3 space-y-1 text-slate-300">
                  {p.sections.map((s) => (
                    <li key={s.id} className="flex justify-between font-mono text-[11px]">
                      <span>{s.title}</span>
                      <span>
                        {s.questionCount}q · {s.durationMinutes}m · {s.marksPerQuestion}m/q
                      </span>
                    </li>
                  ))}
                </ul>
              </div>
            ))}
          </div>
        )}

        {tab === 'settings' && settings && (
          <form onSubmit={handleSaveSettings} className="card-panel mt-6 max-w-2xl space-y-4 p-6 text-xs">
            <h2 className="text-base font-bold text-white">AI Cost & Question Pool Settings</h2>

            <div>
              <label className="mb-1 block text-slate-300">
                Minimum Available Questions Per Section & Difficulty
              </label>
              <input
                type="number"
                min={1}
                max={500}
                value={settings.minQuestionsPerSectionDifficulty}
                onChange={(e) =>
                  setSettings({
                    ...settings,
                    minQuestionsPerSectionDifficulty: Number(e.target.value),
                  })
                }
                className="input-field"
              />
            </div>

            <div>
              <label className="mb-1 block text-slate-300">Daily Gemini API Request Limit</label>
              <input
                type="number"
                min={0}
                max={10000}
                value={settings.dailyGeminiRequestLimit}
                onChange={(e) =>
                  setSettings({ ...settings, dailyGeminiRequestLimit: Number(e.target.value) })
                }
                className="input-field"
              />
            </div>

            <label className="flex items-center gap-2 text-slate-300">
              <input
                type="checkbox"
                checked={settings.backgroundGenerationEnabled}
                onChange={(e) =>
                  setSettings({ ...settings, backgroundGenerationEnabled: e.target.checked })
                }
                className="accent-indigo-500"
              />
              Enable scheduled background question-pool refill
            </label>

            <div className="rounded-lg border border-borderSubtle bg-canvas p-3 text-slate-400">
              <p>
                Environment Keys Status: Gemini ={' '}
                <strong className="text-slate-200">
                  {settings.geminiConfigured ? 'Configured' : 'Disabled / Not Set'}
                </strong>{' '}
                · Judge0 ={' '}
                <strong className="text-slate-200">
                  {settings.judge0Configured ? 'Configured' : 'Disabled / Not Set'}
                </strong>
              </p>
            </div>

            <button type="submit" className="btn-primary">
              <Save className="h-4 w-4" />
              Save Settings
            </button>
          </form>
        )}

        {tab === 'logs' && dashboard && (
          <div className="mt-6 grid gap-6 lg:grid-cols-2">
            <div className="card-panel p-6">
              <div className="mb-4 flex items-center gap-2">
                <Code2 className="h-4 w-4 text-cyan-400" />
                <h2 className="text-base font-bold text-white">Recent Coding Submissions</h2>
              </div>
              <div className="space-y-2 text-xs">
                {dashboard.recentCodingSubmissions.map((c) => (
                  <div
                    key={c.submissionId}
                    className="flex items-center justify-between rounded border border-borderSubtle bg-canvas/70 px-3 py-2"
                  >
                    <div>
                      <p className="font-semibold text-slate-200">{c.problemTitle}</p>
                      <p className="font-mono text-[11px] text-slate-400">
                        {c.userEmail} · {c.language}
                      </p>
                    </div>
                    <span className="font-mono text-indigo-300">
                      {c.verdict} ({c.passedCases}/{c.totalCases})
                    </span>
                  </div>
                ))}
                {dashboard.recentCodingSubmissions.length === 0 && (
                  <p className="text-slate-400">No coding submissions recorded yet.</p>
                )}
              </div>
            </div>

            <div className="card-panel p-6">
              <div className="mb-4 flex items-center gap-2">
                <Shield className="h-4 w-4 text-indigo-400" />
                <h2 className="text-base font-bold text-white">Security & Admin Audit Log</h2>
              </div>
              <div className="space-y-2 text-xs">
                {dashboard.recentAuditLogs.map((a) => (
                  <div
                    key={a.id}
                    className="rounded border border-borderSubtle bg-canvas/70 px-3 py-2"
                  >
                    <div className="flex justify-between font-mono text-[11px] text-indigo-300">
                      <span>{a.action}</span>
                      <span className="text-slate-500">
                        {new Date(a.createdAt).toLocaleString()}
                      </span>
                    </div>
                    <p className="mt-1 text-slate-300">
                      {a.actorEmail} → {a.targetEntity} ({a.targetId})
                    </p>
                    {a.details && <p className="mt-0.5 text-slate-400">{a.details}</p>}
                  </div>
                ))}
                {dashboard.recentAuditLogs.length === 0 && (
                  <p className="text-slate-400">No audit events recorded yet.</p>
                )}
              </div>
            </div>
          </div>
        )}
      </main>

      {/* Exam Pack Editor Modal */}
      {editingPack && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4">
          <form onSubmit={handleSavePack} className="card-panel max-h-[90vh] w-full max-w-2xl overflow-y-auto p-6 text-xs">
            <h2 className="text-lg font-bold text-white">Edit Exam Pack: {editingPack.title}</h2>
            <div className="mt-4 grid gap-3 sm:grid-cols-3">
              <div>
                <label className="mb-1 block text-slate-300">Total Duration (min)</label>
                <input
                  type="number"
                  min={0}
                  max={600}
                  value={editingPack.totalDurationMinutes}
                  onChange={(e) =>
                    setEditingPack({ ...editingPack, totalDurationMinutes: Number(e.target.value) })
                  }
                  className="input-field"
                />
              </div>
              <label className="flex items-center gap-2 pt-5 text-slate-300">
                <input
                  type="checkbox"
                  checked={editingPack.sectionNavigationLocked}
                  onChange={(e) =>
                    setEditingPack({ ...editingPack, sectionNavigationLocked: e.target.checked })
                  }
                />
                Lock Section Navigation
              </label>
              <label className="flex items-center gap-2 pt-5 text-slate-300">
                <input
                  type="checkbox"
                  checked={editingPack.negativeMarkingEnabled}
                  onChange={(e) =>
                    setEditingPack({ ...editingPack, negativeMarkingEnabled: e.target.checked })
                  }
                />
                Enable Negative Marking
              </label>
            </div>

            <div className="mt-4 space-y-2">
              <p className="font-semibold text-slate-200">Sections</p>
              {editingPack.sections.map((s, idx) => (
                <div key={s.id} className="grid grid-cols-4 gap-2 rounded border border-borderSubtle bg-canvas p-2.5">
                  <span className="col-span-4 font-semibold text-indigo-300">{s.title}</span>
                  <div>
                    <label className="text-[10px] text-slate-400">Questions</label>
                    <input
                      type="number"
                      min={1}
                      value={s.questionCount}
                      onChange={(e) => {
                        const next = [...editingPack.sections];
                        next[idx] = { ...s, questionCount: Number(e.target.value) };
                        setEditingPack({ ...editingPack, sections: next });
                      }}
                      className="input-field py-1 text-xs"
                    />
                  </div>
                  <div>
                    <label className="text-[10px] text-slate-400">Minutes</label>
                    <input
                      type="number"
                      min={0}
                      value={s.durationMinutes}
                      onChange={(e) => {
                        const next = [...editingPack.sections];
                        next[idx] = { ...s, durationMinutes: Number(e.target.value) };
                        setEditingPack({ ...editingPack, sections: next });
                      }}
                      className="input-field py-1 text-xs"
                    />
                  </div>
                  <div>
                    <label className="text-[10px] text-slate-400">Marks</label>
                    <input
                      type="number"
                      step="0.25"
                      min={0.25}
                      value={s.marksPerQuestion}
                      onChange={(e) => {
                        const next = [...editingPack.sections];
                        next[idx] = { ...s, marksPerQuestion: Number(e.target.value) };
                        setEditingPack({ ...editingPack, sections: next });
                      }}
                      className="input-field py-1 text-xs"
                    />
                  </div>
                  <div>
                    <label className="text-[10px] text-slate-400">Neg Marks</label>
                    <input
                      type="number"
                      step="0.25"
                      min={0}
                      value={s.negativeMarksPerQuestion}
                      onChange={(e) => {
                        const next = [...editingPack.sections];
                        next[idx] = { ...s, negativeMarksPerQuestion: Number(e.target.value) };
                        setEditingPack({ ...editingPack, sections: next });
                      }}
                      className="input-field py-1 text-xs"
                    />
                  </div>
                </div>
              ))}
            </div>

            <div className="mt-5 flex justify-end gap-2">
              <button type="button" onClick={() => setEditingPack(null)} className="btn-secondary">
                Cancel
              </button>
              <button type="submit" className="btn-primary">
                Save Changes
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
