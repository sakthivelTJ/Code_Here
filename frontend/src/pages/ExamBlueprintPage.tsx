import React, { useEffect, useMemo, useState } from 'react';
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom';
import {
  AlertTriangle,
  ArrowLeft,
  ArrowRight,
  Award,
  CheckCircle2,
  Clock,
  EyeOff,
  FileCheck2,
  Layers,
  Play,
  ShieldCheck,
  Timer,
} from 'lucide-react';
import { Navbar } from '../components/Navbar';
import { examService } from '../services/examService';
import { extractApiError } from '../services/apiClient';
import { GeneratedExam } from '../types/exam';

export const ExamBlueprintPage: React.FC = () => {
  const { attemptId } = useParams();
  const navigate = useNavigate();
  const location = useLocation();
  const preloaded = (location.state as { generatedExam?: GeneratedExam } | null)?.generatedExam || null;

  const [examData, setExamData] = useState<GeneratedExam | null>(preloaded);
  const [loading, setLoading] = useState(!preloaded);
  const [error, setError] = useState<string | null>(null);
  const [starting, setStarting] = useState(false);

  const handleStartExam = async () => {
    if (!attemptId || starting) return;
    setStarting(true);
    try {
      if (!document.fullscreenElement && document.documentElement.requestFullscreen) {
        await document.documentElement.requestFullscreen().catch(() => {});
      }
    } finally {
      navigate(`/exams/attempt/${attemptId}/run`);
    }
  };

  useEffect(() => {
    if (preloaded || !attemptId) return;
    examService
      .getAttemptQuestions(Number(attemptId))
      .then(setExamData)
      .catch((err) => setError(extractApiError(err).message))
      .finally(() => setLoading(false));
  }, [attemptId, preloaded]);

  const sectionSummary = useMemo(() => {
    if (!examData) return [];
    const counts = new Map<string, number>();
    for (const q of examData.questions) {
      counts.set(q.sectionType, (counts.get(q.sectionType) ?? 0) + 1);
    }
    return Array.from(counts.entries()).map(([section, count]) => ({ section, count }));
  }, [examData]);

  const isCompleted =
    examData?.attempt.status === 'SUBMITTED' || examData?.attempt.status === 'TIMED_OUT';

  return (
    <div className="min-h-screen bg-canvas">
      <Navbar />

      <main className="mx-auto max-w-5xl px-4 py-8 sm:px-6 lg:px-8">
        <div className="flex flex-wrap items-center justify-between gap-4 border-b border-borderSubtle pb-5">
          <div>
            <div className="flex flex-wrap items-center gap-2">
              <p className="font-mono text-xs uppercase tracking-wider text-indigo-400">
                Pre-Exam Briefing · Attempt #{attemptId}
              </p>
              {examData && (
                <span className="rounded border border-indigo-500/30 bg-indigo-500/10 px-2 py-0.5 font-mono text-[10px] text-indigo-300">
                  {examData.attempt.examMode === 'PRACTICE' ? 'PRACTICE MODE' : 'REAL EXAM MODE'}
                </span>
              )}
            </div>
            <h1 className="mt-1 text-2xl font-bold text-white sm:text-3xl">
              {examData ? examData.attempt.examTitle : 'Exam Readiness Overview'}
            </h1>
          </div>

          <Link to="/exams" className="btn-secondary text-xs">
            <ArrowLeft className="h-4 w-4" />
            Back to Exam Formats
          </Link>
        </div>

        {loading && (
          <div className="py-16 text-center text-sm text-slate-400">
            Preparing your exam blueprint...
          </div>
        )}

        {error && (
          <div className="mt-6 rounded-lg border border-rose-500/40 bg-rose-500/10 p-4 text-xs text-rose-200">
            {error}
          </div>
        )}

        {examData && (
          <div className="mt-6 space-y-6">
            {/* Confidentiality & Seed Banner */}
            <div className="flex items-start gap-3 rounded-xl border border-indigo-500/30 bg-indigo-500/10 p-4 text-xs text-indigo-200">
              <EyeOff className="mt-0.5 h-4 w-4 shrink-0 text-indigo-400" />
              <div>
                <p className="font-semibold text-white">
                  Questions Locked Until Start (Seed:{' '}
                  <code className="font-mono text-indigo-300">{examData.attempt.randomSeed}</code>)
                </p>
                <p className="mt-1 text-indigo-200/80">
                  Questions and options are hidden prior to starting to preserve realistic exam
                  conditions. Answers and detailed reviews become available immediately after you
                  submit the attempt.
                </p>
              </div>
            </div>

            {examData.poolNotices.length > 0 && (
              <div className="flex items-start gap-3 rounded-xl border border-amber-500/40 bg-amber-500/10 p-4 text-xs text-amber-200">
                <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-amber-400" />
                <ul className="space-y-1">
                  {examData.poolNotices.map((msg, i) => (
                    <li key={i}>{msg}</li>
                  ))}
                </ul>
              </div>
            )}

            {/* Primary Details Grid */}
            <section className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
              <div className="card-panel p-5">
                <div className="flex items-center justify-between text-xs text-slate-400">
                  <span>Questions & Marks</span>
                  <FileCheck2 className="h-4 w-4 text-indigo-400" />
                </div>
                <p className="mt-2 text-2xl font-bold text-white">
                  {examData.attempt.totalQuestions} Questions
                </p>
                <p className="mt-1 font-mono text-xs text-slate-400">
                  Total {examData.attempt.totalMarks} marks
                </p>
              </div>

              <div className="card-panel p-5">
                <div className="flex items-center justify-between text-xs text-slate-400">
                  <span>Exam Duration</span>
                  <Clock className="h-4 w-4 text-cyan-400" />
                </div>
                <p className="mt-2 text-2xl font-bold text-white">
                  {examData.totalDurationMinutes > 0
                    ? `${examData.totalDurationMinutes} mins`
                    : 'Untimed'}
                </p>
                <p className="mt-1 text-xs text-slate-400">
                  {examData.totalDurationMinutes > 0
                    ? 'Server-authoritative timer'
                    : 'Self-paced practice'}
                </p>
              </div>

              <div className="card-panel p-5">
                <div className="flex items-center justify-between text-xs text-slate-400">
                  <span>Difficulty Mix</span>
                  <Award className="h-4 w-4 text-amber-400" />
                </div>
                <div className="mt-2 grid grid-cols-2 gap-1.5 font-mono text-[11px]">
                  <span className="rounded bg-emerald-500/10 px-2 py-0.5 text-emerald-300">
                    Easy: {examData.difficultyBreakdown.EASY ?? 0}
                  </span>
                  <span className="rounded bg-cyan-500/10 px-2 py-0.5 text-cyan-300">
                    Med: {examData.difficultyBreakdown.MEDIUM ?? 0}
                  </span>
                  <span className="rounded bg-amber-500/10 px-2 py-0.5 text-amber-300">
                    Hard: {examData.difficultyBreakdown.HARD ?? 0}
                  </span>
                  <span className="rounded bg-rose-500/10 px-2 py-0.5 text-rose-300">
                    Exp: {examData.difficultyBreakdown.EXPERT ?? 0}
                  </span>
                </div>
              </div>

              <div className="card-panel p-5">
                <div className="flex items-center justify-between text-xs text-slate-400">
                  <span>Exam Integrity</span>
                  <ShieldCheck className="h-4 w-4 text-emerald-400" />
                </div>
                <p className="mt-2 text-sm font-semibold text-emerald-300">
                  Shuffled & Answer-Protected
                </p>
                <p className="mt-1 text-xs text-slate-400">
                  Auto-save enabled every response
                </p>
              </div>
            </section>

            {/* Section Distribution & Examination Rules */}
            <section className="grid gap-6 lg:grid-cols-2">
              <div className="card-panel p-6">
                <div className="mb-4 flex items-center gap-2">
                  <Layers className="h-4 w-4 text-indigo-400" />
                  <h2 className="text-base font-semibold text-white">Section Structure</h2>
                </div>
                <div className="space-y-2.5">
                  {sectionSummary.map((item) => (
                    <div
                      key={item.section}
                      className="flex items-center justify-between rounded-lg border border-borderSubtle bg-canvas/70 px-4 py-2.5 text-xs"
                    >
                      <span className="font-medium text-slate-200">{item.section}</span>
                      <span className="rounded bg-indigo-500/15 px-2.5 py-0.5 font-mono font-semibold text-indigo-300">
                        {item.count} question{item.count === 1 ? '' : 's'}
                      </span>
                    </div>
                  ))}
                </div>
              </div>

              <div className="card-panel p-6">
                <div className="mb-4 flex items-center gap-2">
                  <Timer className="h-4 w-4 text-cyan-400" />
                  <h2 className="text-base font-semibold text-white">Instructions Before You Begin</h2>
                </div>
                <ul className="space-y-2.5 text-xs text-slate-300">
                  <li className="flex items-start gap-2">
                    <CheckCircle2 className="mt-0.5 h-3.5 w-3.5 shrink-0 text-emerald-400" />
                    <span>
                      The countdown timer starts only when you click <strong>Start Exam Now</strong>.
                    </span>
                  </li>
                  <li className="flex items-start gap-2">
                    <CheckCircle2 className="mt-0.5 h-3.5 w-3.5 shrink-0 text-emerald-400" />
                    <span>
                      All answers auto-save to the server, so your progress recovers safely if you
                      refresh.
                    </span>
                  </li>
                  <li className="flex items-start gap-2">
                    <CheckCircle2 className="mt-0.5 h-3.5 w-3.5 shrink-0 text-emerald-400" />
                    <span>
                      <strong>Fullscreen mode is compulsory</strong> for the entire exam. Exiting
                      fullscreen pauses access and logs a proctor event until you re-enter
                      fullscreen.
                    </span>
                  </li>
                  <li className="flex items-start gap-2">
                    <CheckCircle2 className="mt-0.5 h-3.5 w-3.5 shrink-0 text-emerald-400" />
                    <span>
                      In Real Exam mode, tab switches and focus changes are logged, and the exam
                      auto-submits when time expires.
                    </span>
                  </li>
                  <li className="flex items-start gap-2">
                    <CheckCircle2 className="mt-0.5 h-3.5 w-3.5 shrink-0 text-emerald-400" />
                    <span>
                      Full question review with correct/wrong indicators and explanations unlocks
                      after submission.
                    </span>
                  </li>
                </ul>
              </div>
            </section>

            {/* Primary CTA Below All Details */}
            <section className="card-panel flex flex-col items-center justify-between gap-4 border-indigo-500/35 bg-gradient-to-r from-indigo-950/40 via-surface to-indigo-950/30 p-6 sm:flex-row">
              <div>
                <h3 className="text-base font-semibold text-white">
                  {isCompleted
                    ? 'This attempt has already been submitted.'
                    : examData.attempt.status === 'IN_PROGRESS'
                      ? 'Your exam session is currently active.'
                      : 'Everything is ready. Begin when you are prepared.'}
                </h3>
                <p className="mt-1 text-xs text-slate-400">
                  {isCompleted
                    ? 'Open the detailed report to inspect your score, answers, and explanations.'
                    : 'Click below to enter the distraction-free examination screen.'}
                </p>
              </div>

              <div className="flex w-full flex-wrap items-center justify-end gap-3 sm:w-auto">
                <Link to="/exams" className="btn-secondary text-xs">
                  Cancel
                </Link>
                {isCompleted ? (
                  <Link to={`/exams/attempt/${attemptId}/results`} className="btn-primary px-6 py-3">
                    View Results & Answers
                    <ArrowRight className="h-4 w-4" />
                  </Link>
                ) : (
                  <button
                    type="button"
                    disabled={starting}
                    onClick={() => void handleStartExam()}
                    className="btn-primary px-6 py-3"
                  >
                    <Play className="h-4 w-4" />
                    {starting
                      ? 'Entering Fullscreen...'
                      : examData.attempt.status === 'IN_PROGRESS'
                        ? 'Resume Exam Now'
                        : 'Start Exam Now'}
                    <ArrowRight className="h-4 w-4" />
                  </button>
                )}
              </div>
            </section>
          </div>
        )}
      </main>
    </div>
  );
};
