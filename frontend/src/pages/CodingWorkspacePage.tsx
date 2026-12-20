import React, { useCallback, useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import Editor from '@monaco-editor/react';
import {
  AlertCircle,
  CheckCircle2,
  Clock,
  Code2,
  Cpu,
  History,
  Lock,
  Play,
  RotateCcw,
  Send,
  Sparkles,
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

function starterForLanguage(problem: CodingProblem, lang: CodingLanguage): string {
  if (lang === 'PYTHON_3') return problem.starterCodePython;
  if (lang === 'CPP') return problem.starterCodeCpp;
  return problem.starterCodeJava;
}

export const CodingWorkspacePage: React.FC = () => {
  const { problemId } = useParams();
  const { isDark } = useTheme();
  const [problems, setProblems] = useState<CodingProblem[]>([]);
  const [selectedProblem, setSelectedProblem] = useState<CodingProblem | null>(null);
  const [language, setLanguage] = useState<CodingLanguage>('JAVA_21');
  const [code, setCode] = useState<string>('');
  const [sandboxReady, setSandboxReady] = useState<boolean>(false);

  const [leftTab, setLeftTab] = useState<'statement' | 'submissions'>('statement');
  const [submissions, setSubmissions] = useState<CodingSubmission[]>([]);
  const [activeResult, setActiveResult] = useState<CodingSubmission | null>(null);
  const [running, setRunning] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const selectProblem = useCallback((prob: CodingProblem, lang: CodingLanguage) => {
    setSelectedProblem(prob);
    setCode(starterForLanguage(prob, lang));
    setActiveResult(null);
    codingService
      .listProblemSubmissions(prob.id)
      .then(setSubmissions)
      .catch(() => setSubmissions([]));
  }, []);

  useEffect(() => {
    Promise.all([codingService.listProblems(), codingService.getSandboxStatus()])
      .then(([list, status]) => {
        setProblems(list);
        setSandboxReady(status.sandboxReady);
        if (list.length > 0) {
          const target = problemId
            ? list.find((p) => p.id === Number(problemId)) || list[0]
            : list[0];
          selectProblem(target, 'JAVA_21');
        }
      })
      .catch((err) => setError(extractApiError(err).message))
      .finally(() => setLoading(false));
  }, [problemId, selectProblem]);

  const handleLanguageChange = (nextLang: CodingLanguage) => {
    setLanguage(nextLang);
    if (selectedProblem) {
      setCode(starterForLanguage(selectedProblem, nextLang));
    }
  };

  const handleReset = () => {
    if (selectedProblem) {
      setCode(starterForLanguage(selectedProblem, language));
      setActiveResult(null);
    }
  };

  const handleRunOrSubmit = async (mode: 'run' | 'submit') => {
    if (!selectedProblem) return;
    setRunning(true);
    setError(null);
    try {
      const res =
        mode === 'run'
          ? await codingService.runSamples({
              problemId: selectedProblem.id,
              language,
              sourceCode: code,
            })
          : await codingService.submitSolution({
              problemId: selectedProblem.id,
              language,
              sourceCode: code,
            });
      setActiveResult(res);
      const updatedHistory = await codingService.listProblemSubmissions(selectedProblem.id);
      setSubmissions(updatedHistory);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setRunning(false);
    }
  };

  const monacoLang = LANGUAGES.find((l) => l.value === language)?.monaco || 'java';

  return (
    <div className="min-h-screen bg-canvas">
      <Navbar />

      <main className="mx-auto max-w-[1500px] px-4 py-6 sm:px-6">
        {/* Top Problem Selector & Judge0 Status */}
        <div className="mb-4 flex flex-wrap items-center justify-between gap-3 border-b border-borderSubtle pb-4">
          <div className="flex flex-wrap items-center gap-3">
            <div className="flex items-center gap-2 text-indigo-400">
              <Code2 className="h-5 w-5" />
              <h1 className="text-lg font-bold text-white">Coding Environment</h1>
            </div>

            {problems.length > 0 && (
              <select
                value={selectedProblem?.id ?? ''}
                onChange={(e) => {
                  const found = problems.find((p) => p.id === Number(e.target.value));
                  if (found) selectProblem(found, language);
                }}
                className="input-field w-auto min-w-[260px] py-1.5 text-xs"
              >
                {problems.map((p) => (
                  <option key={p.id} value={p.id}>
                    #{p.id} · {p.title} ({p.difficulty})
                  </option>
                ))}
              </select>
            )}
          </div>

          <span
            className={`inline-flex items-center gap-1.5 rounded-full border px-3 py-1 font-mono text-[11px] ${
              sandboxReady
                ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-300'
                : 'border-amber-500/40 bg-amber-500/10 text-amber-300'
            }`}
          >
            <Cpu className="h-3.5 w-3.5" />
            {sandboxReady
              ? 'Judge0 Sandbox Ready'
              : 'Judge0 Sandbox Disabled (Enable JUDGE0_ENABLED=true)'}
          </span>
        </div>

        {/* Mobile Screen Notice */}
        <div className="mb-4 rounded-xl border border-amber-500/40 bg-amber-500/10 p-4 text-xs text-amber-200 md:hidden">
          Coding assessment works best on a tablet or desktop screen. Please use a larger screen
          for the Monaco code editor.
        </div>

        {error && (
          <div className="mb-4 flex items-center gap-2 rounded-lg border border-rose-500/40 bg-rose-500/10 p-3 text-xs text-rose-200">
            <AlertCircle className="h-4 w-4 shrink-0" />
            <span>{error}</span>
          </div>
        )}

        {loading ? (
          <div className="py-12 text-center text-sm text-slate-400">Loading coding problems...</div>
        ) : !selectedProblem ? (
          <div className="py-12 text-center text-sm text-slate-400">No coding problems found.</div>
        ) : (
          <div className="grid gap-4 lg:grid-cols-2">
            {/* LEFT PANE: Statement / Samples / History */}
            <section className="card-panel flex max-h-[780px] flex-col overflow-hidden">
              <div className="flex border-b border-borderSubtle px-4 pt-3">
                <button
                  type="button"
                  onClick={() => setLeftTab('statement')}
                  className={`border-b-2 px-4 pb-2.5 text-xs font-semibold transition ${
                    leftTab === 'statement'
                      ? 'border-indigo-500 text-indigo-300'
                      : 'border-transparent text-slate-400 hover:text-slate-200'
                  }`}
                >
                  Problem Statement
                </button>
                <button
                  type="button"
                  onClick={() => setLeftTab('submissions')}
                  className={`inline-flex items-center gap-1.5 border-b-2 px-4 pb-2.5 text-xs font-semibold transition ${
                    leftTab === 'submissions'
                      ? 'border-indigo-500 text-indigo-300'
                      : 'border-transparent text-slate-400 hover:text-slate-200'
                  }`}
                >
                  <History className="h-3.5 w-3.5" />
                  Submissions ({submissions.length})
                </button>
              </div>

              <div className="flex-1 overflow-y-auto p-5 text-sm">
                {leftTab === 'statement' ? (
                  <div className="space-y-5">
                    <div>
                      <div className="flex flex-wrap items-center gap-2 text-xs">
                        <span className="rounded border border-indigo-500/30 bg-indigo-500/10 px-2 py-0.5 font-mono text-indigo-300">
                          {selectedProblem.difficulty}
                        </span>
                        <span className="text-slate-400">{selectedProblem.topic}</span>
                        <span className="ml-auto font-mono text-slate-400">
                          Time: {selectedProblem.timeLimitMs}ms · Marks: {selectedProblem.maxMarks}
                        </span>
                      </div>
                      <h2 className="mt-2 text-xl font-bold text-white">{selectedProblem.title}</h2>
                      <p className="mt-3 whitespace-pre-line leading-relaxed text-slate-300">
                        {selectedProblem.statement}
                      </p>
                    </div>

                    <div>
                      <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-400">
                        Input Format
                      </h3>
                      <p className="mt-1 whitespace-pre-line text-xs leading-relaxed text-slate-300">
                        {selectedProblem.inputFormat}
                      </p>
                    </div>

                    <div>
                      <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-400">
                        Output Format
                      </h3>
                      <p className="mt-1 whitespace-pre-line text-xs leading-relaxed text-slate-300">
                        {selectedProblem.outputFormat}
                      </p>
                    </div>

                    <div>
                      <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-400">
                        Constraints
                      </h3>
                      <pre className="mt-1 whitespace-pre-wrap rounded-lg border border-borderSubtle bg-canvas p-3 font-mono text-xs text-amber-200">
                        {selectedProblem.constraints}
                      </pre>
                    </div>

                    <div className="space-y-3">
                      <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-400">
                        Sample Test Cases
                      </h3>
                      {selectedProblem.sampleTestCases.map((tc, i) => (
                        <div
                          key={tc.id}
                          className="grid gap-2 rounded-lg border border-borderSubtle bg-canvas/80 p-3 sm:grid-cols-2"
                        >
                          <div>
                            <p className="mb-1 font-mono text-[10px] uppercase text-slate-400">
                              Sample Input {i + 1}
                            </p>
                            <pre className="whitespace-pre-wrap font-mono text-xs text-slate-200">
                              {tc.inputData}
                            </pre>
                          </div>
                          <div>
                            <p className="mb-1 font-mono text-[10px] uppercase text-slate-400">
                              Sample Output {i + 1}
                            </p>
                            <pre className="whitespace-pre-wrap font-mono text-xs text-emerald-300">
                              {tc.expectedOutput}
                            </pre>
                          </div>
                        </div>
                      ))}
                      {selectedProblem.sampleExplanation && (
                        <p className="text-xs text-slate-400">
                          <strong className="text-slate-300">Explanation:</strong>{' '}
                          {selectedProblem.sampleExplanation}
                        </p>
                      )}
                    </div>
                  </div>
                ) : (
                  <div className="space-y-3">
                    {submissions.length === 0 ? (
                      <p className="py-8 text-center text-xs text-slate-400">
                        No submissions yet for this problem.
                      </p>
                    ) : (
                      submissions.map((sub) => (
                        <div
                          key={sub.submissionId}
                          className="rounded-lg border border-borderSubtle bg-canvas/70 p-3.5 text-xs"
                        >
                          <div className="flex items-center justify-between">
                            <span className="font-mono font-bold text-indigo-300">
                              {sub.verdict}
                            </span>
                            <span className="font-mono text-slate-400">
                              {sub.passedCases}/{sub.totalCases} passed · {sub.scoreAwarded}/
                              {sub.maxScore}m
                            </span>
                          </div>
                          <p className="mt-1 text-slate-400">
                            {sub.language} · {sub.submissionMode} ·{' '}
                            {new Date(sub.submittedAt).toLocaleString()}
                          </p>
                          {sub.feedbackSummary && (
                            <p className="mt-2 text-slate-300">{sub.feedbackSummary}</p>
                          )}
                        </div>
                      ))
                    )}
                  </div>
                )}
              </div>
            </section>

            {/* RIGHT PANE: Monaco Editor + Run/Submit + Output Console */}
            <section className="flex flex-col gap-4">
              <div className="card-panel overflow-hidden">
                <div className="flex flex-wrap items-center justify-between gap-2 border-b border-borderSubtle bg-canvas/80 px-4 py-2.5">
                  <select
                    value={language}
                    onChange={(e) => handleLanguageChange(e.target.value as CodingLanguage)}
                    className="rounded-lg border border-borderSubtle bg-surface px-3 py-1.5 text-xs font-medium text-slate-200"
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
                      onClick={handleReset}
                      className="btn-secondary px-3 py-1.5 text-xs"
                    >
                      <RotateCcw className="h-3.5 w-3.5" />
                      Reset
                    </button>
                    <button
                      type="button"
                      disabled={running}
                      onClick={() => void handleRunOrSubmit('run')}
                      className="btn-secondary px-3 py-1.5 text-xs"
                    >
                      <Play className="h-3.5 w-3.5 text-cyan-400" />
                      Run Samples
                    </button>
                    <button
                      type="button"
                      disabled={running}
                      onClick={() => void handleRunOrSubmit('submit')}
                      className="btn-primary px-3.5 py-1.5 text-xs"
                    >
                      <Send className="h-3.5 w-3.5" />
                      {running ? 'Evaluating...' : 'Submit Code'}
                    </button>
                  </div>
                </div>

                <div className="h-[380px] w-full">
                  <Editor
                    height="100%"
                    language={monacoLang}
                    theme={isDark ? 'vs-dark' : 'light'}
                    value={code}
                    onChange={(val) => setCode(val ?? '')}
                    options={{
                      fontSize: 13,
                      minimap: { enabled: false },
                      scrollBeyondLastLine: false,
                      automaticLayout: true,
                      tabSize: 4,
                    }}
                  />
                </div>
              </div>

              {/* Evaluation & Feedback Panel */}
              <div className="card-panel p-4">
                <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-400">
                  Evaluation & Feedback Console
                </h3>

                {!activeResult ? (
                  <p className="mt-3 text-xs text-slate-400">
                    Click <strong>Run Samples</strong> to test against public sample cases, or{' '}
                    <strong>Submit Code</strong> to evaluate against hidden test cases.
                  </p>
                ) : (
                  <div className="mt-3 space-y-3 text-xs">
                    <div className="flex flex-wrap items-center justify-between gap-2 rounded-lg border border-borderSubtle bg-canvas p-3">
                      <div className="flex items-center gap-2">
                        {activeResult.verdict === 'ACCEPTED' ? (
                          <CheckCircle2 className="h-4 w-4 text-emerald-400" />
                        ) : (
                          <XCircle className="h-4 w-4 text-rose-400" />
                        )}
                        <span className="font-mono text-sm font-bold text-white">
                          {activeResult.verdict}
                        </span>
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
                      <pre className="max-h-32 overflow-y-auto whitespace-pre-wrap rounded-lg border border-rose-500/30 bg-rose-500/10 p-3 font-mono text-[11px] text-rose-200">
                        {activeResult.compileOutput}
                      </pre>
                    )}

                    {activeResult.feedbackSummary && (
                      <div className="flex items-start gap-2 rounded-lg border border-indigo-500/30 bg-indigo-500/10 p-3 text-indigo-200">
                        <Sparkles className="mt-0.5 h-4 w-4 shrink-0 text-indigo-400" />
                        <p className="leading-relaxed">{activeResult.feedbackSummary}</p>
                      </div>
                    )}

                    <div className="grid gap-2 sm:grid-cols-2">
                      {activeResult.testResults.map((tc) => (
                        <div
                          key={tc.caseNumber}
                          className={`rounded-lg border p-2.5 ${
                            tc.passed
                              ? 'border-emerald-500/30 bg-emerald-500/10'
                              : 'border-rose-500/30 bg-rose-500/10'
                          }`}
                        >
                          <div className="flex items-center justify-between font-mono text-[11px]">
                            <span className="inline-flex items-center gap-1 font-semibold">
                              {!tc.sample && <Lock className="h-3 w-3" />}
                              {tc.sample ? `Sample #${tc.caseNumber}` : `Hidden #${tc.caseNumber}`}
                            </span>
                            <span>{tc.statusLabel}</span>
                          </div>
                          {tc.sample && tc.actualOutput !== null && (
                            <p className="mt-1 truncate font-mono text-[11px] text-slate-300">
                              Out: {tc.actualOutput} (Exp: {tc.expectedOutput})
                            </p>
                          )}
                        </div>
                      ))}
                    </div>
                  </div>
                )}
              </div>
            </section>
          </div>
        )}
      </main>
    </div>
  );
};
