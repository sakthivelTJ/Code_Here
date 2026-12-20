import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import {
  AlertTriangle,
  Award,
  BarChart3,
  CheckCircle2,
  Clock,
  Code2,
  Compass,
  Flame,
  Sliders,
  Target,
  TrendingUp,
} from 'lucide-react';
import { Navbar } from '../components/Navbar';
import { useTheme } from '../context/ThemeContext';
import { analyticsService } from '../services/analyticsService';
import { extractApiError } from '../services/apiClient';
import {
  AdaptiveProfile,
  AnalyticsDashboard,
  WeaknessReport,
} from '../types/analytics';
import { ExamSection } from '../types/question';

export const AnalyticsPage: React.FC = () => {
  const { isDark } = useTheme();
  const [dashboard, setDashboard] = useState<AnalyticsDashboard | null>(null);
  const [weaknesses, setWeaknesses] = useState<WeaknessReport | null>(null);
  const [adaptiveProfiles, setAdaptiveProfiles] = useState<AdaptiveProfile[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadAnalytics = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [dash, weak, rec] = await Promise.all([
        analyticsService.getDashboard(),
        analyticsService.getWeaknesses(),
        analyticsService.getRecommendations(),
      ]);
      setDashboard(dash);
      setWeaknesses(weak);
      setAdaptiveProfiles(rec.adaptiveProfiles);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadAnalytics();
  }, [loadAnalytics]);

  const handleToggleAdaptive = async (section: ExamSection, nextState: boolean) => {
    try {
      const updated = await analyticsService.toggleAdaptive(nextState, section);
      setAdaptiveProfiles(updated);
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
              Phase 7 · Performance & Adaptive Intelligence
            </p>
            <h1 className="mt-1 text-2xl font-bold text-white">
              Candidate Performance Analytics
            </h1>
            <p className="mt-1 text-sm text-slate-400">
              Track attempt trends, topic mastery, adaptive difficulty calibration, and detected
              weaknesses.
            </p>
          </div>
          <Link to="/exams" className="btn-primary text-xs">
            <Compass className="h-4 w-4" />
            Practice Recommended Mock
          </Link>
        </div>

        {loading && (
          <div className="py-12 text-center text-sm text-slate-400">
            Computing performance analytics...
          </div>
        )}

        {error && (
          <div className="mt-6 rounded-lg border border-rose-500/40 bg-rose-500/10 p-4 text-xs text-rose-200">
            {error}
          </div>
        )}

        {dashboard && (
          <>
            {/* KPI Strip */}
            <section className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
              <div className="card-panel p-5">
                <div className="flex items-center justify-between text-xs text-slate-400">
                  <span>Mock Attempts</span>
                  <BarChart3 className="h-4 w-4 text-indigo-400" />
                </div>
                <p className="mt-2 text-2xl font-bold text-white">{dashboard.totalMockAttempts}</p>
                <p className="mt-1 text-xs text-slate-400">
                  {dashboard.totalQuestionsAttempted} answered · {dashboard.totalQuestionsSkipped}{' '}
                  skipped
                </p>
              </div>

              <div className="card-panel p-5">
                <div className="flex items-center justify-between text-xs text-slate-400">
                  <span>Highest Score</span>
                  <Award className="h-4 w-4 text-amber-400" />
                </div>
                <p className="mt-2 text-2xl font-bold text-amber-300">
                  {dashboard.highestScorePct}%
                </p>
                <p className="mt-1 text-xs text-slate-400">
                  Avg score: {dashboard.averageScorePct}%
                </p>
              </div>

              <div className="card-panel p-5">
                <div className="flex items-center justify-between text-xs text-slate-400">
                  <span>Overall Accuracy</span>
                  <Target className="h-4 w-4 text-emerald-400" />
                </div>
                <p className="mt-2 text-2xl font-bold text-emerald-300">
                  {dashboard.overallAccuracyPct}%
                </p>
                <p className="mt-1 text-xs text-slate-400">Across submitted attempts</p>
              </div>

              <div className="card-panel p-5">
                <div className="flex items-center justify-between text-xs text-slate-400">
                  <span>Avg Solving Time</span>
                  <Clock className="h-4 w-4 text-cyan-400" />
                </div>
                <p className="mt-2 text-2xl font-bold text-white">
                  {dashboard.averageSolvingTimeSeconds}s
                </p>
                <p className="mt-1 text-xs text-slate-400">Per attempted question</p>
              </div>

              <div className="card-panel p-5">
                <div className="flex items-center justify-between text-xs text-slate-400">
                  <span>Coding Success</span>
                  <Code2 className="h-4 w-4 text-indigo-400" />
                </div>
                <p className="mt-2 text-2xl font-bold text-white">
                  {dashboard.codingSuccessRatePct}%
                </p>
                <p className="mt-1 text-xs text-slate-400">
                  {dashboard.codingAcceptedCount}/{dashboard.codingSubmissionsCount} accepted
                </p>
              </div>
            </section>

            {/* Charts Row 1 */}
            <section className="mt-8 grid gap-6 lg:grid-cols-2">
              <div className="card-panel p-6">
                <div className="mb-4 flex items-center gap-2">
                  <TrendingUp className="h-4 w-4 text-indigo-400" />
                  <h2 className="text-base font-semibold text-white">
                    Score & Accuracy Trend
                  </h2>
                </div>
                {dashboard.performanceTrend.length === 0 ? (
                  <p className="py-12 text-center text-xs text-slate-400">
                    Complete at least one mock exam to view trend charts.
                  </p>
                ) : (
                  <div className="h-64 w-full">
                    <ResponsiveContainer width="100%" height="100%">
                      <AreaChart data={dashboard.performanceTrend}>
                        <CartesianGrid
                          strokeDasharray="3 3"
                          stroke={isDark ? '#474B4F' : '#cdd3cf'}
                        />
                        <XAxis
                          dataKey="label"
                          stroke={isDark ? '#a6aaad' : '#6B6E70'}
                          fontSize={11}
                        />
                        <YAxis
                          domain={[0, 100]}
                          stroke={isDark ? '#a6aaad' : '#6B6E70'}
                          fontSize={11}
                        />
                        <Tooltip
                          contentStyle={{
                            backgroundColor: isDark ? '#222629' : '#ffffff',
                            borderColor: isDark ? '#474B4F' : '#cdd3cf',
                            color: isDark ? '#f5f7f8' : '#222629',
                            fontSize: '12px',
                          }}
                        />
                        <Area
                          type="monotone"
                          dataKey="scorePct"
                          name="Score %"
                          stroke="#268826"
                          fill="#005500"
                          fillOpacity={0.35}
                        />
                        <Area
                          type="monotone"
                          dataKey="accuracyPct"
                          name="Accuracy %"
                          stroke="#58b058"
                          fill="#268826"
                          fillOpacity={0.22}
                        />
                      </AreaChart>
                    </ResponsiveContainer>
                  </div>
                )}
              </div>

              <div className="card-panel p-6">
                <h2 className="mb-4 text-base font-semibold text-white">
                  Difficulty-Wise Accuracy (%)
                </h2>
                <div className="h-64 w-full">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={dashboard.difficultyPerformance}>
                      <CartesianGrid
                        strokeDasharray="3 3"
                        stroke={isDark ? '#474B4F' : '#cdd3cf'}
                      />
                      <XAxis
                        dataKey="difficulty"
                        stroke={isDark ? '#a6aaad' : '#6B6E70'}
                        fontSize={11}
                      />
                      <YAxis
                        domain={[0, 100]}
                        stroke={isDark ? '#a6aaad' : '#6B6E70'}
                        fontSize={11}
                      />
                      <Tooltip
                        contentStyle={{
                          backgroundColor: isDark ? '#222629' : '#ffffff',
                          borderColor: isDark ? '#474B4F' : '#cdd3cf',
                          color: isDark ? '#f5f7f8' : '#222629',
                          fontSize: '12px',
                        }}
                      />
                      <Bar dataKey="accuracyPct" name="Accuracy %" fill="#006e00" radius={[6, 6, 0, 0]} />
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              </div>
            </section>

            {/* Section Chart & Strong/Weak Topics */}
            <section className="mt-6 grid gap-6 lg:grid-cols-3">
              <div className="card-panel p-6">
                <h2 className="mb-4 text-base font-semibold text-white">
                  Section Accuracy (%)
                </h2>
                {dashboard.sectionPerformance.length === 0 ? (
                  <p className="py-10 text-center text-xs text-slate-400">No section data yet.</p>
                ) : (
                  <div className="h-56 w-full">
                    <ResponsiveContainer width="100%" height="100%">
                      <BarChart data={dashboard.sectionPerformance}>
                        <CartesianGrid
                          strokeDasharray="3 3"
                          stroke={isDark ? '#474B4F' : '#cdd3cf'}
                        />
                        <XAxis
                          dataKey="section"
                          stroke={isDark ? '#a6aaad' : '#6B6E70'}
                          fontSize={10}
                        />
                        <YAxis
                          domain={[0, 100]}
                          stroke={isDark ? '#a6aaad' : '#6B6E70'}
                          fontSize={11}
                        />
                        <Tooltip
                          contentStyle={{
                            backgroundColor: isDark ? '#222629' : '#ffffff',
                            borderColor: isDark ? '#474B4F' : '#cdd3cf',
                            color: isDark ? '#f5f7f8' : '#222629',
                            fontSize: '12px',
                          }}
                        />
                        <Bar dataKey="accuracyPct" name="Accuracy %" fill="#005500" radius={[6, 6, 0, 0]} />
                      </BarChart>
                    </ResponsiveContainer>
                  </div>
                )}
              </div>

              <div className="card-panel p-6">
                <div className="mb-4 flex items-center gap-2">
                  <Flame className="h-4 w-4 text-emerald-400" />
                  <h2 className="text-base font-semibold text-white">Strong Topics</h2>
                </div>
                {dashboard.strongTopics.length === 0 ? (
                  <p className="text-xs text-slate-400">
                    Solve more questions per topic (&gt;=75% accuracy) to unlock strong topic badges.
                  </p>
                ) : (
                  <ul className="space-y-2.5 text-xs">
                    {dashboard.strongTopics.map((t) => (
                      <li
                        key={`${t.section}-${t.topic}`}
                        className="flex items-center justify-between rounded-lg border border-emerald-500/30 bg-emerald-500/10 px-3 py-2"
                      >
                        <div>
                          <p className="font-semibold text-emerald-200">{t.topic}</p>
                          <p className="text-[11px] text-emerald-300/80">{t.section}</p>
                        </div>
                        <span className="font-mono font-bold text-emerald-300">
                          {t.accuracyPct}%
                        </span>
                      </li>
                    ))}
                  </ul>
                )}
              </div>

              <div className="card-panel p-6">
                <div className="mb-4 flex items-center gap-2">
                  <AlertTriangle className="h-4 w-4 text-rose-400" />
                  <h2 className="text-base font-semibold text-white">Weak Topics</h2>
                </div>
                {dashboard.weakTopics.length === 0 ? (
                  <p className="text-xs text-slate-400">
                    No weak topics flagged yet. Keep practicing across sections!
                  </p>
                ) : (
                  <ul className="space-y-2.5 text-xs">
                    {dashboard.weakTopics.map((t) => (
                      <li
                        key={`${t.section}-${t.topic}`}
                        className="flex items-center justify-between rounded-lg border border-rose-500/30 bg-rose-500/10 px-3 py-2"
                      >
                        <div>
                          <p className="font-semibold text-rose-200">{t.topic}</p>
                          <p className="text-[11px] text-rose-300/80">
                            {t.section} · {t.avgTimeSeconds}s avg
                          </p>
                        </div>
                        <span className="font-mono font-bold text-rose-300">{t.accuracyPct}%</span>
                      </li>
                    ))}
                  </ul>
                )}
              </div>
            </section>

            {/* Weakness Detection & Prioritized Roadmap */}
            <section className="mt-8 grid gap-6 lg:grid-cols-2">
              <div className="card-panel p-6">
                <h2 className="mb-4 text-base font-bold text-white">
                  Weakness Detection & Study Roadmap
                </h2>
                <div className="space-y-3">
                  {weaknesses?.detectedWeaknesses.map((w) => (
                    <div
                      key={w.caseCode + (w.suggestedTopic || '')}
                      className="rounded-xl border border-amber-500/30 bg-amber-500/10 p-4 text-xs"
                    >
                      <div className="flex items-center justify-between">
                        <span className="font-bold text-amber-200">{w.title}</span>
                        <span className="rounded bg-amber-500/20 px-2 py-0.5 font-mono text-[10px] text-amber-300">
                          {w.severity}
                        </span>
                      </div>
                      <p className="mt-1 text-slate-300">{w.evidence}</p>
                      <p className="mt-2 font-medium text-indigo-200">
                        Action: {w.recommendation}
                      </p>
                    </div>
                  ))}

                  {weaknesses?.prioritizedRoadmap.map((step) => (
                    <div
                      key={step.priority}
                      className="flex items-start gap-3 rounded-lg border border-borderSubtle bg-canvas/70 p-3 text-xs"
                    >
                      <span className="flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-indigo-600 font-mono text-[11px] font-bold text-white">
                        {step.priority}
                      </span>
                      <div>
                        <p className="font-semibold text-white">{step.focusArea}</p>
                        <p className="mt-0.5 text-slate-400">{step.action}</p>
                      </div>
                    </div>
                  ))}
                </div>
              </div>

              {/* Adaptive Difficulty Calibration */}
              <div className="card-panel p-6">
                <div className="mb-4 flex items-center gap-2">
                  <Sliders className="h-4 w-4 text-indigo-400" />
                  <h2 className="text-base font-bold text-white">
                    Adaptive Difficulty Calibration
                  </h2>
                </div>

                <div className="space-y-3">
                  {adaptiveProfiles.map((ap) => (
                    <div
                      key={ap.section}
                      className="rounded-lg border border-borderSubtle bg-canvas/70 p-3.5 text-xs"
                    >
                      <div className="flex items-center justify-between gap-2">
                        <div className="flex items-center gap-2">
                          <span className="font-semibold text-indigo-300">{ap.section}</span>
                          <span className="rounded border border-cyan-500/30 bg-cyan-500/10 px-2 py-0.5 font-mono text-[11px] text-cyan-300">
                            {ap.currentDifficulty}
                          </span>
                        </div>

                        <button
                          type="button"
                          onClick={() => void handleToggleAdaptive(ap.section, !ap.adaptiveEnabled)}
                          className={`inline-flex items-center gap-1 rounded px-2.5 py-1 font-mono text-[11px] ${
                            ap.adaptiveEnabled
                              ? 'border border-emerald-500/30 bg-emerald-500/15 text-emerald-300'
                              : 'border border-borderSubtle bg-surface text-slate-400'
                          }`}
                        >
                          <CheckCircle2 className="h-3 w-3" />
                          {ap.adaptiveEnabled ? 'Adaptive ON' : 'Paused'}
                        </button>
                      </div>
                      <p className="mt-2 text-slate-400">
                        {ap.recommendationNote || 'Baseline calibration active.'}
                      </p>
                    </div>
                  ))}
                </div>
              </div>
            </section>

            <footer className="mt-10 border-t border-borderSubtle pt-5 text-xs text-slate-500">
              {dashboard.disclaimer}
            </footer>
          </>
        )}
      </main>
    </div>
  );
};
