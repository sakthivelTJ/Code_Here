import React, { useCallback, useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import Editor from '@monaco-editor/react';
import {
  AlertCircle,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  Clock,
  Code2,
  Cpu,
  History,
  Layers,
  Lock,
  Play,
  RotateCcw,
  Send,
  Sparkles,
  X,
  XCircle,
} from 'lucide-react';
import { Navbar } from '../components/Navbar';
import { useTheme } from '../context/ThemeContext';
import { codingService } from '../services/codingService';
import { extractApiError } from '../services/apiClient';
import { CodingLanguage, CodingProblem, CodingSubmission } from '../types/coding';
import { DifficultyLevel } from '../types/question';

const DSA_TOPICS: Array<{ name: string; tag: string; desc: string }> = [
  { name: 'Arrays', tag: 'Core', desc: 'Subarrays, rotations, frequency & Kadane' },
  { name: 'Strings', tag: 'Core', desc: 'Anagrams, palindromes & parsing' },
  { name: 'Binary Search', tag: 'Search', desc: 'Lower/upper bound & search on answer' },
  { name: 'Prefix Sum', tag: 'Range', desc: 'Range sum queries & difference arrays' },
  { name: 'Two Pointers', tag: 'Pattern', desc: 'Pair sums, partitioning & sorted scans' },
  { name: 'Sliding Window', tag: 'Pattern', desc: 'Fixed & variable window optimization' },
  { name: 'HashMap & HashSet', tag: 'Hashing', desc: 'O(1) lookup, counting & duplicates' },
  { name: 'Sorting', tag: 'Order', desc: 'Custom comparators, intervals & merge' },
  { name: 'Recursion', tag: 'Logic', desc: 'Divide & conquer and recursive trees' },
  { name: 'Backtracking', tag: 'Search', desc: 'Subsets, permutations & N-Queens style' },
  { name: 'Greedy Algorithms', tag: 'Optimal', desc: 'Scheduling, intervals & local choices' },
  { name: 'Dynamic Programming', tag: 'DP', desc: '1D/2D memoization, knapsack & LIS' },
  { name: 'Matrices', tag: '2D Grid', desc: 'Spiral traversal, rotation & grid BFS' },
  { name: 'Stack & Queue', tag: 'Linear', desc: 'Next greater element, monotonic stack' },
  { name: 'Linked List', tag: 'Pointers', desc: 'Fast/slow cycle detection & reversal' },
  { name: 'Trees', tag: 'Hierarchy', desc: 'BST, traversals, LCA & tree height' },
  { name: 'Graphs', tag: 'Network', desc: 'BFS, DFS, shortest path & topological' },
  { name: 'Number Problems', tag: 'Math', desc: 'Primes, GCD, modular arithmetic & bits' },
];

const DIFFICULTY_OPTIONS: Array<{
  level: DifficultyLevel;
  label: string;
  hint: string;
  idleClass: string;
  activeClass: string;
  dotClass: string;
}> = [
  {
    level: 'EASY',
    label: 'Easy',
    hint: 'Fundamentals & direct implementation',
    idleClass: 'border-emerald-500/35 bg-emerald-500/10 text-emerald-100 hover:border-emerald-400',
    activeClass: 'border-emerald-400 bg-emerald-500/25 text-white ring-2 ring-emerald-500/40',
    dotClass: 'bg-emerald-400',
  },
  {
    level: 'MEDIUM',
    label: 'Medium',
    hint: 'Multi-step patterns & hashing',
    idleClass: 'border-cyan-500/35 bg-cyan-500/10 text-cyan-100 hover:border-cyan-400',
    activeClass: 'border-cyan-400 bg-cyan-500/25 text-white ring-2 ring-cyan-500/40',
    dotClass: 'bg-cyan-400',
  },
  {
    level: 'HARD',
    label: 'Hard',
    hint: 'Optimized constraints & edge cases',
    idleClass: 'border-amber-500/35 bg-amber-500/10 text-amber-100 hover:border-amber-400',
    activeClass: 'border-amber-400 bg-amber-500/25 text-white ring-2 ring-amber-500/40',
    dotClass: 'bg-amber-400',
  },
  {
    level: 'EXPERT',
    label: 'Expert',
    hint: 'Prime-level algorithmic challenges',
    idleClass: 'border-rose-500/35 bg-rose-500/10 text-rose-100 hover:border-rose-400',
    activeClass: 'border-rose-400 bg-rose-500/25 text-white ring-2 ring-rose-500/40',
    dotClass: 'bg-rose-400',
  },
];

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
  const [showTopicsPanel, setShowTopicsPanel] = useState(true);
  const [selectedTopicForAi, setSelectedTopicForAi] = useState<string | null>(null);
  const [selectedDifficultyForAi, setSelectedDifficultyForAi] = useState<DifficultyLevel>('MEDIUM');
  const [generatingAi, setGeneratingAi] = useState(false);
  const [aiError, setAiError] = useState<string | null>(null);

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
      if (mode === 'submit') {
        const updatedHistory = await codingService.listProblemSubmissions(selectedProblem.id);
        setSubmissions(updatedHistory);
      }
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setRunning(false);
    }
  };

  const openTopicModal = (topicName: string) => {
    setSelectedTopicForAi(topicName);
    setSelectedDifficultyForAi('MEDIUM');
    setAiError(null);
  };

  const handleGenerateTopicProblem = async () => {
    if (!selectedTopicForAi || generatingAi) return;
    setGeneratingAi(true);
    setAiError(null);
    try {
      const created = await codingService.generateProblem({
        topic: selectedTopicForAi,
        difficulty: selectedDifficultyForAi,
      });
      setProblems((prev) => [created, ...prev]);
      selectProblem(created, language);
      setLeftTab('statement');
      setSelectedTopicForAi(null);
    } catch (err) {
      setAiError(extractApiError(err).message);
    } finally {
      setGeneratingAi(false);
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
              ? 'Coding Sandbox Ready'
              : 'Coding Sandbox Offline'}
          </span>
        </div>

        {/* DSA Topics AI Generator Section */}
        <section className="card-panel mb-5 p-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="flex items-center gap-2">
              <Layers className="h-4 w-4 text-indigo-400" />
              <div>
                <h2 className="text-sm font-bold text-white">
                  DSA Topics — Generate Random Problem with Gemini AI
                </h2>
                <p className="text-[11px] text-slate-400">
                  Click any DSA topic below, select a difficulty level, and Gemini AI will generate
                  a fresh coding challenge.
                </p>
              </div>
            </div>
            <button
              type="button"
              onClick={() => setShowTopicsPanel((prev) => !prev)}
              className="btn-secondary px-3 py-1.5 text-xs"
            >
              {showTopicsPanel ? (
                <>
                  <ChevronUp className="h-3.5 w-3.5" />
                  Hide Topics
                </>
              ) : (
                <>
                  <ChevronDown className="h-3.5 w-3.5" />
                  Show DSA Topics ({DSA_TOPICS.length})
                </>
              )}
            </button>
          </div>

          {showTopicsPanel && (
            <div className="mt-4 grid gap-2.5 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-6">
              {DSA_TOPICS.map((topic) => (
                <button
                  key={topic.name}
                  type="button"
                  onClick={() => openTopicModal(topic.name)}
                  className="group rounded-xl border border-borderSubtle bg-canvas/75 p-3 text-left transition hover:border-indigo-400/70 hover:bg-indigo-500/10"
                >
                  <div className="flex items-center justify-between gap-1">
                    <span className="text-xs font-semibold text-white group-hover:text-indigo-300">
                      {topic.name}
                    </span>
                    <Sparkles className="h-3 w-3 shrink-0 text-indigo-400 opacity-75 group-hover:opacity-100" />
                  </div>
                  <p className="mt-1 line-clamp-2 text-[10px] text-slate-400">{topic.desc}</p>
                </button>
              ))}
            </div>
          )}
        </section>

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
                      <Play className="h-3.5 w-3.5 text-emerald-400" />
                      {running ? 'Running...' : 'Run Code'}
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
                    Click <strong>Run Code</strong> to test sample cases (does not add to submission
                    history), or <strong>Submit Code</strong> to evaluate hidden test cases and save
                    your submission.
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
                        {activeResult.submissionMode === 'RUN' && (
                          <span className="rounded border border-borderSubtle bg-elevated px-2 py-0.5 font-mono text-[10px] text-slate-300">
                            Sample Run · Not Saved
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

      {/* Difficulty Selection Modal for Gemini DSA Problem Generation */}
      {selectedTopicForAi && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4 backdrop-blur-sm"
          onClick={() => !generatingAi && setSelectedTopicForAi(null)}
        >
          <div
            className="card-panel w-full max-w-lg p-6"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="mb-4 flex items-center justify-between border-b border-borderSubtle pb-3">
              <div>
                <p className="font-mono text-[11px] uppercase tracking-wider text-indigo-400">
                  Gemini AI Coding Generator
                </p>
                <h2 className="text-lg font-bold text-white">
                  Topic: {selectedTopicForAi}
                </h2>
              </div>
              <button
                type="button"
                disabled={generatingAi}
                onClick={() => setSelectedTopicForAi(null)}
                className="rounded-lg p-1 text-slate-400 hover:bg-elevated hover:text-white"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <p className="mb-3 text-xs text-slate-300">
              Choose the difficulty level for your randomized <strong>{selectedTopicForAi}</strong>{' '}
              coding challenge:
            </p>

            {aiError && (
              <div className="mb-4 flex items-start gap-2 rounded-lg border border-rose-500/40 bg-rose-500/10 p-3 text-xs text-rose-200">
                <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-rose-400" />
                <span>{aiError}</span>
              </div>
            )}

            <div className="grid grid-cols-2 gap-3">
              {DIFFICULTY_OPTIONS.map((opt) => {
                const isSelected = selectedDifficultyForAi === opt.level;
                return (
                  <button
                    key={opt.level}
                    type="button"
                    disabled={generatingAi}
                    onClick={() => setSelectedDifficultyForAi(opt.level)}
                    className={`rounded-xl border p-3.5 text-left transition ${
                      isSelected ? opt.activeClass : opt.idleClass
                    }`}
                  >
                    <div className="flex items-center gap-2 text-xs font-bold">
                      <span className={`h-2.5 w-2.5 rounded-full ${opt.dotClass}`} />
                      {opt.label}
                    </div>
                    <p className="mt-1 text-[11px] text-slate-300/80">{opt.hint}</p>
                  </button>
                );
              })}
            </div>

            <div className="mt-6 flex justify-end gap-3 border-t border-borderSubtle pt-4">
              <button
                type="button"
                disabled={generatingAi}
                onClick={() => setSelectedTopicForAi(null)}
                className="btn-secondary text-xs"
              >
                Cancel
              </button>
              <button
                type="button"
                disabled={generatingAi}
                onClick={() => void handleGenerateTopicProblem()}
                className="btn-primary text-xs"
              >
                <Sparkles className="h-4 w-4" />
                {generatingAi ? 'Generating with Gemini...' : 'Generate Question'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
