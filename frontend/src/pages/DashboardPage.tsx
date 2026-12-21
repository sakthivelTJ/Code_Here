import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { motion } from 'framer-motion';
import {
  ArrowRight,
  Award,
  BarChart3,
  ClipboardList,
  Clock,
  Code2,
  Compass,
  Play,
  ShieldCheck,
  Sparkles,
  Target,
  TrendingUp,
} from 'lucide-react';
import { Navbar } from '../components/Navbar';
import { useAuth } from '../context/AuthContext';
import { analyticsService } from '../services/analyticsService';
import { AnalyticsDashboard } from '../types/analytics';

export const DashboardPage: React.FC = () => {
  const { user } = useAuth();
  const [analytics, setAnalytics] = useState<AnalyticsDashboard | null>(null);
  const [analyticsLoading, setAnalyticsLoading] = useState(true);

  useEffect(() => {
    analyticsService
      .getDashboard()
      .then(setAnalytics)
      .catch(() => setAnalytics(null))
      .finally(() => setAnalyticsLoading(false));
  }, []);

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
          {/* Start Exam Launch Panel (replaces Candidate Profile) */}
          <div className="card-panel flex flex-col justify-between border-indigo-500/35 bg-gradient-to-br from-indigo-950/35 via-surface to-indigo-950/20 p-6 lg:col-span-2">
            <div>
              <div className="flex flex-wrap items-center justify-between gap-2">
                <span className="inline-flex items-center gap-1.5 rounded-md border border-indigo-500/30 bg-indigo-500/15 px-2.5 py-1 font-mono text-[11px] font-semibold text-indigo-300">
                  <ShieldCheck className="h-3.5 w-3.5" />
                  PROCTORED · RANDOMIZED ENGINE
                </span>
                <span className="font-mono text-xs text-slate-400">
                  Track: {user?.targetRole || 'TCS NQT Candidate'} · {user?.preferredLanguage || 'JAVA_21'}
                </span>
              </div>

              <h2 className="mt-5 text-2xl font-bold text-white sm:text-3xl">
                Ready for your next TCS NQT Mock?
              </h2>
              <p className="mt-2 max-w-2xl text-sm leading-relaxed text-slate-300">
                Launch a freshly randomized examination with server-authoritative timers, compulsory
                fullscreen integrity, shuffled answer options, and post-exam coding &amp; analytics
                feedback.
              </p>

              <div className="mt-6 grid gap-3 sm:grid-cols-3">
                <div className="rounded-xl border border-borderSubtle bg-canvas/75 p-4">
                  <div className="flex items-center gap-2 text-xs font-semibold text-indigo-300">
                    <Clock className="h-4 w-4" />
                    Full Mock Simulation
                  </div>
                  <p className="mt-1.5 text-xs text-slate-400">
                    Foundation + Advanced + Coding sections in realistic timed mode.
                  </p>
                </div>

                <div className="rounded-xl border border-borderSubtle bg-canvas/75 p-4">
                  <div className="flex items-center gap-2 text-xs font-semibold text-emerald-300">
                    <Target className="h-4 w-4" />
                    Custom Difficulty Mix
                  </div>
                  <p className="mt-1.5 text-xs text-slate-400">
                    Filter Easy, Medium, Hard, Expert, or customize percentages.
                  </p>
                </div>

                <div className="rounded-xl border border-borderSubtle bg-canvas/75 p-4">
                  <div className="flex items-center gap-2 text-xs font-semibold text-cyan-300">
                    <Code2 className="h-4 w-4" />
                    Live Coding Sandbox
                  </div>
                  <p className="mt-1.5 text-xs text-slate-400">
                    Java, Python &amp; C++ evaluated against hidden test cases.
                  </p>
                </div>
              </div>
            </div>

            <div className="mt-8 flex flex-wrap items-center gap-3 border-t border-borderSubtle pt-5">
              <Link
                to="/exams"
                className="inline-flex items-center gap-2 rounded-xl border border-[#FFC13B]/60 bg-gradient-to-r from-[#F3CA20] via-[#FFC13B] to-[#eab308] px-6 py-3 text-sm font-bold text-[#0F172A] shadow-lg shadow-[#F3CA20]/20 transition hover:brightness-105"
              >
                <Play className="h-4 w-4" />
                Start Exam
                <ArrowRight className="h-4 w-4" />
              </Link>
              <Link to="/coding" className="btn-secondary px-4 py-3 text-xs">
                <Code2 className="h-4 w-4" />
                Practice Coding Problems
              </Link>
              <Link to="/ai-studio" className="btn-secondary px-4 py-3 text-xs">
                <Sparkles className="h-4 w-4" />
                AI Pattern Studio
              </Link>
            </div>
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
