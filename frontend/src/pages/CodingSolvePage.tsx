import React, { useCallback, useEffect, useRef, useState } from 'react';
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom';
import Editor from '@monaco-editor/react';
import {
  AlertCircle,
  ArrowLeft,
  Bot,
  Check,
  CheckCircle2,
  ChevronDown,
  ChevronLeft,
  ChevronRight,
  ChevronUp,
  Clock,
  Code2,
  Copy,
  Cpu,
  FileText,
  GripHorizontal,
  History,
  ListChecks,
  Loader2,
  Lock,
  Maximize2,
  Minimize2,
  Moon,
  Play,
  RotateCcw,
  Settings,
  Shuffle,
  Sparkles,
  Sun,
  Terminal,
  Unlock,
  XCircle,
} from 'lucide-react';
import { Navbar } from '../components/Navbar';
import { useTheme } from '../context/ThemeContext';
import { codingService } from '../services/codingService';
import { extractApiError } from '../services/apiClient';
import { CodingLanguage, CodingProblem, CodingSubmission } from '../types/coding';

const LANGUAGES: Array<{ value: CodingLanguage; label: string; monaco: string }> = [
  { value: 'JAVA_21', label: 'Java 21', monaco: 'java' },
  { value: 'JAVA_17', label: 'Java 17', monaco: 'java' },
  { value: 'JAVA_11', label: 'Java 11', monaco: 'java' },
  { value: 'PYTHON_3', label: 'Python 3', monaco: 'python' },
  { value: 'CPP', label: 'C++', monaco: 'cpp' },
];

type LeftTab = 'description' | 'submissions' | 'ai';
type BottomTab = 'sampleCases' | 'testCases' | 'customCases' | 'testResults';
type MaximizedPane = 'none' | 'left' | 'editor' | 'console';

function starterForLanguage(problem: CodingProblem, lang: CodingLanguage): string {
  if (lang === 'PYTHON_3') return problem.starterCodePython;
  if (lang === 'CPP') return problem.starterCodeCpp;
  return problem.starterCodeJava;
}

export const CodingSolvePage: React.FC = () => {
  const { problemId } = useParams();
  const navigate = useNavigate();
  const location = useLocation();
  const { isDark } = useTheme();

  const preloaded = (location.state as { problem?: CodingProblem } | null)?.problem || null;
  const numericId = Number(problemId);

  const [problem, setProblem] = useState<CodingProblem | null>(
    preloaded && preloaded.id === numericId ? preloaded : null
  );
  const [language, setLanguage] = useState<CodingLanguage>('JAVA_21');
  const [code, setCode] = useState<string>(
    preloaded && preloaded.id === numericId ? starterForLanguage(preloaded, 'JAVA_21') : ''
  );
  const [sandboxReady, setSandboxReady] = useState<boolean>(false);

  const [leftTab, setLeftTab] = useState<LeftTab>('description');
  const [bottomTab, setBottomTab] = useState<BottomTab>('sampleCases');
  const [selectedSampleIdx, setSelectedSampleIdx] = useState<number>(0);
  const [selectedResultIdx, setSelectedResultIdx] = useState<number>(0);

  const [leftCollapsed, setLeftCollapsed] = useState(false);
  const [editorCollapsed, setEditorCollapsed] = useState(false);
  const [consoleCollapsed, setConsoleCollapsed] = useState(false);
  const [maximizedPane, setMaximizedPane] = useState<MaximizedPane>('none');

  const rightColRef = useRef<HTMLElement | null>(null);
  const monacoEditorRef = useRef<{ getValue: () => string } | null>(null);
  const [editorSplitPct, setEditorSplitPct] = useState<number>(64);
  const [isDraggingSplit, setIsDraggingSplit] = useState<boolean>(false);

  const [editorDark, setEditorDark] = useState<boolean>(isDark);
  const [showSettings, setShowSettings] = useState(false);
  const [fontSize, setFontSize] = useState<number>(14);
  const [tabSize, setTabSize] = useState<number>(4);
  const [wordWrap, setWordWrap] = useState<'off' | 'on'>('off');

  const [customInput, setCustomInput] = useState<string>(
    preloaded?.sampleTestCases?.[0]?.inputData || ''
  );
  const [customExpected, setCustomExpected] = useState<string>('');

  const [submissions, setSubmissions] = useState<CodingSubmission[]>([]);
  const [activeResult, setActiveResult] = useState<CodingSubmission | null>(null);
  const [runningMode, setRunningMode] = useState<'run' | 'submit' | 'custom' | null>(null);
  const [runSequence, setRunSequence] = useState<number>(0);
  const [lastEvaluatedAt, setLastEvaluatedAt] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(!(preloaded && preloaded.id === numericId));
  const [copiedKey, setCopiedKey] = useState<string | null>(null);

  useEffect(() => {
    setEditorDark(isDark);
  }, [isDark]);

  const loadHistory = useCallback((id: number) => {
    codingService
      .listProblemSubmissions(id)
      .then(setSubmissions)
      .catch(() => setSubmissions([]));
  }, []);

  useEffect(() => {
    codingService
      .getSandboxStatus()
      .then((s) => setSandboxReady(s.sandboxReady))
      .catch(() => setSandboxReady(false));
  }, []);

  useEffect(() => {
    if (!numericId) {
      navigate('/coding', { replace: true });
      return;
    }

    if (preloaded && preloaded.id === numericId) {
      setProblem(preloaded);
      setCode(starterForLanguage(preloaded, 'JAVA_21'));
      setCustomInput(preloaded.sampleTestCases?.[0]?.inputData || '');
      setActiveResult(null);
      setSelectedSampleIdx(0);
      setLoading(false);
      loadHistory(numericId);
      return;
    }

    setLoading(true);
    setError(null);
    codingService
      .getProblem(numericId)
      .then((fetched) => {
        setProblem(fetched);
        setCode(starterForLanguage(fetched, 'JAVA_21'));
        setCustomInput(fetched.sampleTestCases?.[0]?.inputData || '');
        setActiveResult(null);
        setSelectedSampleIdx(0);
        loadHistory(fetched.id);
      })
      .catch((err) => setError(extractApiError(err).message))
      .finally(() => setLoading(false));
  }, [numericId, preloaded, loadHistory, navigate]);

  const handleLanguageChange = (nextLang: CodingLanguage) => {
    setLanguage(nextLang);
    if (problem) {
      setCode(starterForLanguage(problem, nextLang));
    }
  };

  const handleReset = () => {
    if (problem) {
      setCode(starterForLanguage(problem, language));
      setActiveResult(null);
    }
  };

  const getLatestCode = useCallback((): string => {
    const editorVal = monacoEditorRef.current?.getValue();
    return typeof editorVal === 'string' ? editorVal : code;
  }, [code]);

  const handleDividerPointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    e.preventDefault();
    if (!rightColRef.current) return;
    setIsDraggingSplit(true);

    const updateSplitFromY = (clientY: number) => {
      if (!rightColRef.current) return;
      const rect = rightColRef.current.getBoundingClientRect();
      if (rect.height <= 0) return;
      const rawPct = ((clientY - rect.top) / rect.height) * 100;
      const clamped = Math.min(88, Math.max(25, rawPct));
      setEditorSplitPct(clamped);
    };

    const onPointerMove = (moveEvent: PointerEvent) => {
      updateSplitFromY(moveEvent.clientY);
    };
    const onPointerUp = () => {
      setIsDraggingSplit(false);
      window.removeEventListener('pointermove', onPointerMove);
      window.removeEventListener('pointerup', onPointerUp);
    };

    window.addEventListener('pointermove', onPointerMove);
    window.addEventListener('pointerup', onPointerUp);
  };

  const handleRun = async () => {
    if (!problem || runningMode !== null) return;
    const latestCode = getLatestCode();
    setCode(latestCode);
    setRunningMode('run');
    setError(null);
    setActiveResult(null);
    setConsoleCollapsed(false);
    setBottomTab('testResults');
    try {
      const res = await codingService.runSamples({
        problemId: problem.id,
        language,
        sourceCode: latestCode,
      });
      setActiveResult(res);
      setSelectedResultIdx(0);
      setRunSequence((n) => n + 1);
      setLastEvaluatedAt(new Date().toLocaleTimeString());
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setRunningMode(null);
    }
  };

  const handleRunCustom = async () => {
    if (!problem || runningMode !== null) return;
    const latestCode = getLatestCode();
    setCode(latestCode);
    setRunningMode('custom');
    setError(null);
    setActiveResult(null);
    setConsoleCollapsed(false);
    setBottomTab('testResults');
    try {
      const res = await codingService.runCustomInput({
        problemId: problem.id,
        language,
        sourceCode: latestCode,
        customInput,
        expectedOutput: customExpected,
      });
      setActiveResult(res);
      setSelectedResultIdx(0);
      setRunSequence((n) => n + 1);
      setLastEvaluatedAt(new Date().toLocaleTimeString());
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setRunningMode(null);
    }
  };

  const handleSubmit = async () => {
    if (!problem || runningMode !== null) return;
    const latestCode = getLatestCode();
    setCode(latestCode);
    setRunningMode('submit');
    setError(null);
    setActiveResult(null);
    setConsoleCollapsed(false);
    setBottomTab('testResults');
    try {
      const res = await codingService.submitSolution({
        problemId: problem.id,
        language,
        sourceCode: latestCode,
      });
      setActiveResult(res);
      setSelectedResultIdx(0);
      setRunSequence((n) => n + 1);
      setLastEvaluatedAt(new Date().toLocaleTimeString());
      const updatedHistory = await codingService.listProblemSubmissions(problem.id);
      setSubmissions(updatedHistory);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setRunningMode(null);
    }
  };

  const handleSelectSubmission = async (sub: CodingSubmission) => {
    try {
      const full = await codingService.getSubmission(sub.submissionId);
      setActiveResult(full);
    } catch {
      setActiveResult(sub);
    }
    setSelectedResultIdx(0);
    setConsoleCollapsed(false);
    setBottomTab('testResults');
  };

  const handleCopyText = async (key: string, text: string) => {
    try {
      await navigator.clipboard.writeText(text);
      setCopiedKey(key);
      window.setTimeout(() => setCopiedKey(null), 1500);
    } catch {
      // Clipboard blocked by browser
    }
  };

  const monacoLang = LANGUAGES.find((l) => l.value === language)?.monaco || 'java';
  const activeSample = problem?.sampleTestCases?.[selectedSampleIdx] || problem?.sampleTestCases?.[0];
  const activeTestCaseOutcome =
    activeResult?.testResults?.[selectedResultIdx] || activeResult?.testResults?.[0];

  const paneBg = isDark ? 'bg-[#0f1115] border-[#262a33]' : 'bg-white border-slate-200';
  const headerBg = isDark ? 'bg-[#161920] border-[#262a33]' : 'bg-slate-50 border-slate-200';
  const codeBoxBg = isDark
    ? 'bg-[#161920] border-[#2b303b] text-slate-100'
    : 'bg-slate-50 border-slate-200 text-slate-900';
  const headingCls = isDark ? 'text-white' : 'text-slate-900';
  const bodyCls = isDark ? 'text-slate-300' : 'text-slate-700';
  const labelCls = isDark ? 'text-slate-200' : 'text-slate-800';

  return (
    <div className="min-h-screen bg-canvas select-text">
      <Navbar />

      <main className="mx-auto max-w-[1680px] px-3 py-3 sm:px-4">
        {/* Compact Workspace Top Strip */}
        <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
          <div className="flex flex-wrap items-center gap-2.5">
            <Link to="/coding" className="btn-secondary px-3 py-1.5 text-xs">
              <ArrowLeft className="h-3.5 w-3.5" />
              Topics
            </Link>
            <h1 className="text-sm font-bold text-white sm:text-base">
              {problem ? problem.title : 'Coding IDE'}
            </h1>
            {problem && (
              <div className="flex items-center gap-1.5 text-[11px]">
                <span className="rounded border border-emerald-500/35 bg-emerald-500/15 px-2 py-0.5 font-mono font-semibold text-emerald-400">
                  {problem.difficulty}
                </span>
                <span className="rounded border border-borderSubtle bg-surface px-2 py-0.5 text-slate-400">
                  {problem.topic}
                </span>
              </div>
            )}
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <Link to="/coding" className="btn-secondary px-3 py-1.5 text-xs">
              <Shuffle className="h-3.5 w-3.5 text-emerald-400" />
              New Challenge
            </Link>
            <span
              className={`inline-flex items-center gap-1.5 rounded-full border px-3 py-1 font-mono text-[11px] ${
                sandboxReady
                  ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-300'
                  : 'border-amber-500/40 bg-amber-500/10 text-amber-300'
              }`}
            >
              <Cpu className="h-3.5 w-3.5" />
              {sandboxReady ? 'Sandbox Ready' : 'Sandbox Offline'}
            </span>
          </div>
        </div>

        {/* Mobile Notice */}
        <div className="mb-3 rounded-xl border border-amber-500/40 bg-amber-500/10 p-3 text-xs text-amber-200 md:hidden">
          Coding works best on a tablet or desktop screen. Please use a larger screen for the
          split IDE editor.
        </div>

        {error && (
          <div className="mb-3 flex items-center gap-2 rounded-lg border border-rose-500/40 bg-rose-500/10 px-3 py-2 text-xs text-rose-200">
            <AlertCircle className="h-4 w-4 shrink-0" />
            <span>{error}</span>
          </div>
        )}

        {loading ? (
          <div className="py-20 text-center text-sm text-slate-400">Loading coding workspace...</div>
        ) : !problem ? (
          <div className="card-panel py-12 text-center">
            <p className="text-sm text-slate-300">Coding challenge not found.</p>
            <Link to="/coding" className="btn-primary mt-4 text-xs">
              <ArrowLeft className="h-4 w-4" />
              Return to Coding Lab
            </Link>
          </div>
        ) : (
          <div
            className={`grid gap-2.5 lg:h-[calc(100vh-128px)] lg:min-h-[650px] ${
              maximizedPane === 'left'
                ? 'lg:grid-cols-1'
                : maximizedPane === 'editor' || maximizedPane === 'console'
                ? 'lg:grid-cols-1'
                : leftCollapsed
                ? 'lg:grid-cols-[42px_1fr]'
                : 'lg:grid-cols-[minmax(360px,42%)_1fr]'
            }`}
          >
            {/* LEFT PANEL: Description / Submissions / AI Bot Assistant */}
            {maximizedPane !== 'editor' && maximizedPane !== 'console' && (
              leftCollapsed ? (
                <div
                  className={`hidden flex-col items-center justify-between rounded-xl border py-3 lg:flex ${paneBg}`}
                >
                  <button
                    type="button"
                    onClick={() => setLeftCollapsed(false)}
                    title="Expand description panel"
                    className="rounded-lg p-1.5 text-slate-400 hover:bg-white/10 hover:text-white"
                  >
                    <ChevronRight className="h-4 w-4" />
                  </button>
                  <span className="[writing-mode:vertical-rl] rotate-180 text-xs font-semibold tracking-wider text-slate-400">
                    Description
                  </span>
                  <FileText className="h-4 w-4 text-amber-400" />
                </div>
              ) : (
                <section
                  className={`flex min-h-[420px] flex-col overflow-hidden rounded-xl border select-text ${paneBg}`}
                >
                  {/* Left Header Tabs */}
                  <div className={`flex items-center justify-between border-b px-3 py-2 ${headerBg}`}>
                    <div className="flex items-center gap-1 sm:gap-2">
                      <button
                        type="button"
                        onClick={() => setLeftTab('description')}
                        className={`inline-flex items-center gap-1.5 rounded-md px-2.5 py-1.5 text-xs font-semibold transition ${
                          leftTab === 'description'
                            ? 'text-amber-400 bg-amber-500/10'
                            : 'text-slate-400 hover:text-slate-200'
                        }`}
                      >
                        <FileText className="h-3.5 w-3.5" />
                        Description
                      </button>
                      <button
                        type="button"
                        onClick={() => setLeftTab('submissions')}
                        className={`inline-flex items-center gap-1.5 rounded-md px-2.5 py-1.5 text-xs font-semibold transition ${
                          leftTab === 'submissions'
                            ? 'text-amber-400 bg-amber-500/10'
                            : 'text-slate-400 hover:text-slate-200'
                        }`}
                      >
                        <History className="h-3.5 w-3.5" />
                        Submissions{submissions.length > 0 ? ` (${submissions.length})` : ''}
                      </button>
                      <button
                        type="button"
                        onClick={() => setLeftTab(leftTab === 'ai' ? 'description' : 'ai')}
                        title="AI Complexity & Approach Assistant"
                        className={`inline-flex items-center justify-center rounded-md p-1.5 transition ${
                          leftTab === 'ai'
                            ? 'bg-emerald-500/15 text-emerald-400 ring-1 ring-emerald-500/40'
                            : 'text-slate-300 hover:bg-white/10 hover:text-white'
                        }`}
                      >
                        <Bot className="h-4 w-4" />
                      </button>
                    </div>

                    <div className="flex items-center gap-1">
                      <button
                        type="button"
                        onClick={() =>
                          setMaximizedPane((prev) => (prev === 'left' ? 'none' : 'left'))
                        }
                        title={maximizedPane === 'left' ? 'Restore split view' : 'Expand description'}
                        className="rounded p-1.5 text-slate-400 hover:bg-white/10 hover:text-white"
                      >
                        {maximizedPane === 'left' ? (
                          <Minimize2 className="h-3.5 w-3.5" />
                        ) : (
                          <Maximize2 className="h-3.5 w-3.5" />
                        )}
                      </button>
                      {maximizedPane !== 'left' && (
                        <button
                          type="button"
                          onClick={() => setLeftCollapsed(true)}
                          title="Collapse left panel"
                          className="hidden rounded p-1.5 text-slate-400 hover:bg-white/10 hover:text-white lg:inline-flex"
                        >
                          <ChevronLeft className="h-3.5 w-3.5" />
                        </button>
                      )}
                    </div>
                  </div>

                  {/* Left Panel Scrollable Content */}
                  <div className="flex-1 overflow-y-auto p-4 sm:p-5 text-sm">
                    {leftTab === 'description' && (
                      <div className="space-y-5">
                        <div>
                          <p className={`whitespace-pre-line text-[13.5px] leading-relaxed ${labelCls}`}>
                            {problem.statement}
                          </p>
                        </div>

                        <div>
                          <h3 className={`text-sm font-bold ${headingCls}`}>Input Format</h3>
                          <p className={`mt-1.5 whitespace-pre-line text-[13px] leading-relaxed ${bodyCls}`}>
                            {problem.inputFormat}
                          </p>
                        </div>

                        <div>
                          <h3 className={`text-sm font-bold ${headingCls}`}>Output Format</h3>
                          <p className={`mt-1.5 whitespace-pre-line text-[13px] leading-relaxed ${bodyCls}`}>
                            {problem.outputFormat}
                          </p>
                        </div>

                        {problem.sampleTestCases.map((tc, i) => (
                          <div key={tc.id} className="space-y-2.5">
                            <h3 className={`text-sm font-bold ${headingCls}`}>Sample Case {i + 1}</h3>
                            <div>
                              <div className="mb-1 flex items-center justify-between">
                                <span className={`text-xs font-semibold ${labelCls}`}>Input:</span>
                                <button
                                  type="button"
                                  onClick={() => void handleCopyText(`in-${tc.id}`, tc.inputData)}
                                  className="inline-flex items-center gap-1 rounded px-1.5 py-0.5 text-[11px] text-slate-400 hover:bg-white/10 hover:text-white"
                                >
                                  {copiedKey === `in-${tc.id}` ? (
                                    <Check className="h-3 w-3 text-emerald-400" />
                                  ) : (
                                    <Copy className="h-3 w-3" />
                                  )}
                                  {copiedKey === `in-${tc.id}` ? 'Copied' : 'Copy'}
                                </button>
                              </div>
                              <pre
                                className={`overflow-x-auto whitespace-pre-wrap rounded-lg border px-3.5 py-2.5 font-mono text-xs ${codeBoxBg}`}
                              >
                                {tc.inputData}
                              </pre>
                            </div>
                            <div>
                              <div className="mb-1 flex items-center justify-between">
                                <span className={`text-xs font-semibold ${labelCls}`}>Output:</span>
                                <button
                                  type="button"
                                  onClick={() =>
                                    void handleCopyText(`out-${tc.id}`, tc.expectedOutput)
                                  }
                                  className="inline-flex items-center gap-1 rounded px-1.5 py-0.5 text-[11px] text-slate-400 hover:bg-white/10 hover:text-white"
                                >
                                  {copiedKey === `out-${tc.id}` ? (
                                    <Check className="h-3 w-3 text-emerald-400" />
                                  ) : (
                                    <Copy className="h-3 w-3" />
                                  )}
                                  {copiedKey === `out-${tc.id}` ? 'Copied' : 'Copy'}
                                </button>
                              </div>
                              <pre
                                className={`overflow-x-auto whitespace-pre-wrap rounded-lg border px-3.5 py-2.5 font-mono text-xs ${codeBoxBg}`}
                              >
                                {tc.expectedOutput}
                              </pre>
                            </div>
                          </div>
                        ))}

                        <div>
                          <h3 className={`text-sm font-bold ${headingCls}`}>Constraints</h3>
                          <pre
                            className={`mt-1.5 whitespace-pre-wrap rounded-lg border px-3.5 py-2.5 font-mono text-xs ${
                              isDark ? 'text-amber-200' : 'text-amber-800'
                            } ${codeBoxBg}`}
                          >
                            {problem.constraints}
                          </pre>
                        </div>

                        {problem.sampleExplanation && (
                          <div>
                            <h3 className={`text-sm font-bold ${headingCls}`}>Explanation</h3>
                            <p className={`mt-1.5 text-[13px] leading-relaxed ${bodyCls}`}>
                              {problem.sampleExplanation}
                            </p>
                          </div>
                        )}
                      </div>
                    )}

                    {leftTab === 'submissions' && (
                      <div className="space-y-2.5">
                        {submissions.length === 0 ? (
                          <div className="py-12 text-center text-xs text-slate-400">
                            No saved submissions yet. Use <strong>Submit</strong> to evaluate hidden
                            test cases and record your attempt.
                          </div>
                        ) : (
                          submissions.map((sub) => (
                            <button
                              key={sub.submissionId}
                              type="button"
                              onClick={() => void handleSelectSubmission(sub)}
                              className={`w-full rounded-lg border p-3 text-left text-xs transition hover:border-emerald-500/50 ${codeBoxBg}`}
                            >
                              <div className="flex items-center justify-between">
                                <span
                                  className={`font-mono font-bold ${
                                    sub.verdict === 'ACCEPTED'
                                      ? 'text-emerald-400'
                                      : sub.verdict === 'PARTIAL'
                                      ? 'text-amber-300'
                                      : 'text-rose-400'
                                  }`}
                                >
                                  {sub.verdict}
                                </span>
                                <span className="font-mono text-slate-400">
                                  {sub.passedCases}/{sub.totalCases} passed
                                </span>
                              </div>
                              <div className="mt-1.5 flex items-center justify-between text-[11px] text-slate-400">
                                <span>
                                  {sub.language}
                                  {sub.maxRuntimeMs !== null ? ` · ${sub.maxRuntimeMs}ms` : ''}
                                </span>
                                <span>{new Date(sub.submittedAt).toLocaleString()}</span>
                              </div>
                              {sub.feedbackSummary && (
                                <p className="mt-2 line-clamp-2 text-[11px] text-slate-300">
                                  {sub.feedbackSummary}
                                </p>
                              )}
                            </button>
                          ))
                        )}
                      </div>
                    )}

                    {leftTab === 'ai' && (
                      <div className="space-y-4">
                        <div className="flex items-center gap-2 text-emerald-400">
                          <Bot className="h-5 w-5" />
                          <h3 className="text-sm font-bold text-white">AI Approach & Complexity Guide</h3>
                        </div>

                        {problem.expectedComplexity && (
                          <div className={`rounded-lg border p-3.5 ${codeBoxBg}`}>
                            <p className="text-[11px] font-semibold uppercase tracking-wider text-slate-400">
                              Target Complexity
                            </p>
                            <p className="mt-1 font-mono text-xs text-emerald-300">
                              {problem.expectedComplexity}
                            </p>
                          </div>
                        )}

                        {problem.sampleExplanation && (
                          <div className={`rounded-lg border p-3.5 ${codeBoxBg}`}>
                            <p className="text-[11px] font-semibold uppercase tracking-wider text-slate-400">
                              Sample Walkthrough
                            </p>
                            <p className="mt-1 text-xs leading-relaxed text-slate-300">
                              {problem.sampleExplanation}
                            </p>
                          </div>
                        )}

                        <div className={`rounded-lg border p-3.5 ${codeBoxBg}`}>
                          <p className="text-[11px] font-semibold uppercase tracking-wider text-slate-400">
                            Checklist for {problem.topic}
                          </p>
                          <ul className="mt-2 list-disc space-y-1 pl-4 text-xs text-slate-300">
                            <li>Verify stdin parsing matches the Input Format strictly.</li>
                            <li>Test minimum/boundary values (`n = 0`, `n = 1`, negative/duplicate inputs).</li>
                            <li>Check `long` vs `int` overflow under large constraints.</li>
                          </ul>
                        </div>

                        {activeResult?.feedbackSummary && (
                          <div className="rounded-lg border border-indigo-500/35 bg-indigo-500/10 p-3.5 text-xs text-indigo-200">
                            <div className="mb-1 flex items-center gap-1.5 font-semibold text-indigo-300">
                              <Sparkles className="h-3.5 w-3.5" />
                              Latest Submission Feedback
                            </div>
                            <p className="leading-relaxed">{activeResult.feedbackSummary}</p>
                          </div>
                        )}
                      </div>
                    )}
                  </div>
                </section>
              )
            )}

            {/* RIGHT COLUMN: Code Editor (Top) + Draggable Track + Test Case & Results Console (Bottom) */}
            {maximizedPane !== 'left' && (
              <section
                ref={rightColRef}
                className="flex min-h-0 flex-col gap-1.5 select-text"
              >
                {isDraggingSplit && (
                  <div className="fixed inset-0 z-50 cursor-row-resize" />
                )}

                {/* TOP RIGHT: MONACO CODE EDITOR PANE */}
                {maximizedPane !== 'console' && (
                  <div
                    style={
                      maximizedPane === 'none' && !editorCollapsed && !consoleCollapsed
                        ? { height: `calc(${editorSplitPct}% - 10px)` }
                        : undefined
                    }
                    className={`flex flex-col overflow-hidden rounded-xl border ${paneBg} ${
                      editorCollapsed
                        ? 'shrink-0'
                        : maximizedPane === 'editor' || consoleCollapsed
                        ? 'flex-1 min-h-[420px]'
                        : 'min-h-[260px] lg:min-h-[170px] lg:shrink-0'
                    }`}
                  >
                    {/* Header: <> Code + Chevron */}
                    <div className={`flex items-center justify-between border-b px-3.5 py-2 ${headerBg}`}>
                      <div className="flex items-center gap-2 text-xs font-semibold text-white">
                        <Code2 className="h-4 w-4 text-emerald-400" />
                        <span>Code</span>
                      </div>
                      <button
                        type="button"
                        onClick={() => {
                          if (maximizedPane === 'editor') setMaximizedPane('none');
                          setEditorCollapsed((v) => !v);
                        }}
                        title={editorCollapsed ? 'Expand code editor' : 'Collapse code editor'}
                        className="rounded p-1 text-slate-400 hover:bg-white/10 hover:text-white"
                      >
                        {editorCollapsed ? (
                          <ChevronDown className="h-4 w-4" />
                        ) : (
                          <ChevronUp className="h-4 w-4" />
                        )}
                      </button>
                    </div>

                    {!editorCollapsed && (
                      <>
                        {/* Sub-Toolbar: Language dropdown + Settings / Theme / Maximize / Reset */}
                        <div className="relative flex items-center justify-between border-b border-borderSubtle px-3.5 py-2">
                          <select
                            value={language}
                            onChange={(e) => handleLanguageChange(e.target.value as CodingLanguage)}
                            className={`rounded-md border px-2.5 py-1 text-xs font-medium outline-none ${codeBoxBg}`}
                          >
                            {LANGUAGES.map((l) => (
                              <option key={l.value} value={l.value}>
                                {l.label}
                              </option>
                            ))}
                          </select>

                          <div className="flex items-center gap-1.5">
                            <button
                              type="button"
                              onClick={() => setShowSettings((s) => !s)}
                              title="Editor settings"
                              className={`rounded p-1.5 transition ${
                                showSettings
                                  ? 'bg-white/15 text-white'
                                  : 'text-slate-400 hover:bg-white/10 hover:text-white'
                              }`}
                            >
                              <Settings className="h-4 w-4" />
                            </button>
                            <button
                              type="button"
                              onClick={() => setEditorDark((d) => !d)}
                              title="Toggle editor light/dark theme"
                              className="rounded p-1.5 text-slate-400 hover:bg-white/10 hover:text-white"
                            >
                              {editorDark ? (
                                <Sun className="h-4 w-4" />
                              ) : (
                                <Moon className="h-4 w-4" />
                              )}
                            </button>
                            <button
                              type="button"
                              onClick={() =>
                                setMaximizedPane((prev) => (prev === 'editor' ? 'none' : 'editor'))
                              }
                              title={maximizedPane === 'editor' ? 'Restore view' : 'Maximize editor'}
                              className="rounded p-1.5 text-slate-400 hover:bg-white/10 hover:text-white"
                            >
                              {maximizedPane === 'editor' ? (
                                <Minimize2 className="h-4 w-4" />
                              ) : (
                                <Maximize2 className="h-4 w-4" />
                              )}
                            </button>
                            <button
                              type="button"
                              onClick={handleReset}
                              title="Reset to starter code"
                              className="rounded p-1.5 text-slate-400 hover:bg-white/10 hover:text-white"
                            >
                              <RotateCcw className="h-4 w-4" />
                            </button>
                          </div>

                          {/* Settings Popover */}
                          {showSettings && (
                            <div
                              className={`absolute right-3 top-11 z-20 w-56 rounded-xl border p-3 text-xs shadow-xl ${paneBg}`}
                            >
                              <div className="mb-2 flex items-center justify-between">
                                <span className="text-slate-400">Font Size</span>
                                <select
                                  value={fontSize}
                                  onChange={(e) => setFontSize(Number(e.target.value))}
                                  className={`rounded border px-2 py-0.5 ${codeBoxBg}`}
                                >
                                  {[12, 13, 14, 15, 16, 18].map((sz) => (
                                    <option key={sz} value={sz}>
                                      {sz}px
                                    </option>
                                  ))}
                                </select>
                              </div>
                              <div className="mb-2 flex items-center justify-between">
                                <span className="text-slate-400">Tab Size</span>
                                <select
                                  value={tabSize}
                                  onChange={(e) => setTabSize(Number(e.target.value))}
                                  className={`rounded border px-2 py-0.5 ${codeBoxBg}`}
                                >
                                  <option value={2}>2 spaces</option>
                                  <option value={4}>4 spaces</option>
                                </select>
                              </div>
                              <div className="flex items-center justify-between">
                                <span className="text-slate-400">Word Wrap</span>
                                <button
                                  type="button"
                                  onClick={() =>
                                    setWordWrap((w) => (w === 'off' ? 'on' : 'off'))
                                  }
                                  className={`rounded border px-2 py-0.5 font-mono ${codeBoxBg}`}
                                >
                                  {wordWrap.toUpperCase()}
                                </button>
                              </div>
                            </div>
                          )}
                        </div>

                        {/* Monaco Editor Canvas */}
                        <div className="min-h-[120px] flex-1 w-full">
                          <Editor
                            height="100%"
                            language={monacoLang}
                            theme={editorDark ? 'vs-dark' : 'light'}
                            value={code}
                            onMount={(editor) => {
                              monacoEditorRef.current = editor;
                            }}
                            onChange={(val) => setCode(val ?? '')}
                            options={{
                              fontSize,
                              minimap: { enabled: false },
                              scrollBeyondLastLine: false,
                              automaticLayout: true,
                              tabSize,
                              wordWrap,
                              contextmenu: true,
                            }}
                          />
                        </div>

                        {/* Bottom-Right Run & Submit Action Footer */}
                        <div className="flex items-center justify-end gap-2.5 border-t border-borderSubtle px-3.5 py-2">
                          <button
                            type="button"
                            disabled={runningMode !== null}
                            onClick={() => void handleRun()}
                            className="inline-flex min-w-[92px] items-center justify-center gap-1.5 rounded-lg bg-emerald-500 px-4 py-1.5 text-xs font-bold text-slate-950 transition hover:bg-emerald-400 disabled:cursor-not-allowed disabled:opacity-60"
                          >
                            <Play className="h-3.5 w-3.5 fill-current" />
                            {runningMode === 'run' || runningMode === 'custom'
                              ? 'Running...'
                              : 'Run'}
                          </button>
                          <button
                            type="button"
                            disabled={runningMode !== null}
                            onClick={() => void handleSubmit()}
                            className="inline-flex min-w-[96px] items-center justify-center gap-1.5 rounded-lg bg-amber-500 px-4 py-1.5 text-xs font-bold text-slate-950 transition hover:bg-amber-400 disabled:cursor-not-allowed disabled:opacity-60"
                          >
                            {runningMode === 'submit' ? 'Submitting...' : 'Submit'}
                          </button>
                        </div>
                      </>
                    )}
                  </div>
                )}

                {/* Interactive Draggable Track Splitter (Resize Code Editor vs Test Cases Console) */}
                {maximizedPane === 'none' && !editorCollapsed && !consoleCollapsed && (
                  <div
                    role="separator"
                    aria-orientation="horizontal"
                    aria-label="Drag to resize code editor and test cases panel"
                    onPointerDown={handleDividerPointerDown}
                    onDoubleClick={() => setEditorSplitPct((prev) => (prev > 76 ? 64 : 84))}
                    title="Drag up or down to resize editor & test cases (double-click to toggle compact console)"
                    className={`group hidden lg:flex h-3.5 shrink-0 cursor-row-resize items-center justify-center rounded-md transition select-none ${
                      isDraggingSplit ? 'bg-emerald-500/20' : 'hover:bg-white/5'
                    }`}
                  >
                    <div
                      className={`inline-flex items-center gap-1 rounded-full px-3 py-0.5 transition ${
                        isDraggingSplit
                          ? 'bg-emerald-500 text-slate-950'
                          : 'bg-slate-700/70 text-slate-300 group-hover:bg-emerald-500/80 group-hover:text-slate-950'
                      }`}
                    >
                      <GripHorizontal className="h-3 w-3" />
                    </div>
                  </div>
                )}

                {/* BOTTOM RIGHT: TEST CASES & RESULTS CONSOLE */}
                {maximizedPane !== 'editor' && (
                  <div
                    className={`flex flex-col overflow-hidden rounded-xl border ${paneBg} ${
                      consoleCollapsed
                        ? 'shrink-0'
                        : maximizedPane === 'console' || editorCollapsed
                        ? 'flex-1 min-h-[380px]'
                        : 'flex-1 min-h-[76px]'
                    }`}
                  >
                    {/* Console Tab Bar */}
                    <div
                      className={`flex flex-wrap items-center justify-between gap-2 border-b px-3 py-2 ${headerBg}`}
                    >
                      <div className="flex flex-wrap items-center gap-1 sm:gap-2">
                        <button
                          type="button"
                          onClick={() => {
                            setConsoleCollapsed(false);
                            setBottomTab('sampleCases');
                          }}
                          className={`inline-flex items-center gap-1.5 rounded-md px-2.5 py-1 text-xs font-semibold transition ${
                            bottomTab === 'sampleCases'
                              ? 'bg-emerald-500/15 text-emerald-400'
                              : 'text-slate-400 hover:text-slate-200'
                          }`}
                        >
                          <Check className="h-3.5 w-3.5 text-emerald-400" />
                          Sample Cases
                        </button>
                        <button
                          type="button"
                          onClick={() => {
                            setConsoleCollapsed(false);
                            setBottomTab('testCases');
                          }}
                          className={`inline-flex items-center gap-1.5 rounded-md px-2.5 py-1 text-xs font-semibold transition ${
                            bottomTab === 'testCases'
                              ? 'bg-cyan-500/15 text-cyan-300'
                              : 'text-slate-400 hover:text-slate-200'
                          }`}
                        >
                          <ListChecks className="h-3.5 w-3.5 text-cyan-400" />
                          Test Cases
                        </button>
                        <button
                          type="button"
                          onClick={() => {
                            setConsoleCollapsed(false);
                            setBottomTab('customCases');
                          }}
                          className={`inline-flex items-center gap-1.5 rounded-md px-2.5 py-1 text-xs font-semibold transition ${
                            bottomTab === 'customCases'
                              ? 'bg-violet-500/15 text-violet-300'
                              : 'text-slate-400 hover:text-slate-200'
                          }`}
                        >
                          <Play className="h-3.5 w-3.5 text-violet-400" />
                          Custom Cases
                        </button>
                        <button
                          type="button"
                          onClick={() => {
                            setConsoleCollapsed(false);
                            setBottomTab('testResults');
                          }}
                          className={`inline-flex items-center gap-1.5 rounded-md px-2.5 py-1 text-xs font-semibold transition ${
                            bottomTab === 'testResults'
                              ? 'bg-amber-500/15 text-amber-300'
                              : 'text-slate-400 hover:text-slate-200'
                          }`}
                        >
                          <Terminal className="h-3.5 w-3.5 text-slate-300" />
                          Test Results
                          {activeResult && (
                            <span
                              className={`h-2 w-2 rounded-full ${
                                activeResult.verdict === 'ACCEPTED'
                                  ? 'bg-emerald-400'
                                  : 'bg-rose-400'
                              }`}
                            />
                          )}
                        </button>
                      </div>

                      <div className="flex items-center gap-1">
                        <button
                          type="button"
                          onClick={() =>
                            setMaximizedPane((prev) =>
                              prev === 'console' ? 'none' : 'console'
                            )
                          }
                          title={maximizedPane === 'console' ? 'Restore view' : 'Maximize console'}
                          className="rounded p-1 text-slate-400 hover:bg-white/10 hover:text-white"
                        >
                          {maximizedPane === 'console' ? (
                            <Minimize2 className="h-3.5 w-3.5" />
                          ) : (
                            <Maximize2 className="h-3.5 w-3.5" />
                          )}
                        </button>
                        <button
                          type="button"
                          onClick={() => {
                            if (maximizedPane === 'console') setMaximizedPane('none');
                            setConsoleCollapsed((v) => !v);
                          }}
                          title={consoleCollapsed ? 'Expand console' : 'Collapse console'}
                          className="rounded p-1 text-slate-400 hover:bg-white/10 hover:text-white"
                        >
                          {consoleCollapsed ? (
                            <ChevronUp className="h-4 w-4" />
                          ) : (
                            <ChevronDown className="h-4 w-4" />
                          )}
                        </button>
                      </div>
                    </div>

                    {/* Console Body */}
                    {!consoleCollapsed && (
                      <div className="flex-1 overflow-y-auto p-3.5 text-xs">
                        {/* TAB 1: SAMPLE CASES */}
                        {bottomTab === 'sampleCases' && (
                          <div className="space-y-3">
                            <div className="flex flex-wrap items-center gap-2">
                              {problem.sampleTestCases.map((tc, idx) => (
                                <button
                                  key={tc.id}
                                  type="button"
                                  onClick={() => setSelectedSampleIdx(idx)}
                                  className={`rounded-lg px-3 py-1.5 text-xs font-semibold transition ${
                                    selectedSampleIdx === idx
                                      ? 'bg-[#2a2e38] text-white ring-1 ring-white/20'
                                      : 'text-slate-400 hover:bg-white/5 hover:text-slate-200'
                                  }`}
                                >
                                  Case {idx + 1}
                                </button>
                              ))}
                            </div>

                            {activeSample ? (
                              <div className="space-y-3">
                                <div>
                                  <p className="mb-1 text-[11px] font-semibold uppercase tracking-wider text-slate-400">
                                    Input
                                  </p>
                                  <pre
                                    className={`overflow-x-auto whitespace-pre-wrap rounded-lg border px-3.5 py-2.5 font-mono text-xs ${codeBoxBg}`}
                                  >
                                    {activeSample.inputData}
                                  </pre>
                                </div>
                                <div>
                                  <p className="mb-1 text-[11px] font-semibold uppercase tracking-wider text-slate-400">
                                    Expected Output
                                  </p>
                                  <pre
                                    className={`overflow-x-auto whitespace-pre-wrap rounded-lg border px-3.5 py-2.5 font-mono text-xs ${codeBoxBg}`}
                                  >
                                    {activeSample.expectedOutput}
                                  </pre>
                                </div>
                              </div>
                            ) : (
                              <p className="text-slate-400">No sample cases provided.</p>
                            )}
                          </div>
                        )}

                        {/* TAB 2: TEST CASES */}
                        {bottomTab === 'testCases' && (
                          <div className="space-y-2.5">
                            {problem.sampleTestCases.map((tc, idx) => (
                              <div
                                key={tc.id}
                                className={`flex items-center justify-between rounded-lg border px-3 py-2 ${codeBoxBg}`}
                              >
                                <span className="font-mono font-semibold text-emerald-400">
                                  Sample Case {idx + 1}
                                </span>
                                <span className="text-[11px] text-slate-400">
                                  Executed on Run &amp; Submit
                                </span>
                              </div>
                            ))}
                            <div
                              className={`flex items-center justify-between rounded-lg border px-3 py-2 ${codeBoxBg}`}
                            >
                              <span className="inline-flex items-center gap-1.5 font-mono font-semibold text-amber-300">
                                <Lock className="h-3.5 w-3.5" />
                                Hidden Edge &amp; Scale Test Suite
                              </span>
                              <span className="text-[11px] text-slate-400">
                                Evaluated securely on Submit
                              </span>
                            </div>
                          </div>
                        )}

                        {/* TAB 3: CUSTOM CASES */}
                        {bottomTab === 'customCases' && (
                          <div className="space-y-3">
                            <div>
                              <label className="mb-1 block text-[11px] font-semibold uppercase tracking-wider text-slate-400">
                                Custom Input (stdin)
                              </label>
                              <textarea
                                rows={3}
                                value={customInput}
                                onChange={(e) => setCustomInput(e.target.value)}
                                placeholder="Enter custom stdin test input..."
                                className={`w-full rounded-lg border px-3 py-2 font-mono text-xs outline-none focus:border-emerald-500 ${codeBoxBg}`}
                              />
                            </div>
                            <div>
                              <label className="mb-1 block text-[11px] font-semibold uppercase tracking-wider text-slate-400">
                                Expected Output (optional)
                              </label>
                              <textarea
                                rows={2}
                                value={customExpected}
                                onChange={(e) => setCustomExpected(e.target.value)}
                                placeholder="Optional expected stdout to compare against..."
                                className={`w-full rounded-lg border px-3 py-2 font-mono text-xs outline-none focus:border-emerald-500 ${codeBoxBg}`}
                              />
                            </div>
                            <button
                              type="button"
                              disabled={runningMode !== null}
                              onClick={() => void handleRunCustom()}
                              className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-500 px-3.5 py-1.5 text-xs font-bold text-slate-950 hover:bg-emerald-400 disabled:opacity-60"
                            >
                              <Play className="h-3.5 w-3.5 fill-current" />
                              {runningMode === 'custom' ? 'Running Custom Input...' : 'Run Custom Case'}
                            </button>
                          </div>
                        )}

                        {/* TAB 4: TEST RESULTS */}
                        {bottomTab === 'testResults' && (
                          runningMode !== null ? (
                            <div className={`flex flex-col items-center justify-center gap-2 rounded-lg border py-8 ${codeBoxBg}`}>
                              <Loader2 className="h-5 w-5 animate-spin text-emerald-400" />
                              <p className="font-mono text-xs font-semibold text-emerald-300">
                                {runningMode === 'submit'
                                  ? 'Compiling & evaluating against sample + hidden test cases...'
                                  : runningMode === 'custom'
                                  ? 'Compiling & executing custom input...'
                                  : 'Compiling updated code & running sample test cases...'}
                              </p>
                            </div>
                          ) : error && !activeResult ? (
                            <div className="rounded-lg border border-rose-500/40 bg-rose-500/10 p-3 text-xs text-rose-200">
                              <div className="flex items-center gap-2 font-semibold">
                                <AlertCircle className="h-4 w-4 shrink-0" />
                                <span>Execution Error</span>
                              </div>
                              <p className="mt-1 font-mono">{error}</p>
                            </div>
                          ) : !activeResult ? (
                            <p className="py-6 text-center text-xs text-slate-400">
                              Click <strong>Run</strong> to test sample cases (or{' '}
                              <strong>Run Custom Case</strong> inside Custom Cases), or{' '}
                              <strong>Submit</strong> to evaluate hidden test cases.
                            </p>
                          ) : (
                            <div className="space-y-3">
                              {/* Verdict Header */}
                              <div className={`flex flex-wrap items-center justify-between gap-2 rounded-lg border p-3 ${codeBoxBg}`}>
                                <div className="flex items-center gap-2">
                                  {activeResult.verdict === 'ACCEPTED' ? (
                                    <CheckCircle2 className="h-4 w-4 text-emerald-400" />
                                  ) : (
                                    <XCircle className="h-4 w-4 text-rose-400" />
                                  )}
                                  <span
                                    className={`font-mono text-sm font-bold ${
                                      activeResult.verdict === 'ACCEPTED'
                                        ? 'text-emerald-400'
                                        : 'text-rose-400'
                                    }`}
                                  >
                                    {activeResult.verdict}
                                  </span>
                                  {activeResult.submissionMode === 'RUN' && (
                                    <span className="rounded border border-borderSubtle bg-white/5 px-2 py-0.5 font-mono text-[10px] text-slate-300">
                                      Not Saved to History
                                    </span>
                                  )}
                                  {runSequence > 0 && lastEvaluatedAt && (
                                    <span className="font-mono text-[10px] text-slate-400">
                                      Run #{runSequence} · {lastEvaluatedAt}
                                    </span>
                                  )}
                                </div>

                                <div className="flex items-center gap-4 font-mono text-slate-300">
                                  <span>
                                    Passed: {activeResult.passedCases}/{activeResult.totalCases}
                                  </span>
                                  {activeResult.submissionMode === 'SUBMIT' && (
                                    <span>
                                      Score: {activeResult.scoreAwarded}/{activeResult.maxScore}
                                    </span>
                                  )}
                                  {activeResult.maxRuntimeMs !== null && (
                                    <span className="inline-flex items-center gap-1">
                                      <Clock className="h-3.5 w-3.5 text-cyan-400" />
                                      {activeResult.maxRuntimeMs}ms
                                    </span>
                                  )}
                                </div>
                              </div>

                              {activeResult.compileOutput && (
                                <pre className="max-h-32 overflow-y-auto whitespace-pre-wrap rounded-lg border border-rose-500/35 bg-rose-500/10 p-3 font-mono text-[11px] text-rose-200">
                                  {activeResult.compileOutput}
                                </pre>
                              )}

                              {/* Case Result Pills */}
                              {activeResult.testResults.length > 0 && (
                                <>
                                  <div className="flex flex-wrap gap-2">
                                    {activeResult.testResults.map((tc, idx) => {
                                      const hiddenUnlocked =
                                        !tc.sample && (tc.inputData !== null || tc.expectedOutput !== null);
                                      return (
                                        <button
                                          key={tc.caseNumber}
                                          type="button"
                                          onClick={() => setSelectedResultIdx(idx)}
                                          className={`inline-flex items-center gap-1.5 rounded-lg border px-2.5 py-1 font-mono text-[11px] font-semibold transition ${
                                            selectedResultIdx === idx
                                              ? 'ring-2 ring-white/25'
                                              : ''
                                          } ${
                                            tc.passed
                                              ? 'border-emerald-500/40 bg-emerald-500/15 text-emerald-300'
                                              : 'border-rose-500/40 bg-rose-500/15 text-rose-300'
                                          }`}
                                        >
                                          {!tc.sample &&
                                            (hiddenUnlocked ? (
                                              <Unlock className="h-3 w-3 text-emerald-300" />
                                            ) : (
                                              <Lock className="h-3 w-3" />
                                            ))}
                                          {tc.sample ? `Case ${tc.caseNumber}` : `Hidden ${tc.caseNumber}`}
                                        </button>
                                      );
                                    })}
                                  </div>

                                  {activeTestCaseOutcome && (() => {
                                    const canRevealDetails =
                                      activeTestCaseOutcome.sample ||
                                      activeTestCaseOutcome.inputData !== null ||
                                      activeTestCaseOutcome.expectedOutput !== null;

                                    return canRevealDetails ? (
                                      <div className="space-y-2.5">
                                        {!activeTestCaseOutcome.sample && (
                                          <div className="inline-flex items-center gap-1.5 rounded-md border border-emerald-500/35 bg-emerald-500/10 px-2.5 py-1 font-mono text-[11px] text-emerald-300">
                                            <Unlock className="h-3.5 w-3.5" />
                                            Hidden Case #{activeTestCaseOutcome.caseNumber} Unlocked (All Test Cases Passed)
                                          </div>
                                        )}
                                        {activeTestCaseOutcome.inputData !== null && (
                                          <div>
                                            <p className="mb-1 text-[10px] font-semibold uppercase text-slate-400">
                                              Input
                                            </p>
                                            <pre
                                              className={`whitespace-pre-wrap rounded-lg border px-3 py-2 font-mono text-xs ${codeBoxBg}`}
                                            >
                                              {activeTestCaseOutcome.inputData}
                                            </pre>
                                          </div>
                                        )}
                                        <div>
                                          <p className="mb-1 text-[10px] font-semibold uppercase text-slate-400">
                                            Expected Output
                                          </p>
                                          <pre
                                            className={`whitespace-pre-wrap rounded-lg border px-3 py-2 font-mono text-xs ${codeBoxBg}`}
                                          >
                                            {activeTestCaseOutcome.expectedOutput ?? ''}
                                          </pre>
                                        </div>
                                        <div>
                                          <p className="mb-1 text-[10px] font-semibold uppercase text-slate-400">
                                            Your Output
                                          </p>
                                          <pre
                                            className={`whitespace-pre-wrap rounded-lg border px-3 py-2 font-mono text-xs ${codeBoxBg}`}
                                          >
                                            {activeTestCaseOutcome.actualOutput || '(empty)'}
                                          </pre>
                                        </div>
                                        {activeTestCaseOutcome.errorMessage && (
                                          <pre className="whitespace-pre-wrap rounded-lg border border-rose-500/35 bg-rose-500/10 px-3 py-2 font-mono text-[11px] text-rose-200">
                                            {activeTestCaseOutcome.errorMessage}
                                          </pre>
                                        )}
                                      </div>
                                    ) : (
                                      <div className={`rounded-lg border p-3 text-xs ${codeBoxBg}`}>
                                        <span className="inline-flex items-center gap-1.5 font-mono">
                                          <Lock className="h-3.5 w-3.5 text-amber-300" />
                                          Hidden Case #{activeTestCaseOutcome.caseNumber}:{' '}
                                          <strong>{activeTestCaseOutcome.statusLabel}</strong>
                                          {activeTestCaseOutcome.runtimeMs !== null &&
                                            ` (${activeTestCaseOutcome.runtimeMs}ms)`}
                                        </span>
                                        <p className="mt-1.5 text-[11px] text-slate-400">
                                          Hidden inputs and outputs remain locked until all test cases pass on Submit.
                                        </p>
                                      </div>
                                    );
                                  })()}
                                </>
                              )}
                            </div>
                          )
                        )}
                      </div>
                    )}
                  </div>
                )}
              </section>
            )}
          </div>
        )}
      </main>
    </div>
  );
};
