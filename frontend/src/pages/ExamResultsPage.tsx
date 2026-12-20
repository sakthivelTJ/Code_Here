import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import {
  ArrowLeft,
  Award,
  CheckCircle2,
  Clock,
  MinusCircle,
  ShieldAlert,
  Target,
  XCircle,
} from 'lucide-react';
import { Navbar } from '../components/Navbar';
import { examService } from '../services/examService';
import { extractApiError } from '../services/apiClient';
import { ExamResult } from '../types/exam';

export const ExamResultsPage: React.FC = () => {
  const { attemptId } = useParams();
  const [result, setResult] = useState<ExamResult | null>(null);
  const [filterMode, setFilterMode] = useState<'ALL' | 'WRONG' | 'SKIPPED' | 'CORRECT'>('ALL');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!attemptId) return;
    examService
      .getResults(Number(attemptId))
      .then(setResult)
      .catch((err) => setError(extractApiError(err).message))
      .finally(() => setLoading(false));
  }, [attemptId]);

  const filteredReviews =
    result?.questionReviews.filter((q) => {
      if (filterMode === 'WRONG') return !q.skipped && !q.correct;
      if (filterMode === 'SKIPPED') return q.skipped;
      if (filterMode === 'CORRECT') return q.correct;
      return true;
    }) || [];

  return (
    <div className="min-h-screen bg-canvas">
      <Navbar />

      <main className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
        <div className="flex flex-wrap items-center justify-between gap-4 border-b border-borderSubtle pb-5">
          <div>
            <p className="font-mono text-xs uppercase tracking-wider text-emerald-400">
              Examination Report · Attempt #{attemptId}
            </p>
            <h1 className="mt-1 text-2xl font-bold text-white">
              {result ? result.examTitle : 'Exam Results'}
            </h1>
          </div>
          <Link to="/exams" className="btn-secondary text-xs">
            <ArrowLeft className="h-4 w-4" />
            Take Another Mock
          </Link>
        </div>

        {loading && <div className="py-12 text-center text-sm text-slate-400">Loading results...</div>}

        {error && (
          <div className="mt-6 rounded-lg border border-rose-500/40 bg-rose-500/10 p-4 text-xs text-rose-200">
            {error}
          </div>
        )}

        {result && (
          <>
            {/* KPI Cards */}
            <section className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
              <div className="card-panel p-5">
                <div className="flex items-center justify-between text-xs text-slate-400">
                  <span>Final Score</span>
                  <Award className="h-4 w-4 text-indigo-400" />
                </div>
                <p className="mt-2 text-2xl font-bold text-white">
                  {result.score} / {result.totalMarks}
                </p>
                <p className="mt-1 font-mono text-xs text-slate-400">Status: {result.status}</p>
              </div>

              <div className="card-panel p-5">
                <div className="flex items-center justify-between text-xs text-slate-400">
                  <span>Accuracy</span>
                  <Target className="h-4 w-4 text-emerald-400" />
                </div>
                <p className="mt-2 text-2xl font-bold text-emerald-300">{result.accuracyPct}%</p>
                <p className="mt-1 text-xs text-slate-400">
                  {result.correctCount} correct · {result.wrongCount} wrong · {result.skippedCount} skipped
                </p>
              </div>

              <div className="card-panel p-5">
                <div className="flex items-center justify-between text-xs text-slate-400">
                  <span>Time Used</span>
                  <Clock className="h-4 w-4 text-cyan-400" />
                </div>
                <p className="mt-2 text-2xl font-bold text-white">
                  {Math.floor(result.durationUsedSeconds / 60)}m {result.durationUsedSeconds % 60}s
                </p>
                <p className="mt-1 text-xs text-slate-400">Seed: {result.randomSeed}</p>
              </div>

              <div className="card-panel p-5">
                <div className="flex items-center justify-between text-xs text-slate-400">
                  <span>Integrity Log</span>
                  <ShieldAlert className="h-4 w-4 text-amber-400" />
                </div>
                <p className="mt-2 text-2xl font-bold text-white">
                  {result.tabSwitchCount + result.focusLossCount} alerts
                </p>
                <p className="mt-1 text-xs text-slate-400">
                  Tab switches: {result.tabSwitchCount} · Focus lost: {result.focusLossCount}
                </p>
              </div>
            </section>

            {/* Section & Difficulty Breakdown */}
            <section className="mt-8 grid gap-6 lg:grid-cols-2">
              <div className="card-panel p-6">
                <h2 className="mb-4 text-base font-semibold text-white">Section Performance</h2>
                <div className="space-y-3">
                  {result.sectionBreakdown.map((sec) => (
                    <div key={sec.name} className="rounded-lg border border-borderSubtle bg-canvas/70 p-3 text-xs">
                      <div className="flex justify-between font-semibold">
                        <span className="text-indigo-300">{sec.name}</span>
                        <span>
                          {sec.score}/{sec.maxScore} ({sec.accuracyPct}%)
                        </span>
                      </div>
                      <p className="mt-1 text-slate-400">
                        Correct: {sec.correct} · Wrong: {sec.wrong} · Skipped: {sec.skipped}
                      </p>
                    </div>
                  ))}
                </div>
              </div>

              <div className="card-panel p-6">
                <h2 className="mb-4 text-base font-semibold text-white">Topic Performance</h2>
                <div className="space-y-3">
                  {result.topicBreakdown.map((tp) => (
                    <div key={tp.name} className="rounded-lg border border-borderSubtle bg-canvas/70 p-3 text-xs">
                      <div className="flex justify-between font-semibold">
                        <span className="text-cyan-300">{tp.name}</span>
                        <span>
                          {tp.correct}/{tp.total} correct ({tp.accuracyPct}%)
                        </span>
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            </section>

            {/* Proctor Events Log */}
            {result.proctorEvents.length > 0 && (
              <section className="card-panel mt-6 p-6">
                <h2 className="mb-3 text-base font-semibold text-amber-300">Proctor Event Timeline</h2>
                <div className="max-h-40 space-y-1.5 overflow-y-auto font-mono text-xs text-slate-300">
                  {result.proctorEvents.map((ev, idx) => (
                    <div key={idx} className="flex justify-between border-b border-borderSubtle/50 py-1">
                      <span>
                        {ev.eventType} {ev.details ? `— ${ev.details}` : ''}
                      </span>
                      <span className="text-slate-500">
                        {new Date(ev.occurredAt).toLocaleTimeString()}
                      </span>
                    </div>
                  ))}
                </div>
              </section>
            )}

            {/* Question-by-Question Solution Review */}
            <section className="mt-8">
              <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
                <h2 className="text-lg font-bold text-white">Detailed Question Review</h2>
                <div className="flex gap-2">
                  {(['ALL', 'WRONG', 'SKIPPED', 'CORRECT'] as const).map((mode) => (
                    <button
                      key={mode}
                      type="button"
                      onClick={() => setFilterMode(mode)}
                      className={
                        filterMode === mode
                          ? 'btn-primary px-3 py-1.5 text-xs'
                          : 'btn-secondary px-3 py-1.5 text-xs'
                      }
                    >
                      {mode}
                    </button>
                  ))}
                </div>
              </div>

              <div className="space-y-4">
                {filteredReviews.map((q) => (
                  <div key={q.examQuestionId} className="card-panel p-5">
                    <div className="mb-3 flex flex-wrap items-center justify-between gap-2 text-xs">
                      <div className="flex items-center gap-2">
                        <span className="rounded bg-indigo-500/20 px-2 py-0.5 font-mono font-semibold text-indigo-300">
                          Q{q.questionOrder}
                        </span>
                        <span className="text-slate-300">
                          {q.sectionType} · {q.topic} · {q.difficulty}
                        </span>
                      </div>

                      <div className="flex items-center gap-2 font-mono">
                        <span className="text-slate-400">{q.timeSpentSeconds}s</span>
                        {q.skipped ? (
                          <span className="inline-flex items-center gap-1 text-slate-400">
                            <MinusCircle className="h-4 w-4" /> Skipped
                          </span>
                        ) : q.correct ? (
                          <span className="inline-flex items-center gap-1 text-emerald-400">
                            <CheckCircle2 className="h-4 w-4" /> +{q.marksAwarded}m
                          </span>
                        ) : (
                          <span className="inline-flex items-center gap-1 text-rose-400">
                            <XCircle className="h-4 w-4" /> {q.marksAwarded}m
                          </span>
                        )}
                      </div>
                    </div>

                    <p className="text-sm text-slate-100">{q.questionText}</p>

                    <div className="mt-3 grid gap-2 sm:grid-cols-2">
                      {q.options.map((opt) => {
                        const isChosen = q.selectedOptionId === opt.optionId;
                        const isRight = q.correctOptionId === opt.optionId;
                        let style = 'border-borderSubtle bg-canvas/70 text-slate-300';
                        if (isRight) {
                          style = 'border-emerald-500 bg-emerald-500/15 text-emerald-200';
                        } else if (isChosen && !isRight) {
                          style = 'border-rose-500 bg-rose-500/15 text-rose-200';
                        }
                        return (
                          <div key={opt.optionId} className={`rounded-lg border px-3 py-2 text-xs ${style}`}>
                            <span className="mr-2 font-mono font-bold">{opt.label}.</span>
                            {opt.text}
                            {isRight && <span className="ml-2 font-mono text-[10px]">(Correct)</span>}
                            {isChosen && !isRight && (
                              <span className="ml-2 font-mono text-[10px]">(Your Choice)</span>
                            )}
                          </div>
                        );
                      })}
                    </div>

                    {(q.explanation || q.solutionSteps) && (
                      <div className="mt-4 rounded-lg border border-borderSubtle bg-canvas/80 p-3.5 text-xs text-slate-300">
                        {q.explanation && <p className="leading-relaxed">{q.explanation}</p>}
                        {q.solutionSteps && (
                          <pre className="mt-2 whitespace-pre-wrap font-mono text-[11px] text-slate-400">
                            {q.solutionSteps}
                          </pre>
                        )}
                        {q.formulaHint && (
                          <p className="mt-2 font-mono text-[11px] text-indigo-300">
                            Formula: {q.formulaHint}
                          </p>
                        )}
                      </div>
                    )}
                  </div>
                ))}
              </div>
            </section>
          </>
        )}
      </main>
    </div>
  );
};
