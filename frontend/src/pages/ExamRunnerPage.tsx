import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import {
  AlertTriangle,
  Bookmark,
  CheckCircle2,
  ChevronLeft,
  ChevronRight,
  Clock,
  Eraser,
  Eye,
  Lock,
  Maximize2,
  Moon,
  Send,
  ShieldAlert,
  Sun,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import { appConfig } from '../config/appConfig';
import { examService } from '../services/examService';
import { extractApiError } from '../services/apiClient';
import {
  ExamSession,
  PracticeFeedback,
  SavedResponseItem,
} from '../types/exam';

function formatTimer(totalSec: number): string {
  const safe = Math.max(0, totalSec);
  const hrs = Math.floor(safe / 3600);
  const mins = Math.floor((safe % 3600) / 60);
  const secs = safe % 60;
  const pad = (n: number) => String(n).padStart(2, '0');
  return hrs > 0 ? `${pad(hrs)}:${pad(mins)}:${pad(secs)}` : `${pad(mins)}:${pad(secs)}`;
}

export const ExamRunnerPage: React.FC = () => {
  const { attemptId } = useParams();
  const numericAttemptId = Number(attemptId);
  const navigate = useNavigate();
  const { user } = useAuth();
  const { isDark: darkExamTheme, toggleTheme } = useTheme();

  const [session, setSession] = useState<ExamSession | null>(null);
  const [responses, setResponses] = useState<Record<number, SavedResponseItem>>({});
  const [feedbackMap, setFeedbackMap] = useState<Record<number, PracticeFeedback>>({});
  const [currentIndex, setCurrentIndex] = useState(0);
  const [remainingSeconds, setRemainingSeconds] = useState<number | null>(null);

  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [saveBanner, setSaveBanner] = useState<string>('Synced');
  const [submitting, setSubmitting] = useState(false);
  const [showConfirmSubmit, setShowConfirmSubmit] = useState(false);
  const [isFullscreen, setIsFullscreen] = useState<boolean>(() =>
    Boolean(document.fullscreenElement)
  );
  const [fullscreenError, setFullscreenError] = useState<string | null>(null);
  const [fullscreenExitCount, setFullscreenExitCount] = useState(0);
  const [tabSwitches, setTabSwitches] = useState(0);
  const [focusLosses, setFocusLosses] = useState(0);
  const [proctorWarning, setProctorWarning] = useState<string | null>(null);

  const activeQuestionStartRef = useRef<number>(Date.now());
  const autoSubmittedRef = useRef<boolean>(false);

  // Load / Resume session from server
  useEffect(() => {
    if (!numericAttemptId) return;
    examService
      .startOrResume(numericAttemptId)
      .then((data) => {
        setSession(data);
        setRemainingSeconds(data.remainingSeconds);
        setTabSwitches(data.tabSwitchCount);
        setFocusLosses(data.focusLossCount);

        const map: Record<number, SavedResponseItem> = {};
        data.questions.forEach((q) => {
          map[q.examQuestionId] = {
            examQuestionId: q.examQuestionId,
            selectedOptionId: null,
            markedForReview: false,
            visited: false,
            timeSpentSeconds: 0,
          };
        });
        data.savedResponses.forEach((sr) => {
          map[sr.examQuestionId] = sr;
        });
        setResponses(map);

        // Jump to first question in active section
        const firstActiveIdx = data.questions.findIndex(
          (q) => q.sectionOrder === data.activeSectionOrder
        );
        setCurrentIndex(firstActiveIdx >= 0 ? firstActiveIdx : 0);
        setIsFullscreen(Boolean(document.fullscreenElement));
      })
      .catch((err) => {
        const apiErr = extractApiError(err);
        if (apiErr.status === 409) {
          navigate(`/exams/attempt/${numericAttemptId}/results`, { replace: true });
          return;
        }
        setLoadError(apiErr.message);
      })
      .finally(() => setLoading(false));
  }, [numericAttemptId, navigate]);

  const currentQuestion = session?.questions[currentIndex] || null;
  const currentResponse = currentQuestion ? responses[currentQuestion.examQuestionId] : undefined;

  const isQuestionLocked = useCallback(
    (sectionOrder: number) => {
      if (!session) return false;
      return (
        session.examMode === 'REAL_EXAM' &&
        session.sectionNavigationLocked &&
        sectionOrder !== session.activeSectionOrder
      );
    },
    [session]
  );

  const handleFinalSubmit = useCallback(async () => {
    if (!numericAttemptId || submitting) return;
    setSubmitting(true);
    try {
      await examService.submitExam(numericAttemptId);
      if (document.fullscreenElement) {
        await document.exitFullscreen().catch(() => {});
      }
      navigate(`/exams/attempt/${numericAttemptId}/results`, { replace: true });
    } catch (err) {
      setSaveBanner(extractApiError(err).message);
      setSubmitting(false);
    }
  }, [numericAttemptId, submitting, navigate]);

  // Server-authoritative countdown ticker
  useEffect(() => {
    if (remainingSeconds === null || !session) return;
    if (remainingSeconds <= 0) {
      if (!autoSubmittedRef.current) {
        autoSubmittedRef.current = true;
        void handleFinalSubmit();
      }
      return;
    }
    const timer = window.setInterval(() => {
      setRemainingSeconds((prev) => {
        if (prev === null) return null;
        if (prev <= 1) {
          if (!autoSubmittedRef.current) {
            autoSubmittedRef.current = true;
            void handleFinalSubmit();
          }
          return 0;
        }
        return prev - 1;
      });
    }, 1000);
    return () => window.clearInterval(timer);
  }, [remainingSeconds !== null, session, handleFinalSubmit]);

  // Anti-cheat listeners (tab switch, focus loss, fullscreen exit)
  useEffect(() => {
    if (!session) return;

    const onVisibility = () => {
      if (document.hidden) {
        setTabSwitches((c) => c + 1);
        setProctorWarning('Tab switch detected and logged.');
        void examService.logProctorEvent(numericAttemptId, 'TAB_SWITCH', 'Browser tab hidden');
      }
    };

    const onBlur = () => {
      setFocusLosses((c) => c + 1);
      void examService.logProctorEvent(numericAttemptId, 'FOCUS_LOST', 'Window lost focus');
    };

    const onFullscreen = () => {
      const active = Boolean(document.fullscreenElement);
      setIsFullscreen(active);
      if (active) {
        setFullscreenError(null);
      } else {
        setFullscreenExitCount((c) => c + 1);
        setProctorWarning('Fullscreen mode is compulsory. Re-enter fullscreen to continue.');
        void examService.logProctorEvent(numericAttemptId, 'FULLSCREEN_EXIT', 'Exited fullscreen');
      }
    };

    document.addEventListener('visibilitychange', onVisibility);
    window.addEventListener('blur', onBlur);
    document.addEventListener('fullscreenchange', onFullscreen);
    return () => {
      document.removeEventListener('visibilitychange', onVisibility);
      window.removeEventListener('blur', onBlur);
      document.removeEventListener('fullscreenchange', onFullscreen);
    };
  }, [session, numericAttemptId]);

  const computeElapsedForCurrent = useCallback(() => {
    if (!currentQuestion) return 0;
    const prevSpent = responses[currentQuestion.examQuestionId]?.timeSpentSeconds ?? 0;
    const delta = Math.max(0, Math.round((Date.now() - activeQuestionStartRef.current) / 1000));
    activeQuestionStartRef.current = Date.now();
    return prevSpent + delta;
  }, [currentQuestion, responses]);

  const persistQuestionState = useCallback(
    async (
      examQuestionId: number,
      selectedOptionId: number | null,
      markedForReview: boolean,
      checkAnswer = false
    ) => {
      const timeSpent = computeElapsedForCurrent();
      setResponses((prev) => ({
        ...prev,
        [examQuestionId]: {
          examQuestionId,
          selectedOptionId,
          markedForReview,
          visited: true,
          timeSpentSeconds: timeSpent,
        },
      }));
      setSaveBanner('Saving...');

      try {
        const res = await examService.saveResponse(numericAttemptId, {
          examQuestionId,
          selectedOptionId,
          markedForReview,
          visited: true,
          timeSpentSeconds: timeSpent,
          checkAnswer,
        });
        if (res.timedOut) {
          navigate(`/exams/attempt/${numericAttemptId}/results`, { replace: true });
          return;
        }
        if (res.practiceFeedback) {
          setFeedbackMap((prev) => ({
            ...prev,
            [examQuestionId]: res.practiceFeedback!,
          }));
        }
        setSaveBanner('Auto-saved');
      } catch (err) {
        setSaveBanner(extractApiError(err).message);
      }
    },
    [computeElapsedForCurrent, numericAttemptId, navigate]
  );

  const goToIndex = useCallback(
    (nextIdx: number) => {
      if (!session || nextIdx < 0 || nextIdx >= session.questions.length) return;
      const target = session.questions[nextIdx];
      if (isQuestionLocked(target.sectionOrder)) return;
      activeQuestionStartRef.current = Date.now();
      setCurrentIndex(nextIdx);
      setResponses((prev) => {
        const cur = prev[target.examQuestionId];
        if (!cur || cur.visited) return prev;
        return {
          ...prev,
          [target.examQuestionId]: { ...cur, visited: true },
        };
      });
    },
    [session, isQuestionLocked]
  );

  const handleSelectOption = useCallback(
    (optionId: number) => {
      if (!currentQuestion || isQuestionLocked(currentQuestion.sectionOrder)) return;
      const marked = currentResponse?.markedForReview ?? false;
      void persistQuestionState(currentQuestion.examQuestionId, optionId, marked, false);
    },
    [currentQuestion, currentResponse, isQuestionLocked, persistQuestionState]
  );

  const handleClearResponse = () => {
    if (!currentQuestion || isQuestionLocked(currentQuestion.sectionOrder)) return;
    const marked = currentResponse?.markedForReview ?? false;
    void persistQuestionState(currentQuestion.examQuestionId, null, marked, false);
  };

  const handleSaveAndNext = async () => {
    if (!currentQuestion || !session) return;
    await persistQuestionState(
      currentQuestion.examQuestionId,
      currentResponse?.selectedOptionId ?? null,
      currentResponse?.markedForReview ?? false,
      false
    );
    const nextIdx = session.questions.findIndex(
      (q, idx) => idx > currentIndex && !isQuestionLocked(q.sectionOrder)
    );
    if (nextIdx >= 0) goToIndex(nextIdx);
  };

  const handleMarkAndNext = async () => {
    if (!currentQuestion || !session) return;
    await persistQuestionState(
      currentQuestion.examQuestionId,
      currentResponse?.selectedOptionId ?? null,
      !(currentResponse?.markedForReview ?? false),
      false
    );
    const nextIdx = session.questions.findIndex(
      (q, idx) => idx > currentIndex && !isQuestionLocked(q.sectionOrder)
    );
    if (nextIdx >= 0) goToIndex(nextIdx);
  };

  const handleAdvanceSection = async () => {
    if (!session) return;
    try {
      const updated = await examService.advanceSection(numericAttemptId);
      setSession(updated);
      const idx = updated.questions.findIndex(
        (q) => q.sectionOrder === updated.activeSectionOrder
      );
      if (idx >= 0) {
        activeQuestionStartRef.current = Date.now();
        setCurrentIndex(idx);
      }
    } catch (err) {
      setSaveBanner(extractApiError(err).message);
    }
  };

  // Keyboard shortcuts: 1-4 select options, ArrowRight/Left navigate, M marks for review
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (!isFullscreen || showConfirmSubmit || !currentQuestion) return;
      const tag = (e.target as HTMLElement)?.tagName;
      if (tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT') return;

      if (e.key >= '1' && e.key <= '4') {
        const idx = Number(e.key) - 1;
        const opt = currentQuestion.options[idx];
        if (opt) handleSelectOption(opt.optionId);
      } else if (e.key === 'ArrowRight') {
        goToIndex(currentIndex + 1);
      } else if (e.key === 'ArrowLeft') {
        goToIndex(currentIndex - 1);
      } else if (e.key.toLowerCase() === 'm') {
        void persistQuestionState(
          currentQuestion.examQuestionId,
          currentResponse?.selectedOptionId ?? null,
          !(currentResponse?.markedForReview ?? false),
          false
        );
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [
    isFullscreen,
    showConfirmSubmit,
    currentQuestion,
    currentIndex,
    currentResponse,
    handleSelectOption,
    goToIndex,
    persistQuestionState,
  ]);

  const counts = useMemo(() => {
    const list = Object.values(responses);
    const answered = list.filter((r) => r.selectedOptionId !== null).length;
    const marked = list.filter((r) => r.markedForReview).length;
    const unanswered = list.length - answered;
    return { answered, marked, unanswered, total: list.length };
  }, [responses]);

  const enterFullscreen = async () => {
    setFullscreenError(null);
    try {
      if (!document.fullscreenElement) {
        await document.documentElement.requestFullscreen();
      }
      setIsFullscreen(Boolean(document.fullscreenElement));
    } catch {
      setFullscreenError(
        'Browser blocked fullscreen automatically. Please allow fullscreen permission or press F11 / click the button again.'
      );
    }
  };

  if (loading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-canvas text-sm text-slate-300">
        Initializing server-synced examination session...
      </div>
    );
  }

  if (loadError || !session || !currentQuestion) {
    return (
      <div className="flex min-h-screen flex-col items-center justify-center gap-4 bg-canvas px-4 text-center">
        <p className="text-sm text-rose-300">{loadError || 'Unable to load examination session.'}</p>
        <button type="button" onClick={() => navigate('/exams')} className="btn-secondary">
          Return to Exam Formats
        </button>
      </div>
    );
  }

  const maxSectionOrder = Math.max(...session.sections.map((s) => s.sectionOrder), 1);
  const canAdvanceSection =
    session.examMode === 'REAL_EXAM' &&
    session.sectionNavigationLocked &&
    session.activeSectionOrder < maxSectionOrder;

  const themeBg = 'bg-canvas text-ink';
  const cardBg = 'border-borderSubtle bg-surface';
  const subText = darkExamTheme ? 'text-slate-400' : 'text-slate-600';
  const activeFeedback = feedbackMap[currentQuestion.examQuestionId];

  return (
    <div
      className={`min-h-screen ${themeBg} ${
        currentQuestion.questionType === 'CODING' ? 'select-text' : 'select-none'
      }`}
      onCopy={(e) => {
        if (session.examMode === 'REAL_EXAM' && currentQuestion.questionType !== 'CODING') {
          e.preventDefault();
          void examService.logProctorEvent(numericAttemptId, 'COPY_ATTEMPT', 'Copy blocked');
          setProctorWarning('Copy is disabled during Real Exam aptitude sections.');
        }
      }}
      onPaste={(e) => {
        if (session.examMode === 'REAL_EXAM' && currentQuestion.questionType !== 'CODING') {
          e.preventDefault();
          void examService.logProctorEvent(numericAttemptId, 'PASTE_ATTEMPT', 'Paste blocked');
        }
      }}
    >
      {/* Top Examination Bar */}
      <header className={`border-b px-4 py-3 ${cardBg}`}>
        <div className="mx-auto flex max-w-[1440px] flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-3">
            <span className="rounded bg-indigo-600 px-2 py-0.5 font-mono text-xs font-bold text-white">
              {appConfig.appName}
            </span>
            <div>
              <h1 className="text-sm font-bold">{session.examTitle}</h1>
              <p className={`text-[11px] ${subText}`}>
                {session.examMode === 'REAL_EXAM' ? 'Real Exam Mode' : 'Practice Mode'} · Attempt #
                {session.attemptId}
              </p>
            </div>
          </div>

          <div className="flex items-center gap-2.5">
            <span className="rounded border border-emerald-500/30 bg-emerald-500/10 px-2.5 py-1 font-mono text-[11px] text-emerald-400">
              {saveBanner}
            </span>

            {(tabSwitches > 0 || focusLosses > 0) && (
              <span className="inline-flex items-center gap-1 rounded border border-amber-500/40 bg-amber-500/10 px-2.5 py-1 text-[11px] text-amber-400">
                <ShieldAlert className="h-3.5 w-3.5" />
                Tabs: {tabSwitches} · Focus: {focusLosses}
              </span>
            )}

            <button
              type="button"
              onClick={toggleTheme}
              className="inline-flex items-center gap-1.5 rounded-lg border border-borderSubtle px-2.5 py-1.5 text-xs font-medium hover:bg-indigo-500/10"
              title={darkExamTheme ? 'Switch to Bright Mode' : 'Switch to Dark Mode'}
            >
              {darkExamTheme ? (
                <>
                  <Sun className="h-3.5 w-3.5 text-amber-400" />
                  <span className="hidden sm:inline">Bright</span>
                </>
              ) : (
                <>
                  <Moon className="h-3.5 w-3.5 text-indigo-600" />
                  <span className="hidden sm:inline">Dark</span>
                </>
              )}
            </button>

            {isFullscreen ? (
              <span
                className="inline-flex items-center gap-1 rounded-lg border border-emerald-500/30 bg-emerald-500/10 px-2.5 py-1.5 text-[11px] font-medium text-emerald-300"
                title="Compulsory Fullscreen Active"
              >
                <Lock className="h-3.5 w-3.5" />
                Fullscreen
              </span>
            ) : (
              <button
                type="button"
                onClick={() => void enterFullscreen()}
                className="inline-flex items-center gap-1 rounded-lg border border-rose-500/40 bg-rose-500/15 px-2.5 py-1.5 text-[11px] font-semibold text-rose-200 hover:bg-rose-500/25"
                title="Enter Fullscreen"
              >
                <Maximize2 className="h-3.5 w-3.5" />
                Enter Fullscreen
              </button>
            )}
          </div>
        </div>
      </header>

      {proctorWarning && (
        <div className="border-b border-amber-500/30 bg-amber-500/15 px-4 py-2 text-center text-xs text-amber-300">
          {proctorWarning}
        </div>
      )}

      {/* 3-Panel Main Workspace */}
      <div className="mx-auto grid max-w-[1440px] gap-4 p-4 lg:grid-cols-[270px_1fr_270px]">
        {/* LEFT PANEL: Question Navigation Palette */}
        <aside className={`rounded-xl border p-4 ${cardBg}`}>
          <h2 className="text-xs font-semibold uppercase tracking-wider text-indigo-400">
            Question Palette
          </h2>

          <div className="mt-3 space-y-4">
            {session.sections.map((sec) => {
              const secQuestions = session.questions.filter(
                (q) => q.sectionOrder === sec.sectionOrder
              );
              if (secQuestions.length === 0) return null;
              const locked = isQuestionLocked(sec.sectionOrder);

              return (
                <div key={sec.sectionId}>
                  <div className="mb-2 flex items-center justify-between text-[11px] font-semibold">
                    <span className="truncate">{sec.title}</span>
                    {locked && <Lock className="h-3.5 w-3.5 text-slate-500" />}
                  </div>
                  <div className="grid grid-cols-5 gap-1.5">
                    {secQuestions.map((q) => {
                      const idx = session.questions.findIndex(
                        (item) => item.examQuestionId === q.examQuestionId
                      );
                      const resp = responses[q.examQuestionId];
                      const isCurrent = idx === currentIndex;
                      const answered = resp?.selectedOptionId !== null && resp?.selectedOptionId !== undefined;
                      const marked = resp?.markedForReview;

                      let colorClass = darkExamTheme
                        ? 'border-borderSubtle bg-canvas text-slate-400'
                        : 'border-slate-300 bg-slate-100 text-slate-700';

                      if (answered && marked) {
                        colorClass = 'border-violet-500 bg-violet-600/30 text-violet-200';
                      } else if (answered) {
                        colorClass = 'border-emerald-500 bg-emerald-600/25 text-emerald-300';
                      } else if (marked) {
                        colorClass = 'border-amber-500 bg-amber-500/25 text-amber-300';
                      } else if (resp?.visited) {
                        colorClass = 'border-rose-500/50 bg-rose-500/15 text-rose-300';
                      }

                      return (
                        <button
                          key={q.examQuestionId}
                          type="button"
                          disabled={locked}
                          onClick={() => goToIndex(idx)}
                          className={`h-9 rounded-lg border font-mono text-xs font-semibold ${colorClass} ${
                            isCurrent ? 'ring-2 ring-indigo-400' : ''
                          } ${locked ? 'cursor-not-allowed opacity-40' : 'hover:opacity-90'}`}
                        >
                          {q.questionOrder}
                        </button>
                      );
                    })}
                  </div>
                </div>
              );
            })}
          </div>

          <div className={`mt-5 grid grid-cols-2 gap-2 border-t border-borderSubtle pt-4 text-[11px] ${subText}`}>
            <span className="flex items-center gap-1.5">
              <span className="h-2.5 w-2.5 rounded bg-emerald-500" /> Answered
            </span>
            <span className="flex items-center gap-1.5">
              <span className="h-2.5 w-2.5 rounded bg-amber-500" /> Marked
            </span>
            <span className="flex items-center gap-1.5">
              <span className="h-2.5 w-2.5 rounded bg-violet-500" /> Ans+Marked
            </span>
            <span className="flex items-center gap-1.5">
              <span className="h-2.5 w-2.5 rounded bg-rose-500/70" /> Unanswered
            </span>
          </div>
        </aside>

        {/* CENTER PANEL: Question Statement & Options */}
        <section className={`flex flex-col justify-between rounded-xl border p-6 ${cardBg}`}>
          <div>
            <div className="flex flex-wrap items-center justify-between gap-2 border-b border-borderSubtle pb-4">
              <div className="flex items-center gap-2">
                <span className="rounded bg-indigo-500/20 px-2.5 py-1 font-mono text-xs font-bold text-indigo-400">
                  Question {currentQuestion.questionOrder} of {session.questions.length}
                </span>
                <span className={`text-xs ${subText}`}>
                  {currentQuestion.sectionType} · {currentQuestion.topic}
                </span>
              </div>
              <div className="flex items-center gap-2 font-mono text-xs">
                <span className="rounded border border-borderSubtle px-2 py-0.5">
                  {currentQuestion.difficulty}
                </span>
                <span className="text-emerald-400">+{currentQuestion.marks}m</span>
              </div>
            </div>

            {currentQuestion.questionType === 'CODING' && (
              <div className="mt-4 rounded-lg border border-amber-500/40 bg-amber-500/10 p-3 text-xs text-amber-300 md:hidden">
                Please use a larger screen (tablet or desktop) for coding problems.
              </div>
            )}

            <p className="mt-5 whitespace-pre-line text-base leading-relaxed">
              {currentQuestion.questionText}
            </p>

            <div className="mt-6 space-y-3">
              {currentQuestion.options.map((opt, idx) => {
                const isSelected = currentResponse?.selectedOptionId === opt.optionId;
                return (
                  <button
                    key={opt.optionId}
                    type="button"
                    onClick={() => handleSelectOption(opt.optionId)}
                    className={`flex w-full items-center gap-3 rounded-xl border px-4 py-3.5 text-left text-sm transition ${
                      isSelected
                        ? 'border-indigo-500 bg-indigo-500/15 ring-1 ring-indigo-500'
                        : darkExamTheme
                          ? 'border-borderSubtle bg-canvas/70 hover:border-slate-500'
                          : 'border-slate-300 bg-slate-50 hover:border-slate-400'
                    }`}
                  >
                    <span
                      className={`flex h-7 w-7 shrink-0 items-center justify-center rounded-md font-mono text-xs font-bold ${
                        isSelected
                          ? 'bg-indigo-600 text-white'
                          : 'border border-borderSubtle text-indigo-400'
                      }`}
                    >
                      {opt.label}
                    </span>
                    <span className="flex-1">{opt.text}</span>
                    <span className={`hidden font-mono text-[10px] sm:inline ${subText}`}>
                      [{idx + 1}]
                    </span>
                  </button>
                );
              })}
            </div>

            {/* Practice Mode Immediate Explanation */}
            {session.examMode === 'PRACTICE' && (
              <div className="mt-6">
                <button
                  type="button"
                  disabled={!currentResponse?.selectedOptionId}
                  onClick={() => {
                    if (currentResponse?.selectedOptionId) {
                      void persistQuestionState(
                        currentQuestion.examQuestionId,
                        currentResponse.selectedOptionId,
                        currentResponse.markedForReview,
                        true
                      );
                    }
                  }}
                  className="btn-secondary text-xs disabled:opacity-40"
                >
                  <Eye className="h-3.5 w-3.5" />
                  Check Answer & Show Explanation
                </button>

                {activeFeedback && (
                  <div
                    className={`mt-4 rounded-xl border p-4 text-xs ${
                      activeFeedback.correct
                        ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-200'
                        : 'border-rose-500/40 bg-rose-500/10 text-rose-200'
                    }`}
                  >
                    <p className="font-bold">
                      {activeFeedback.correct ? 'Correct Answer!' : 'Incorrect Answer'}
                    </p>
                    {activeFeedback.explanation && (
                      <p className="mt-2 leading-relaxed">{activeFeedback.explanation}</p>
                    )}
                    {activeFeedback.solutionSteps && (
                      <pre className="mt-2 whitespace-pre-wrap font-mono text-[11px] opacity-90">
                        {activeFeedback.solutionSteps}
                      </pre>
                    )}
                  </div>
                )}
              </div>
            )}
          </div>

          {/* Bottom Navigation Bar */}
          <div className="mt-8 flex flex-wrap items-center justify-between gap-2 border-t border-borderSubtle pt-4">
            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                disabled={currentIndex === 0 || isQuestionLocked(session.questions[currentIndex - 1]?.sectionOrder)}
                onClick={() => goToIndex(currentIndex - 1)}
                className="btn-secondary px-3 py-2 text-xs disabled:opacity-40"
              >
                <ChevronLeft className="h-4 w-4" />
                Previous
              </button>
              <button
                type="button"
                onClick={handleClearResponse}
                className="btn-secondary px-3 py-2 text-xs"
              >
                <Eraser className="h-3.5 w-3.5" />
                Clear
              </button>
              <button
                type="button"
                onClick={() => void handleMarkAndNext()}
                className="btn-secondary px-3 py-2 text-xs"
              >
                <Bookmark className="h-3.5 w-3.5 text-amber-400" />
                {currentResponse?.markedForReview ? 'Unmark & Next' : 'Mark & Next'}
              </button>
            </div>

            <div className="flex gap-2">
              {canAdvanceSection && (
                <button
                  type="button"
                  onClick={() => void handleAdvanceSection()}
                  className="rounded-lg border border-amber-500/40 bg-amber-500/15 px-3 py-2 text-xs font-semibold text-amber-300 hover:bg-amber-500/25"
                >
                  Unlock Next Section →
                </button>
              )}
              <button
                type="button"
                onClick={() => void handleSaveAndNext()}
                className="btn-primary px-4 py-2 text-xs"
              >
                Save & Next
                <ChevronRight className="h-4 w-4" />
              </button>
            </div>
          </div>
        </section>

        {/* RIGHT PANEL: Timer, Candidate Info, Submit */}
        <aside className={`flex flex-col justify-between rounded-xl border p-4 ${cardBg}`}>
          <div className="space-y-5">
            <div className="rounded-xl border border-indigo-500/30 bg-indigo-500/10 p-4 text-center">
              <p className="flex items-center justify-center gap-1.5 text-[11px] font-semibold uppercase tracking-wider text-indigo-300">
                <Clock className="h-3.5 w-3.5" />
                {remainingSeconds !== null ? 'Time Remaining' : 'Practice Timer'}
              </p>
              <p
                className={`mt-2 font-mono text-3xl font-extrabold ${
                  remainingSeconds !== null && remainingSeconds <= 60
                    ? 'text-rose-400'
                    : 'text-white'
                }`}
              >
                {remainingSeconds !== null ? formatTimer(remainingSeconds) : 'UNTIMED'}
              </p>
            </div>

            <div className="rounded-lg border border-borderSubtle p-3 text-xs">
              <p className={`text-[11px] uppercase tracking-wider ${subText}`}>Candidate</p>
              <p className="mt-1 font-semibold">{user?.fullName}</p>
              <p className={`font-mono text-[11px] ${subText}`}>{user?.email}</p>
            </div>

            <div className="space-y-2 text-xs">
              <p className="font-semibold">Progress Summary</p>
              <div className="flex justify-between">
                <span className={subText}>Answered</span>
                <span className="font-mono font-bold text-emerald-400">{counts.answered}</span>
              </div>
              <div className="flex justify-between">
                <span className={subText}>Marked for Review</span>
                <span className="font-mono font-bold text-amber-400">{counts.marked}</span>
              </div>
              <div className="flex justify-between">
                <span className={subText}>Not Answered</span>
                <span className="font-mono font-bold text-slate-300">{counts.unanswered}</span>
              </div>
            </div>

            <div className={`rounded-lg border border-borderSubtle p-3 text-[11px] ${subText}`}>
              Shortcuts: <code className="font-mono">1-4</code> select ·{' '}
              <code className="font-mono">←/→</code> navigate ·{' '}
              <code className="font-mono">M</code> mark
            </div>
          </div>

          <button
            type="button"
            onClick={() => setShowConfirmSubmit(true)}
            className="mt-6 inline-flex w-full items-center justify-center gap-2 rounded-lg bg-emerald-600 px-4 py-3 text-sm font-bold text-white hover:bg-emerald-500"
          >
            <Send className="h-4 w-4" />
            Submit Exam
          </button>
        </aside>
      </div>

      {/* Compulsory Fullscreen Blocking Gate */}
      {!isFullscreen && !showConfirmSubmit && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/95 p-4 backdrop-blur-md">
          <div className="card-panel w-full max-w-md border-indigo-500/40 p-6 text-center">
            <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-full border border-indigo-500/40 bg-indigo-500/15 text-indigo-300">
              <Maximize2 className="h-6 w-6" />
            </div>
            <h2 className="mt-4 text-lg font-bold text-white">
              Fullscreen Mode Is Compulsory
            </h2>
            <p className="mt-2 text-xs leading-relaxed text-slate-300">
              You must stay in fullscreen mode for the entire duration of the exam. The exam
              questions and controls remain locked until you enter fullscreen.
            </p>

            {fullscreenExitCount > 0 && (
              <div className="mt-3 rounded-lg border border-amber-500/40 bg-amber-500/10 px-3 py-2 text-xs text-amber-200">
                Fullscreen exit #{fullscreenExitCount} has been recorded in your proctoring log.
              </div>
            )}

            {fullscreenError && (
              <div className="mt-3 rounded-lg border border-rose-500/40 bg-rose-500/10 px-3 py-2 text-xs text-rose-200">
                {fullscreenError}
              </div>
            )}

            <div className="mt-6 flex flex-col gap-2.5">
              <button
                type="button"
                onClick={() => void enterFullscreen()}
                className="btn-primary w-full justify-center py-2.5 text-xs"
              >
                <Maximize2 className="h-4 w-4" />
                Enter Fullscreen to Continue Exam
              </button>
              <button
                type="button"
                onClick={() => setShowConfirmSubmit(true)}
                className="btn-secondary w-full justify-center text-xs"
              >
                <Send className="h-3.5 w-3.5" />
                Submit & End Exam
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Submit Confirmation Modal */}
      {showConfirmSubmit && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4">
          <div className="card-panel w-full max-w-md p-6">
            <div className="flex items-center gap-2 text-amber-400">
              <AlertTriangle className="h-5 w-5" />
              <h2 className="text-lg font-bold text-white">Confirm Exam Submission</h2>
            </div>
            <p className="mt-2 text-xs text-slate-300">
              Once submitted, you cannot change your answers. Review your summary:
            </p>
            <div className="mt-4 space-y-2 rounded-lg border border-borderSubtle bg-canvas p-4 text-xs">
              <div className="flex justify-between">
                <span>Total Questions</span>
                <span className="font-mono font-bold">{counts.total}</span>
              </div>
              <div className="flex justify-between text-emerald-300">
                <span>Answered</span>
                <span className="font-mono font-bold">{counts.answered}</span>
              </div>
              <div className="flex justify-between text-amber-300">
                <span>Marked for Review</span>
                <span className="font-mono font-bold">{counts.marked}</span>
              </div>
              <div className="flex justify-between text-rose-300">
                <span>Skipped / Unanswered</span>
                <span className="font-mono font-bold">{counts.unanswered}</span>
              </div>
            </div>
            <div className="mt-6 flex justify-end gap-3">
              <button
                type="button"
                onClick={() => setShowConfirmSubmit(false)}
                className="btn-secondary text-xs"
              >
                Return to Exam
              </button>
              <button
                type="button"
                disabled={submitting}
                onClick={() => void handleFinalSubmit()}
                className="inline-flex items-center gap-2 rounded-lg bg-emerald-600 px-4 py-2 text-xs font-bold text-white hover:bg-emerald-500"
              >
                <CheckCircle2 className="h-4 w-4" />
                {submitting ? 'Submitting...' : 'Confirm & Submit'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
