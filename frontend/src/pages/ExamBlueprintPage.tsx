import React, { useEffect, useState } from 'react';
import { Link, useLocation, useParams } from 'react-router-dom';
import { AlertTriangle, ArrowLeft, CheckCircle2, Cpu, Layers, Play, ShieldCheck } from 'lucide-react';
import { Navbar } from '../components/Navbar';
import { examService } from '../services/examService';
import { extractApiError } from '../services/apiClient';
import { GeneratedExam } from '../types/exam';

export const ExamBlueprintPage: React.FC = () => {
  const { attemptId } = useParams();
  const location = useLocation();
  const preloaded = (location.state as { generatedExam?: GeneratedExam } | null)?.generatedExam || null;

  const [examData, setExamData] = useState<GeneratedExam | null>(preloaded);
  const [loading, setLoading] = useState(!preloaded);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (preloaded || !attemptId) return;
    examService
      .getAttemptQuestions(Number(attemptId))
      .then(setExamData)
      .catch((err) => setError(extractApiError(err).message))
      .finally(() => setLoading(false));
  }, [attemptId, preloaded]);

  return (
    <div className="min-h-screen bg-canvas">
      <Navbar />

      <main className="mx-auto max-w-6xl px-4 py-8 sm:px-6 lg:px-8">
        <div className="flex flex-wrap items-center justify-between gap-4 border-b border-borderSubtle pb-5">
          <div>
            <p className="font-mono text-xs uppercase tracking-wider text-indigo-400">
              Generated Attempt #{attemptId}
            </p>
            <h1 className="mt-1 text-2xl font-bold text-white">
              {examData ? examData.attempt.examTitle : 'Randomized Exam Paper'}
            </h1>
          </div>
          <div className="flex items-center gap-3">
            {examData && (examData.attempt.status === 'SUBMITTED' || examData.attempt.status === 'TIMED_OUT') ? (
              <Link to={`/exams/attempt/${attemptId}/results`} className="btn-primary text-xs">
                View Results →
              </Link>
            ) : (
              <Link to={`/exams/attempt/${attemptId}/run`} className="btn-primary text-xs">
                <Play className="h-3.5 w-3.5" />
                {examData?.attempt.status === 'IN_PROGRESS' ? 'Resume Exam' : 'Start Exam Now'}
              </Link>
            )}
            <Link to="/exams" className="btn-secondary text-xs">
              <ArrowLeft className="h-4 w-4" />
              Back to Exam Formats
            </Link>
          </div>
        </div>

        {loading && <div className="py-12 text-center text-sm text-slate-400">Loading attempt...</div>}

        {error && (
          <div className="mt-6 rounded-lg border border-rose-500/40 bg-rose-500/10 p-4 text-xs text-rose-200">
            {error}
          </div>
        )}

        {examData && (
          <>
            <div className="mt-6 flex items-start gap-3 rounded-xl border border-indigo-500/30 bg-indigo-500/10 p-4 text-xs text-indigo-200">
              <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-indigo-400" />
              <div>
                <p className="font-semibold">
                  Randomized Exam Generated (Seed: <code className="font-mono">{examData.attempt.randomSeed}</code>)
                </p>
                <p className="mt-1 text-indigo-200/80">
                  Options have been shuffled per attempt and answer keys remain strictly protected on
                  the server. Interactive timed answering & auto-save launch in Phase 4.
                </p>
              </div>
            </div>

            {examData.poolNotices.length > 0 && (
              <div className="mt-4 flex items-start gap-3 rounded-xl border border-amber-500/40 bg-amber-500/10 p-4 text-xs text-amber-200">
                <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-amber-400" />
                <ul className="space-y-1">
                  {examData.poolNotices.map((msg, i) => (
                    <li key={i}>{msg}</li>
                  ))}
                </ul>
              </div>
            )}

            <section className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
              <div className="card-panel p-4">
                <p className="text-xs text-slate-400">Questions / Marks</p>
                <p className="mt-1 text-xl font-bold text-white">
                  {examData.attempt.totalQuestions}q · {examData.attempt.totalMarks}m
                </p>
              </div>
              <div className="card-panel p-4">
                <p className="text-xs text-slate-400">Duration</p>
                <p className="mt-1 text-xl font-bold text-white">
                  {examData.totalDurationMinutes > 0 ? `${examData.totalDurationMinutes} mins` : 'Untimed'}
                </p>
              </div>
              <div className="card-panel p-4">
                <p className="text-xs text-slate-400">Difficulty Breakdown</p>
                <p className="mt-1 font-mono text-xs text-cyan-300">
                  E:{examData.difficultyBreakdown.EASY ?? 0} · M:{examData.difficultyBreakdown.MEDIUM ?? 0} · H:{examData.difficultyBreakdown.HARD ?? 0} · X:{examData.difficultyBreakdown.EXPERT ?? 0}
                </p>
              </div>
              <div className="card-panel p-4">
                <p className="text-xs text-slate-400">Integrity</p>
                <p className="mt-1 inline-flex items-center gap-1.5 text-xs font-semibold text-emerald-300">
                  <ShieldCheck className="h-4 w-4" />
                  Server-Shuffled & Answer-Hidden
                </p>
              </div>
            </section>

            <section className="mt-8 space-y-4">
              {examData.questions.map((q) => (
                <div key={q.examQuestionId} className="card-panel p-5">
                  <div className="mb-3 flex flex-wrap items-center justify-between gap-2 text-xs">
                    <div className="flex items-center gap-2">
                      <span className="rounded bg-indigo-500/20 px-2 py-0.5 font-mono font-semibold text-indigo-300">
                        Q{q.questionOrder}
                      </span>
                      <span className="inline-flex items-center gap-1 text-slate-300">
                        <Layers className="h-3.5 w-3.5 text-indigo-400" />
                        {q.sectionType} · {q.topic}
                      </span>
                    </div>

                    <div className="flex items-center gap-2 font-mono text-[11px]">
                      <span className="rounded border border-borderSubtle bg-canvas px-2 py-0.5 text-cyan-300">
                        {q.difficulty}
                      </span>
                      <span className="inline-flex items-center gap-1 rounded border border-borderSubtle bg-canvas px-2 py-0.5 text-slate-300">
                        <Cpu className="h-3 w-3 text-emerald-400" />
                        {q.sourceLabel}
                      </span>
                    </div>
                  </div>

                  <p className="text-sm leading-relaxed text-slate-100">{q.questionText}</p>

                  {q.options.length > 0 && (
                    <div className="mt-4 grid gap-2 sm:grid-cols-2">
                      {q.options.map((opt) => (
                        <div
                          key={opt.optionId}
                          className="flex items-center gap-2.5 rounded-lg border border-borderSubtle bg-canvas/70 px-3 py-2 text-xs text-slate-300"
                        >
                          <span className="font-mono font-semibold text-indigo-400">{opt.label}.</span>
                          <span>{opt.text}</span>
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              ))}
            </section>
          </>
        )}
      </main>
    </div>
  );
};
