import React, { useCallback, useEffect, useRef, useState } from 'react';
import Editor from '@monaco-editor/react';
import {
  AlertCircle,
  Check,
  CheckCircle2,
  Clock,
  Code2,
  Copy,
  Cpu,
  GripHorizontal,
  Loader2,
  Lock,
  Play,
  RotateCcw,
  Send,
  Terminal,
  Unlock,
  XCircle,
} from 'lucide-react';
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

type ConsoleTab = 'sampleCases' | 'customCases' | 'testResults';

export function starterCodeForLanguage(problem: CodingProblem, lang: CodingLanguage): string {
  if (lang === 'PYTHON_3') return problem.starterCodePython;
  if (lang === 'CPP') return problem.starterCodeCpp;
  return problem.starterCodeJava;
}

interface ExamCodingWorkspaceProps {
  attemptId: number;
  examQuestionId: number;
  problem: CodingProblem;
  isDark: boolean;
  sandboxReady: boolean;
  language: CodingLanguage;
  code: string;
  submissionResult: CodingSubmission | null;
  onLanguageChange: (lang: CodingLanguage) => void;
  onCodeChange: (nextCode: string) => void;
  onResultChange: (examQuestionId: number, sub: CodingSubmission, isFinalSubmit: boolean) => void;
}

export const ExamCodingWorkspace: React.FC<ExamCodingWorkspaceProps> = ({
  attemptId,
  examQuestionId,
  problem,
  isDark,
  sandboxReady,
  language,
  code,
  submissionResult,
  onLanguageChange,
  onCodeChange,
  onResultChange,
}) => {
  const rightColRef = useRef<HTMLDivElement | null>(null);
  const monacoEditorRef = useRef<{ getValue: () => string } | null>(null);

  const [consoleTab, setConsoleTab] = useState<ConsoleTab>(
    submissionResult ? 'testResults' : 'sampleCases'
  );
  const [selectedSampleIdx, setSelectedSampleIdx] = useState<number>(0);
  const [selectedResultIdx, setSelectedResultIdx] = useState<number>(0);
  const [editorSplitPct, setEditorSplitPct] = useState<number>(62);
  const [isDraggingSplit, setIsDraggingSplit] = useState<boolean>(false);
  const [consoleCollapsed, setConsoleCollapsed] = useState<boolean>(false);

  const [customInput, setCustomInput] = useState<string>(
    problem.sampleTestCases?.[0]?.inputData || ''
  );
  const [customExpected, setCustomExpected] = useState<string>('');
  const [runningMode, setRunningMode] = useState<'run' | 'custom' | 'submit' | null>(null);
  const [runSequence, setRunSequence] = useState<number>(0);
  const [lastEvaluatedAt, setLastEvaluatedAt] = useState<string | null>(null);
  const [execError, setExecError] = useState<string | null>(null);
  const [copiedKey, setCopiedKey] = useState<string | null>(null);

  useEffect(() => {
    setSelectedSampleIdx(0);
    setSelectedResultIdx(0);
    setCustomInput(problem.sampleTestCases?.[0]?.inputData || '');
    setExecError(null);
    setConsoleTab(submissionResult ? 'testResults' : 'sampleCases');
  }, [examQuestionId, problem.id]);

  const getLatestCode = useCallback((): string => {
    const editorVal = monacoEditorRef.current?.getValue();
    return typeof editorVal === 'string' ? editorVal : code;
  }, [code]);

  const handleDividerPointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    e.preventDefault();
    if (!rightColRef.current) return;
    setIsDraggingSplit(true);

    const onPointerMove = (moveEvent: PointerEvent) => {
      if (!rightColRef.current) return;
      const rect = rightColRef.current.getBoundingClientRect();
      if (rect.height <= 0) return;
      const rawPct = ((moveEvent.clientY - rect.top) / rect.height) * 100;
      setEditorSplitPct(Math.min(86, Math.max(28, rawPct)));
    };

    const onPointerUp = () => {
      setIsDraggingSplit(false);
      window.removeEventListener('pointermove', onPointerMove);
      window.removeEventListener('pointerup', onPointerUp);
    };

    window.addEventListener('pointermove', onPointerMove);
    window.addEventListener('pointerup', onPointerUp);
  };

  const handleRunSamples = async () => {
    if (runningMode !== null) return;
    const latestCode = getLatestCode();
    onCodeChange(latestCode);
    setRunningMode('run');
    setExecError(null);
    setConsoleCollapsed(false);
    setConsoleTab('testResults');
    try {
      const res = await codingService.runSamples({
        problemId: problem.id,
        attemptId,
        language,
        sourceCode: latestCode,
      });
      setSelectedResultIdx(0);
      setRunSequence((n) => n + 1);
      setLastEvaluatedAt(new Date().toLocaleTimeString());
      onResultChange(examQuestionId, res, false);
    } catch (err) {
      setExecError(extractApiError(err).message);
    } finally {
      setRunningMode(null);
    }
  };

  const handleRunCustom = async () => {
    if (runningMode !== null) return;
    const latestCode = getLatestCode();
    onCodeChange(latestCode);
    setRunningMode('custom');
    setExecError(null);
    setConsoleCollapsed(false);
    setConsoleTab('testResults');
    try {
      const res = await codingService.runCustomInput({
        problemId: problem.id,
        language,
        sourceCode: latestCode,
        customInput,
        expectedOutput: customExpected,
      });
      setSelectedResultIdx(0);
      setRunSequence((n) => n + 1);
      setLastEvaluatedAt(new Date().toLocaleTimeString());
      onResultChange(examQuestionId, res, false);
    } catch (err) {
      setExecError(extractApiError(err).message);
    } finally {
      setRunningMode(null);
    }
  };

  const handleSubmitCode = async () => {
    if (runningMode !== null) return;
    const latestCode = getLatestCode();
    onCodeChange(latestCode);
    setRunningMode('submit');
    setExecError(null);
    setConsoleCollapsed(false);
    setConsoleTab('testResults');
    try {
      const res = await codingService.submitSolution({
        problemId: problem.id,
        attemptId,
        language,
        sourceCode: latestCode,
      });
      setSelectedResultIdx(0);
      setRunSequence((n) => n + 1);
      setLastEvaluatedAt(new Date().toLocaleTimeString());
      onResultChange(examQuestionId, res, true);
    } catch (err) {
      setExecError(extractApiError(err).message);
    } finally {
      setRunningMode(null);
    }
  };

  const handleCopy = async (key: string, value: string) => {
    try {
      await navigator.clipboard.writeText(value);
      setCopiedKey(key);
      window.setTimeout(() => setCopiedKey(null), 1400);
    } catch {
      // Clipboard unavailable
    }
  };

  const monacoLang = LANGUAGES.find((l) => l.value === language)?.monaco || 'java';
  const activeSample = problem.sampleTestCases?.[selectedSampleIdx] || problem.sampleTestCases?.[0];
  const activeOutcome =
    submissionResult?.testResults?.[selectedResultIdx] || submissionResult?.testResults?.[0];

  const paneBg = isDark ? 'bg-[#0f1115] border-[#262a33]' : 'bg-white border-slate-200';
  const headerBg = isDark ? 'bg-[#161920] border-[#262a33]' : 'bg-slate-50 border-slate-200';
  const codeBoxBg = isDark
    ? 'bg-[#161920] border-[#2b303b] text-slate-100'
    : 'bg-slate-50 border-slate-200 text-slate-900';
  const headingCls = isDark ? 'text-white' : 'text-slate-900';
  const bodyCls = isDark ? 'text-slate-300' : 'text-slate-700';

  return (
    <div className="mt-4 grid gap-3 lg:h-[640px] lg:grid-cols-[minmax(280px,42%)_1fr]">
      {isDraggingSplit && <div className="fixed inset-0 z-50 cursor-row-resize" />}

      {/* Left: Coding Statement, Formats & Sample Cases */}
      <div className={`flex min-h-[320px] flex-col overflow-hidden rounded-xl border ${paneBg}`}>
        <div className={`flex items-center justify-between border-b px-3.5 py-2 ${headerBg}`}>
          <div className="flex items-center gap-2">
            <Code2 className="h-4 w-4 text-emerald-400" />
            <span className={`text-xs font-bold ${headingCls}`}>{problem.title}</span>
          </div>
          <span
            className={`inline-flex items-center gap-1 rounded-full border px-2 py-0.5 font-mono text-[10px] ${
              sandboxReady
                ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-300'
                : 'border-amber-500/40 bg-amber-500/10 text-amber-300'
            }`}
          >
            <Cpu className="h-3 w-3" />
            {sandboxReady ? 'Sandbox Ready' : 'Sandbox Offline'}
          </span>
        </div>

        <div className="flex-1 space-y-4 overflow-y-auto p-3.5 text-xs select-text">
          <p className={`whitespace-pre-line text-[13px] leading-relaxed ${bodyCls}`}>
            {problem.statement}
          </p>

          <div>
            <h4 className={`font-bold ${headingCls}`}>Input Format</h4>
            <p className={`mt-1 whitespace-pre-line leading-relaxed ${bodyCls}`}>
              {problem.inputFormat}
            </p>
          </div>

          <div>
            <h4 className={`font-bold ${headingCls}`}>Output Format</h4>
            <p className={`mt-1 whitespace-pre-line leading-relaxed ${bodyCls}`}>
              {problem.outputFormat}
            </p>
          </div>

          {problem.sampleTestCases.map((tc, idx) => (
            <div key={tc.id} className="space-y-2">
              <h4 className={`font-bold ${headingCls}`}>Sample Case {idx + 1}</h4>
              <div>
                <div className="mb-1 flex items-center justify-between">
                  <span className="text-[11px] font-semibold text-slate-400">Input:</span>
                  <button
                    type="button"
                    onClick={() => void handleCopy(`in-${tc.id}`, tc.inputData)}
                    className="inline-flex items-center gap-1 rounded px-1.5 py-0.5 text-[10px] text-slate-400 hover:bg-white/10 hover:text-white"
                  >
                    {copiedKey === `in-${tc.id}` ? (
                      <Check className="h-3 w-3 text-emerald-400" />
                    ) : (
                      <Copy className="h-3 w-3" />
                    )}
                    {copiedKey === `in-${tc.id}` ? 'Copied' : 'Copy'}
                  </button>
                </div>
                <pre className={`whitespace-pre-wrap rounded-lg border px-3 py-2 font-mono ${codeBoxBg}`}>
                  {tc.inputData}
                </pre>
              </div>
              <div>
                <div className="mb-1 flex items-center justify-between">
                  <span className="text-[11px] font-semibold text-slate-400">Output:</span>
                  <button
                    type="button"
                    onClick={() => void handleCopy(`out-${tc.id}`, tc.expectedOutput)}
                    className="inline-flex items-center gap-1 rounded px-1.5 py-0.5 text-[10px] text-slate-400 hover:bg-white/10 hover:text-white"
                  >
                    {copiedKey === `out-${tc.id}` ? (
                      <Check className="h-3 w-3 text-emerald-400" />
                    ) : (
                      <Copy className="h-3 w-3" />
                    )}
                    {copiedKey === `out-${tc.id}` ? 'Copied' : 'Copy'}
                  </button>
                </div>
                <pre className={`whitespace-pre-wrap rounded-lg border px-3 py-2 font-mono ${codeBoxBg}`}>
                  {tc.expectedOutput}
                </pre>
              </div>
            </div>
          ))}

          <div>
            <h4 className={`font-bold ${headingCls}`}>Constraints</h4>
            <pre
              className={`mt-1 whitespace-pre-wrap rounded-lg border px-3 py-2 font-mono ${
                isDark ? 'text-amber-200' : 'text-amber-800'
              } ${codeBoxBg}`}
            >
              {problem.constraints}
            </pre>
          </div>

          {problem.sampleExplanation && (
            <div>
              <h4 className={`font-bold ${headingCls}`}>Explanation</h4>
              <p className={`mt-1 leading-relaxed ${bodyCls}`}>{problem.sampleExplanation}</p>
            </div>
          )}
        </div>
      </div>

      {/* Right: Monaco Editor + Draggable Test Case Console */}
      <div ref={rightColRef} className="flex min-h-[520px] flex-col gap-1.5 select-text">
        {/* Top Editor */}
        <div
          style={!consoleCollapsed ? { height: `calc(${editorSplitPct}% - 10px)` } : undefined}
          className={`flex flex-col overflow-hidden rounded-xl border ${paneBg} ${
            consoleCollapsed ? 'flex-1 min-h-[380px]' : 'min-h-[220px] lg:shrink-0'
          }`}
        >
          <div className={`flex flex-wrap items-center justify-between gap-2 border-b px-3 py-2 ${headerBg}`}>
            <select
              value={language}
              onChange={(e) => onLanguageChange(e.target.value as CodingLanguage)}
              className={`rounded-md border px-2.5 py-1 text-xs font-medium outline-none ${codeBoxBg}`}
            >
              {LANGUAGES.map((l) => (
                <option key={l.value} value={l.value}>
                  {l.label}
                </option>
              ))}
            </select>

            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={() => onCodeChange(starterCodeForLanguage(problem, language))}
                title="Reset to starter code"
                className="inline-flex items-center gap-1 rounded-md border border-borderSubtle px-2 py-1 text-[11px] text-slate-300 hover:bg-white/10"
              >
                <RotateCcw className="h-3.5 w-3.5" />
                Reset
              </button>
              <button
                type="button"
                disabled={runningMode !== null}
                onClick={() => void handleRunSamples()}
                className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-500 px-3 py-1.5 text-xs font-bold text-slate-950 hover:bg-emerald-400 disabled:opacity-60"
              >
                <Play className="h-3.5 w-3.5 fill-current" />
                {runningMode === 'run' ? 'Running...' : 'Run'}
              </button>
              <button
                type="button"
                disabled={runningMode !== null}
                onClick={() => void handleSubmitCode()}
                className="inline-flex items-center gap-1.5 rounded-lg bg-amber-500 px-3 py-1.5 text-xs font-bold text-slate-950 hover:bg-amber-400 disabled:opacity-60"
              >
                <Send className="h-3.5 w-3.5" />
                {runningMode === 'submit' ? 'Checking...' : 'Submit Code'}
              </button>
            </div>
          </div>

          <div className="min-h-[140px] flex-1 w-full">
            <Editor
              height="100%"
              language={monacoLang}
              theme={isDark ? 'vs-dark' : 'light'}
              value={code}
              onMount={(editor) => {
                monacoEditorRef.current = editor;
              }}
              onChange={(val) => onCodeChange(val ?? '')}
              options={{
                fontSize: 13.5,
                minimap: { enabled: false },
                scrollBeyondLastLine: false,
                automaticLayout: true,
                tabSize: 4,
                contextmenu: true,
              }}
            />
          </div>
        </div>

        {/* Interactive Draggable Track Splitter */}
        {!consoleCollapsed && (
          <div
            role="separator"
            aria-orientation="horizontal"
            onPointerDown={handleDividerPointerDown}
            onDoubleClick={() => setEditorSplitPct((p) => (p > 74 ? 62 : 82))}
            title="Drag to resize code editor and test cases"
            className="group hidden lg:flex h-3 shrink-0 cursor-row-resize items-center justify-center rounded select-none hover:bg-white/5"
          >
            <div className="inline-flex items-center rounded-full bg-slate-700/70 px-3 py-0.5 text-slate-300 group-hover:bg-emerald-500 group-hover:text-slate-950">
              <GripHorizontal className="h-3 w-3" />
            </div>
          </div>
        )}

        {/* Bottom Test Cases & Results Console */}
        <div
          className={`flex flex-col overflow-hidden rounded-xl border ${paneBg} ${
            consoleCollapsed ? 'shrink-0' : 'flex-1 min-h-[84px]'
          }`}
        >
          <div className={`flex items-center justify-between border-b px-3 py-1.5 ${headerBg}`}>
            <div className="flex flex-wrap items-center gap-1.5">
              <button
                type="button"
                onClick={() => {
                  setConsoleCollapsed(false);
                  setConsoleTab('sampleCases');
                }}
                className={`rounded-md px-2.5 py-1 text-[11px] font-semibold ${
                  consoleTab === 'sampleCases'
                    ? 'bg-emerald-500/15 text-emerald-400'
                    : 'text-slate-400 hover:text-slate-200'
                }`}
              >
                Sample Cases
              </button>
              <button
                type="button"
                onClick={() => {
                  setConsoleCollapsed(false);
                  setConsoleTab('customCases');
                }}
                className={`rounded-md px-2.5 py-1 text-[11px] font-semibold ${
                  consoleTab === 'customCases'
                    ? 'bg-violet-500/15 text-violet-300'
                    : 'text-slate-400 hover:text-slate-200'
                }`}
              >
                Custom Input
              </button>
              <button
                type="button"
                onClick={() => {
                  setConsoleCollapsed(false);
                  setConsoleTab('testResults');
                }}
                className={`inline-flex items-center gap-1.5 rounded-md px-2.5 py-1 text-[11px] font-semibold ${
                  consoleTab === 'testResults'
                    ? 'bg-amber-500/15 text-amber-300'
                    : 'text-slate-400 hover:text-slate-200'
                }`}
              >
                <Terminal className="h-3 w-3" />
                Test Results
                {submissionResult && (
                  <span
                    className={`h-2 w-2 rounded-full ${
                      submissionResult.verdict === 'ACCEPTED' ? 'bg-emerald-400' : 'bg-rose-400'
                    }`}
                  />
                )}
              </button>
            </div>

            <button
              type="button"
              onClick={() => setConsoleCollapsed((c) => !c)}
              className="rounded px-2 py-0.5 text-[11px] text-slate-400 hover:bg-white/10 hover:text-white"
            >
              {consoleCollapsed ? 'Show Console' : 'Hide'}
            </button>
          </div>

          {!consoleCollapsed && (
            <div className="flex-1 overflow-y-auto p-3 text-xs">
              {consoleTab === 'sampleCases' && (
                <div className="space-y-2.5">
                  <div className="flex flex-wrap gap-1.5">
                    {problem.sampleTestCases.map((tc, i) => (
                      <button
                        key={tc.id}
                        type="button"
                        onClick={() => setSelectedSampleIdx(i)}
                        className={`rounded-md px-2.5 py-1 font-mono text-[11px] font-semibold ${
                          selectedSampleIdx === i
                            ? 'bg-white/15 text-white'
                            : 'text-slate-400 hover:bg-white/5'
                        }`}
                      >
                        Case {i + 1}
                      </button>
                    ))}
                  </div>
                  {activeSample && (
                    <div className="space-y-2">
                      <div>
                        <p className="mb-1 text-[10px] font-semibold uppercase text-slate-400">
                          Input
                        </p>
                        <pre className={`whitespace-pre-wrap rounded-lg border px-3 py-2 font-mono ${codeBoxBg}`}>
                          {activeSample.inputData}
                        </pre>
                      </div>
                      <div>
                        <p className="mb-1 text-[10px] font-semibold uppercase text-slate-400">
                          Expected Output
                        </p>
                        <pre className={`whitespace-pre-wrap rounded-lg border px-3 py-2 font-mono ${codeBoxBg}`}>
                          {activeSample.expectedOutput}
                        </pre>
                      </div>
                    </div>
                  )}
                </div>
              )}

              {consoleTab === 'customCases' && (
                <div className="space-y-2.5">
                  <textarea
                    rows={2}
                    value={customInput}
                    onChange={(e) => setCustomInput(e.target.value)}
                    placeholder="Custom stdin..."
                    className={`w-full rounded-lg border px-3 py-2 font-mono text-xs outline-none ${codeBoxBg}`}
                  />
                  <textarea
                    rows={2}
                    value={customExpected}
                    onChange={(e) => setCustomExpected(e.target.value)}
                    placeholder="Optional expected stdout..."
                    className={`w-full rounded-lg border px-3 py-2 font-mono text-xs outline-none ${codeBoxBg}`}
                  />
                  <button
                    type="button"
                    disabled={runningMode !== null}
                    onClick={() => void handleRunCustom()}
                    className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-500 px-3 py-1.5 text-xs font-bold text-slate-950 hover:bg-emerald-400"
                  >
                    <Play className="h-3.5 w-3.5 fill-current" />
                    Run Custom Input
                  </button>
                </div>
              )}

              {consoleTab === 'testResults' && (
                runningMode !== null ? (
                  <div className={`flex flex-col items-center justify-center gap-2 rounded-lg border py-6 ${codeBoxBg}`}>
                    <Loader2 className="h-5 w-5 animate-spin text-emerald-400" />
                    <p className="font-mono text-xs text-emerald-300">
                      {runningMode === 'submit'
                        ? 'Compiling & evaluating sample + hidden exam test cases...'
                        : 'Compiling & running test cases...'}
                    </p>
                  </div>
                ) : execError ? (
                  <div className="rounded-lg border border-rose-500/40 bg-rose-500/10 p-3 text-xs text-rose-200">
                    <div className="flex items-center gap-2 font-semibold">
                      <AlertCircle className="h-4 w-4 shrink-0" />
                      <span>Execution Failed</span>
                    </div>
                    <p className="mt-1 font-mono">{execError}</p>
                  </div>
                ) : !submissionResult ? (
                  <p className="py-4 text-center text-slate-400">
                    Click <strong>Run</strong> to test sample cases, or{' '}
                    <strong>Submit Code</strong> to evaluate hidden exam test cases and score this question.
                  </p>
                ) : (
                  <div className="space-y-2.5">
                    <div className={`flex flex-wrap items-center justify-between gap-2 rounded-lg border p-2.5 ${codeBoxBg}`}>
                      <div className="flex items-center gap-2">
                        {submissionResult.verdict === 'ACCEPTED' ? (
                          <CheckCircle2 className="h-4 w-4 text-emerald-400" />
                        ) : (
                          <XCircle className="h-4 w-4 text-rose-400" />
                        )}
                        <span
                          className={`font-mono font-bold ${
                            submissionResult.verdict === 'ACCEPTED'
                              ? 'text-emerald-400'
                              : 'text-rose-400'
                          }`}
                        >
                          {submissionResult.verdict}
                        </span>
                        {runSequence > 0 && lastEvaluatedAt && (
                          <span className="font-mono text-[10px] text-slate-400">
                            Run #{runSequence} · {lastEvaluatedAt}
                          </span>
                        )}
                      </div>
                      <div className="flex items-center gap-3 font-mono text-[11px] text-slate-300">
                        <span>
                          Passed: {submissionResult.passedCases}/{submissionResult.totalCases}
                        </span>
                        {submissionResult.maxRuntimeMs !== null && (
                          <span className="inline-flex items-center gap-1">
                            <Clock className="h-3 w-3 text-cyan-400" />
                            {submissionResult.maxRuntimeMs}ms
                          </span>
                        )}
                      </div>
                    </div>

                    {submissionResult.compileOutput && (
                      <pre className="max-h-24 overflow-y-auto whitespace-pre-wrap rounded-lg border border-rose-500/35 bg-rose-500/10 p-2.5 font-mono text-[11px] text-rose-200">
                        {submissionResult.compileOutput}
                      </pre>
                    )}

                    {submissionResult.testResults.length > 0 && (
                      <>
                        <div className="flex flex-wrap gap-1.5">
                          {submissionResult.testResults.map((tc, idx) => {
                            const unlocked =
                              !tc.sample && (tc.inputData !== null || tc.expectedOutput !== null);
                            return (
                              <button
                                key={tc.caseNumber}
                                type="button"
                                onClick={() => setSelectedResultIdx(idx)}
                                className={`inline-flex items-center gap-1 rounded-md border px-2 py-1 font-mono text-[11px] font-semibold ${
                                  selectedResultIdx === idx ? 'ring-2 ring-white/25' : ''
                                } ${
                                  tc.passed
                                    ? 'border-emerald-500/40 bg-emerald-500/15 text-emerald-300'
                                    : 'border-rose-500/40 bg-rose-500/15 text-rose-300'
                                }`}
                              >
                                {!tc.sample &&
                                  (unlocked ? (
                                    <Unlock className="h-3 w-3 text-emerald-300" />
                                  ) : (
                                    <Lock className="h-3 w-3" />
                                  ))}
                                {tc.sample ? `Case ${tc.caseNumber}` : `Hidden ${tc.caseNumber}`}
                              </button>
                            );
                          })}
                        </div>

                        {activeOutcome &&
                          (activeOutcome.sample ||
                          activeOutcome.inputData !== null ||
                          activeOutcome.expectedOutput !== null ? (
                            <div className="space-y-2">
                              {!activeOutcome.sample && (
                                <div className="inline-flex items-center gap-1.5 rounded border border-emerald-500/35 bg-emerald-500/10 px-2 py-0.5 font-mono text-[10px] text-emerald-300">
                                  <Unlock className="h-3 w-3" />
                                  Hidden Case #{activeOutcome.caseNumber} Unlocked
                                </div>
                              )}
                              {activeOutcome.inputData !== null && (
                                <div>
                                  <p className="mb-1 text-[10px] font-semibold uppercase text-slate-400">
                                    Input
                                  </p>
                                  <pre className={`whitespace-pre-wrap rounded-lg border px-2.5 py-1.5 font-mono ${codeBoxBg}`}>
                                    {activeOutcome.inputData}
                                  </pre>
                                </div>
                              )}
                              <div>
                                <p className="mb-1 text-[10px] font-semibold uppercase text-slate-400">
                                  Expected Output
                                </p>
                                <pre className={`whitespace-pre-wrap rounded-lg border px-2.5 py-1.5 font-mono ${codeBoxBg}`}>
                                  {activeOutcome.expectedOutput ?? ''}
                                </pre>
                              </div>
                              <div>
                                <p className="mb-1 text-[10px] font-semibold uppercase text-slate-400">
                                  Your Output
                                </p>
                                <pre className={`whitespace-pre-wrap rounded-lg border px-2.5 py-1.5 font-mono ${codeBoxBg}`}>
                                  {activeOutcome.actualOutput || '(empty)'}
                                </pre>
                              </div>
                              {activeOutcome.errorMessage && (
                                <pre className="whitespace-pre-wrap rounded-lg border border-rose-500/35 bg-rose-500/10 px-2.5 py-1.5 font-mono text-[11px] text-rose-200">
                                  {activeOutcome.errorMessage}
                                </pre>
                              )}
                            </div>
                          ) : (
                            <div className={`rounded-lg border p-2.5 font-mono ${codeBoxBg}`}>
                              <span className="inline-flex items-center gap-1.5">
                                <Lock className="h-3.5 w-3.5 text-amber-300" />
                                Hidden Case #{activeOutcome.caseNumber}:{' '}
                                <strong>{activeOutcome.statusLabel}</strong>
                              </span>
                            </div>
                          ))}
                      </>
                    )}
                  </div>
                )
              )}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
