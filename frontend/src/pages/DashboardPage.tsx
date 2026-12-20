import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { motion } from 'framer-motion';
import {
  Activity,
  ArrowRight,
  CheckCircle2,
  ClipboardList,
  Code2,
  Database,
  Save,
  Shield,
  Sparkles,
} from 'lucide-react';
import { Navbar } from '../components/Navbar';
import { useAuth } from '../context/AuthContext';
import { healthService } from '../services/healthService';
import { questionService } from '../services/questionService';
import { extractApiError } from '../services/apiClient';
import { HealthStatus } from '../types/auth';
import { QuestionBankStats } from '../types/question';

export const DashboardPage: React.FC = () => {
  const { user, updateProfile } = useAuth();
  const [health, setHealth] = useState<HealthStatus | null>(null);
  const [bankStats, setBankStats] = useState<QuestionBankStats | null>(null);

  const [fullName, setFullName] = useState(user?.fullName || '');
  const [targetRole, setTargetRole] = useState(user?.targetRole || 'TCS NQT Candidate');
  const [college, setCollege] = useState(user?.college || '');
  const [graduationYear, setGraduationYear] = useState(
    user?.graduationYear ? String(user.graduationYear) : ''
  );
  const [preferredLanguage, setPreferredLanguage] = useState(user?.preferredLanguage || 'JAVA_21');

  const [saving, setSaving] = useState(false);
  const [saveFeedback, setSaveFeedback] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  useEffect(() => {
    healthService.getHealth().then(setHealth).catch(() => setHealth(null));
    questionService.getStats().then(setBankStats).catch(() => setBankStats(null));
  }, []);

  const handleProfileSave = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setSaveFeedback(null);
    try {
      await updateProfile({
        fullName: fullName.trim(),
        targetRole: targetRole.trim(),
        college: college.trim(),
        graduationYear: graduationYear ? Number(graduationYear) : undefined,
        preferredLanguage,
      });
      setSaveFeedback({ type: 'ok', text: 'Profile updated and persisted to MySQL.' });
    } catch (err) {
      setSaveFeedback({ type: 'err', text: extractApiError(err).message });
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="min-h-screen bg-canvas">
      <Navbar />

      <main className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
        <motion.div
          initial={{ opacity: 0, y: 8 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.25 }}
          className="flex flex-col justify-between gap-4 border-b border-borderSubtle pb-6 sm:flex-row sm:items-center"
        >
          <div>
            <p className="font-mono text-xs uppercase tracking-wider text-indigo-400">
              Candidate Workspace
            </p>
            <h1 className="mt-1 text-2xl font-bold text-white sm:text-3xl">
              Welcome back, {user?.fullName}
            </h1>
            <p className="mt-1 text-sm text-slate-400">
              Phase 1 foundation is active. Manage your candidate profile and inspect exam formats.
            </p>
          </div>

          <Link to="/exams" className="btn-primary self-start sm:self-auto">
            <ClipboardList className="h-4 w-4" />
            Browse Exam Formats
            <ArrowRight className="h-4 w-4" />
          </Link>
        </motion.div>

        {/* System Status Row */}
        <section className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <div className="card-panel p-5">
            <div className="flex items-center justify-between">
              <span className="text-xs font-medium text-slate-400">API & Database</span>
              <Database className="h-4 w-4 text-cyan-400" />
            </div>
            <p className="mt-2 text-lg font-bold text-white">
              {health?.database === 'CONNECTED' ? 'MySQL Connected' : 'Checking...'}
            </p>
            <p className="mt-1 font-mono text-xs text-slate-400">Schema: nqt_master</p>
          </div>

          <div className="card-panel p-5">
            <div className="flex items-center justify-between">
              <span className="text-xs font-medium text-slate-400">JWT Session</span>
              <Shield className="h-4 w-4 text-emerald-400" />
            </div>
            <p className="mt-2 text-lg font-bold text-white">Authenticated</p>
            <p className="mt-1 font-mono text-xs text-slate-400">{user?.role}</p>
          </div>

          <div className="card-panel p-5">
            <div className="flex items-center justify-between">
              <span className="text-xs font-medium text-slate-400">AI Question Engine</span>
              <Sparkles className="h-4 w-4 text-amber-400" />
            </div>
            <p className="mt-2 text-lg font-bold text-white">
              {health?.integrations.gemini.enabled ? 'Active' : 'Placeholder'}
            </p>
            <p className="mt-1 text-xs text-slate-400">Scheduled for AI Phase</p>
          </div>

          <div className="card-panel p-5">
            <div className="flex items-center justify-between">
              <span className="text-xs font-medium text-slate-400">Judge0 Sandbox</span>
              <Code2 className="h-4 w-4 text-indigo-400" />
            </div>
            <p className="mt-2 text-lg font-bold text-white">
              {health?.integrations.judge0.enabled ? 'Active' : 'Placeholder'}
            </p>
            <p className="mt-1 text-xs text-slate-400">Scheduled for Coding Phase</p>
          </div>
        </section>

        {/* Main Content Grid */}
        <section className="mt-8 grid gap-6 lg:grid-cols-3">
          <div className="card-panel p-6 lg:col-span-2">
            <div className="mb-5 flex items-center justify-between">
              <div>
                <h2 className="text-lg font-semibold text-white">Candidate Profile</h2>
                <p className="text-xs text-slate-400">
                  Saved in MySQL (<code className="font-mono text-slate-300">user_profiles</code>)
                </p>
              </div>
            </div>

            {saveFeedback && (
              <div
                className={`mb-4 flex items-center gap-2 rounded-lg border p-3 text-xs ${
                  saveFeedback.type === 'ok'
                    ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-200'
                    : 'border-rose-500/40 bg-rose-500/10 text-rose-200'
                }`}
              >
                <CheckCircle2 className="h-4 w-4 shrink-0" />
                <span>{saveFeedback.text}</span>
              </div>
            )}

            <form onSubmit={handleProfileSave} className="grid gap-4 sm:grid-cols-2">
              <div>
                <label className="mb-1.5 block text-xs font-medium text-slate-300">Full Name</label>
                <input
                  type="text"
                  required
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                  className="input-field"
                />
              </div>

              <div>
                <label className="mb-1.5 block text-xs font-medium text-slate-300">Target Track</label>
                <input
                  type="text"
                  value={targetRole}
                  onChange={(e) => setTargetRole(e.target.value)}
                  className="input-field"
                />
              </div>

              <div>
                <label className="mb-1.5 block text-xs font-medium text-slate-300">
                  College / University
                </label>
                <input
                  type="text"
                  value={college}
                  onChange={(e) => setCollege(e.target.value)}
                  placeholder="Enter your college"
                  className="input-field"
                />
              </div>

              <div>
                <label className="mb-1.5 block text-xs font-medium text-slate-300">
                  Graduation Year
                </label>
                <input
                  type="number"
                  min={2000}
                  max={2035}
                  value={graduationYear}
                  onChange={(e) => setGraduationYear(e.target.value)}
                  className="input-field"
                />
              </div>

              <div className="sm:col-span-2">
                <label className="mb-1.5 block text-xs font-medium text-slate-300">
                  Preferred Coding Language
                </label>
                <select
                  value={preferredLanguage}
                  onChange={(e) => setPreferredLanguage(e.target.value)}
                  className="input-field"
                >
                  <option value="JAVA_21">Java 21</option>
                  <option value="JAVA_17">Java 17</option>
                  <option value="PYTHON_3">Python 3</option>
                  <option value="CPP">C++</option>
                </select>
              </div>

              <div className="sm:col-span-2">
                <button type="submit" disabled={saving} className="btn-primary">
                  <Save className="h-4 w-4" />
                  {saving ? 'Saving...' : 'Save Profile'}
                </button>
              </div>
            </form>
          </div>

          <div className="card-panel p-6">
            <div className="mb-4 flex items-center gap-2">
              <Activity className="h-4 w-4 text-indigo-400" />
              <h2 className="text-lg font-semibold text-white">Roadmap Progress</h2>
            </div>
            <ul className="space-y-3 text-xs">
              <li className="flex items-center justify-between rounded-lg border border-emerald-500/30 bg-emerald-500/10 px-3 py-2.5 text-emerald-200">
                <span>1. Auth, MySQL & Dashboard</span>
                <span className="font-mono font-semibold">DONE</span>
              </li>
              <li className="flex items-center justify-between rounded-lg border border-emerald-500/30 bg-emerald-500/10 px-3 py-2.5 text-emerald-200">
                <span>
                  2. Verified Question Bank ({bankStats?.totalApproved ?? 0} approved)
                </span>
                <span className="font-mono font-semibold">DONE</span>
              </li>
              <li className="flex items-center justify-between rounded-lg border border-emerald-500/30 bg-emerald-500/10 px-3 py-2.5 text-emerald-200">
                <span>3. Randomized Exam & Quant Engine</span>
                <span className="font-mono font-semibold">DONE</span>
              </li>
              <li className="flex items-center justify-between rounded-lg border border-emerald-500/30 bg-emerald-500/10 px-3 py-2.5 text-emerald-200">
                <span>4. Live Exam Runner & Grading</span>
                <span className="font-mono font-semibold">DONE</span>
              </li>
              <li className="flex items-center justify-between rounded-lg border border-emerald-500/30 bg-emerald-500/10 px-3 py-2.5 text-emerald-200">
                <span>5. Monaco Coding & Judge0</span>
                <span className="font-mono font-semibold">DONE</span>
              </li>
              <li className="flex items-center justify-between rounded-lg border border-emerald-500/30 bg-emerald-500/10 px-3 py-2.5 text-emerald-200">
                <span>6. Gemini AI & 10-Step Validator</span>
                <span className="font-mono font-semibold">DONE</span>
              </li>
              <li className="flex items-center justify-between rounded-lg border border-emerald-500/30 bg-emerald-500/10 px-3 py-2.5 text-emerald-200">
                <span>7. Analytics, Adaptive & Weakness</span>
                <span className="font-mono font-semibold">DONE</span>
              </li>
              <li className="flex items-center justify-between rounded-lg border border-emerald-500/30 bg-emerald-500/10 px-3 py-2.5 text-emerald-200">
                <span>8. Admin Governance & Docker</span>
                <span className="font-mono font-semibold">ACTIVE</span>
              </li>
            </ul>
          </div>
        </section>
      </main>
    </div>
  );
};
