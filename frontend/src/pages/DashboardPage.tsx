import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { motion } from 'framer-motion';
import {
  ArrowRight,
  Award,
  BarChart3,
  CheckCircle2,
  ClipboardList,
  Code2,
  Compass,
  Save,
  Sparkles,
  Target,
  TrendingUp,
} from 'lucide-react';
import { Navbar } from '../components/Navbar';
import { useAuth } from '../context/AuthContext';
import { analyticsService } from '../services/analyticsService';
import { extractApiError } from '../services/apiClient';
import { AnalyticsDashboard } from '../types/analytics';

export const DashboardPage: React.FC = () => {
  const { user, updateProfile } = useAuth();
  const [analytics, setAnalytics] = useState<AnalyticsDashboard | null>(null);
  const [analyticsLoading, setAnalyticsLoading] = useState(true);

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
    analyticsService
      .getDashboard()
      .then(setAnalytics)
      .catch(() => setAnalytics(null))
      .finally(() => setAnalyticsLoading(false));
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
      setSaveFeedback({ type: 'ok', text: 'Profile updated and saved.' });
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
              Track your exam readiness, launch randomized mock tests, and review your analytics.
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-3 self-start sm:self-auto">
            <Link to="/analytics" className="btn-secondary text-xs">
              <BarChart3 className="h-4 w-4" />
              Analytics
            </Link>
            <Link to="/exams" className="btn-primary">
              <ClipboardList className="h-4 w-4" />
              Browse Exam Formats
              <ArrowRight className="h-4 w-4" />
            </Link>
          </div>
        </motion.div>

        {/* Quick Workspace Launch Row */}
        <section className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <Link
            to="/exams"
            className="card-panel group p-5 transition hover:border-indigo-500/60"
          >
            <div className="flex items-center justify-between">
              <span className="text-xs font-medium text-slate-400">Mock Exams</span>
              <ClipboardList className="h-4 w-4 text-indigo-400 transition group-hover:scale-110" />
            </div>
            <p className="mt-2 text-lg font-bold text-white">TCS NQT Tracks</p>
            <p className="mt-1 text-xs text-slate-400">Foundation, Advanced & Custom Mocks →</p>
          </Link>

          <Link
            to="/coding"
            className="card-panel group p-5 transition hover:border-cyan-500/60"
          >
            <div className="flex items-center justify-between">
              <span className="text-xs font-medium text-slate-400">Coding Sandbox</span>
              <Code2 className="h-4 w-4 text-cyan-400 transition group-hover:scale-110" />
            </div>
            <p className="mt-2 text-lg font-bold text-white">Practice Coding</p>
            <p className="mt-1 text-xs text-slate-400">Java, Python & C++ with test cases →</p>
          </Link>

          <Link
            to="/ai-studio"
            className="card-panel group p-5 transition hover:border-amber-500/60"
          >
            <div className="flex items-center justify-between">
              <span className="text-xs font-medium text-slate-400">AI Studio</span>
              <Sparkles className="h-4 w-4 text-amber-400 transition group-hover:scale-110" />
            </div>
            <p className="mt-2 text-lg font-bold text-white">Pattern & AI Lab</p>
            <p className="mt-1 text-xs text-slate-400">Generate & inspect study patterns →</p>
          </Link>

          <Link
            to="/analytics"
            className="card-panel group p-5 transition hover:border-emerald-500/60"
          >
            <div className="flex items-center justify-between">
              <span className="text-xs font-medium text-slate-400">Performance</span>
              <TrendingUp className="h-4 w-4 text-emerald-400 transition group-hover:scale-110" />
            </div>
            <p className="mt-2 text-lg font-bold text-white">Detailed Analytics</p>
            <p className="mt-1 text-xs text-slate-400">Weakness detection & topic mastery →</p>
          </Link>
        </section>

        {/* Main Content Grid */}
        <section className="mt-8 grid gap-6 lg:grid-cols-3">
          <div className="card-panel p-6 lg:col-span-2">
            <div className="mb-5 flex items-center justify-between">
              <div>
                <h2 className="text-lg font-semibold text-white">Candidate Profile</h2>
                <p className="text-xs text-slate-400">
                  Keep your target track and preferred coding language up to date.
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

          {/* Performance Snapshot Card (replaces Roadmap Progress) */}
          <div className="card-panel flex flex-col justify-between p-6">
            <div>
              <div className="mb-4 flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <BarChart3 className="h-4 w-4 text-indigo-400" />
                  <h2 className="text-lg font-semibold text-white">Performance Overview</h2>
                </div>
                <span className="rounded bg-indigo-500/15 px-2 py-0.5 font-mono text-[10px] text-indigo-300">
                  LIVE STATS
                </span>
              </div>

              {analyticsLoading ? (
                <div className="py-10 text-center text-xs text-slate-400">
                  Loading performance metrics...
                </div>
              ) : (
                <div className="grid grid-cols-2 gap-3">
                  <div className="rounded-xl border border-borderSubtle bg-canvas/70 p-4">
                    <div className="flex items-center justify-between text-[11px] text-slate-400">
                      <span>Overall Success</span>
                      <Award className="h-3.5 w-3.5 text-amber-400" />
                    </div>
                    <p className="mt-2 text-2xl font-bold text-amber-300">
                      {analytics?.averageScorePct ?? 0}%
                    </p>
                    <p className="mt-1 text-[11px] text-slate-400">
                      Best: {analytics?.highestScorePct ?? 0}%
                    </p>
                  </div>

                  <div className="rounded-xl border border-borderSubtle bg-canvas/70 p-4">
                    <div className="flex items-center justify-between text-[11px] text-slate-400">
                      <span>Mocks Attempted</span>
                      <ClipboardList className="h-3.5 w-3.5 text-indigo-400" />
                    </div>
                    <p className="mt-2 text-2xl font-bold text-white">
                      {analytics?.totalMockAttempts ?? 0}
                    </p>
                    <p className="mt-1 text-[11px] text-slate-400">
                      {analytics?.totalQuestionsAttempted ?? 0} answered
                    </p>
                  </div>

                  <div className="rounded-xl border border-borderSubtle bg-canvas/70 p-4">
                    <div className="flex items-center justify-between text-[11px] text-slate-400">
                      <span>Overall Accuracy</span>
                      <Target className="h-3.5 w-3.5 text-emerald-400" />
                    </div>
                    <p className="mt-2 text-2xl font-bold text-emerald-300">
                      {analytics?.overallAccuracyPct ?? 0}%
                    </p>
                    <p className="mt-1 text-[11px] text-slate-400">
                      Avg {analytics?.averageSolvingTimeSeconds ?? 0}s / q
                    </p>
                  </div>

                  <div className="rounded-xl border border-borderSubtle bg-canvas/70 p-4">
                    <div className="flex items-center justify-between text-[11px] text-slate-400">
                      <span>Coding Success</span>
                      <Code2 className="h-3.5 w-3.5 text-cyan-400" />
                    </div>
                    <p className="mt-2 text-2xl font-bold text-cyan-300">
                      {analytics?.codingSuccessRatePct ?? 0}%
                    </p>
                    <p className="mt-1 text-[11px] text-slate-400">
                      {analytics?.codingAcceptedCount ?? 0}/{analytics?.codingSubmissionsCount ?? 0}{' '}
                      accepted
                    </p>
                  </div>
                </div>
              )}

              {analytics?.recommendedNextMockReason && (
                <div className="mt-4 rounded-lg border border-indigo-500/30 bg-indigo-500/10 p-3 text-xs text-indigo-200">
                  <span className="font-semibold text-indigo-300">Next Focus: </span>
                  {analytics.recommendedNextMockReason}
                </div>
              )}
            </div>

            <div className="mt-5 flex flex-col gap-2.5 border-t border-borderSubtle pt-4">
              <Link to="/analytics" className="btn-primary w-full justify-center text-xs">
                <BarChart3 className="h-4 w-4" />
                Open Analytics Page
                <ArrowRight className="h-4 w-4" />
              </Link>
              <Link to="/analytics" className="btn-secondary w-full justify-center text-xs">
                <Compass className="h-4 w-4" />
                View Weaknesses & Topic Mastery
              </Link>
            </div>
          </div>
        </section>
      </main>
    </div>
  );
};
