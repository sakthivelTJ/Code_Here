import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  AlertCircle,
  Code2,
  Cpu,
  Layers,
  Shuffle,
  Sparkles,
  X,
} from 'lucide-react';
import { Navbar } from '../components/Navbar';
import { codingService } from '../services/codingService';
import { extractApiError } from '../services/apiClient';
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

type ModalMode =
  | { kind: 'TOPIC'; topicName: string }
  | { kind: 'RANDOM' };

export const CodingWorkspacePage: React.FC = () => {
  const navigate = useNavigate();
  const [sandboxReady, setSandboxReady] = useState<boolean>(false);
  const [modalMode, setModalMode] = useState<ModalMode | null>(null);
  const [selectedDifficulty, setSelectedDifficulty] = useState<DifficultyLevel | 'RANDOM'>('MEDIUM');
  const [generatingAi, setGeneratingAi] = useState(false);
  const [aiError, setAiError] = useState<string | null>(null);

  useEffect(() => {
    codingService
      .getSandboxStatus()
      .then((status) => setSandboxReady(status.sandboxReady))
      .catch(() => setSandboxReady(false));
  }, []);

  const openTopicModal = (topicName: string) => {
    setModalMode({ kind: 'TOPIC', topicName });
    setSelectedDifficulty('MEDIUM');
    setAiError(null);
  };

  const openRandomModal = () => {
    setModalMode({ kind: 'RANDOM' });
    setSelectedDifficulty('RANDOM');
    setAiError(null);
  };

  const handleGenerate = async () => {
    if (!modalMode || generatingAi) return;
    setGeneratingAi(true);
    setAiError(null);

    const chosenTopic =
      modalMode.kind === 'RANDOM'
        ? DSA_TOPICS[Math.floor(Math.random() * DSA_TOPICS.length)].name
        : modalMode.topicName;

    const allLevels: DifficultyLevel[] = ['EASY', 'MEDIUM', 'HARD', 'EXPERT'];
    const chosenDifficulty: DifficultyLevel =
      selectedDifficulty === 'RANDOM'
        ? allLevels[Math.floor(Math.random() * allLevels.length)]
        : selectedDifficulty;

    try {
      const created = await codingService.generateProblem({
        topic: chosenTopic,
        difficulty: chosenDifficulty,
      });
      setModalMode(null);
      navigate(`/coding/${created.id}`, { state: { problem: created } });
    } catch (err) {
      setAiError(extractApiError(err).message);
    } finally {
      setGeneratingAi(false);
    }
  };

  return (
    <div className="min-h-screen bg-canvas select-text">
      <Navbar />

      <main className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
        {/* Header Bar */}
        <div className="mb-6 flex flex-wrap items-center justify-between gap-4 border-b border-borderSubtle pb-5">
          <div>
            <div className="flex items-center gap-2 text-indigo-400">
              <Code2 className="h-5 w-5" />
              <p className="font-mono text-xs uppercase tracking-wider">Coding Lab</p>
            </div>
            <h1 className="mt-1 text-2xl font-bold text-white sm:text-3xl">
              DSA Topics &amp; Random Coding Generator
            </h1>
            <p className="mt-1 text-sm text-slate-400">
              Pick any DSA topic or generate a random challenge. After selecting difficulty, a
              dedicated coding workspace opens automatically.
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-3">
            <span
              className={`inline-flex items-center gap-1.5 rounded-full border px-3 py-1 font-mono text-[11px] ${
                sandboxReady
                  ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-300'
                  : 'border-amber-500/40 bg-amber-500/10 text-amber-300'
              }`}
            >
              <Cpu className="h-3.5 w-3.5" />
              {sandboxReady ? 'Coding Sandbox Ready' : 'Coding Sandbox Offline'}
            </span>

            <button
              type="button"
              onClick={openRandomModal}
              className="btn-primary text-xs"
            >
              <Shuffle className="h-4 w-4" />
              Generate Random Question
            </button>
          </div>
        </div>

        {/* Random Question Highlight Banner */}
        <section className="card-panel mb-6 flex flex-col items-start justify-between gap-4 border-indigo-500/35 bg-gradient-to-r from-indigo-950/35 via-surface to-indigo-950/20 p-5 sm:flex-row sm:items-center">
          <div>
            <div className="flex items-center gap-2 text-xs font-semibold text-indigo-300">
              <Sparkles className="h-4 w-4" />
              Surprise Practice Challenge
            </div>
            <h2 className="mt-1 text-base font-bold text-white">
              Want an unexpected interview-style problem?
            </h2>
            <p className="mt-1 text-xs text-slate-300">
              Randomly pick any DSA topic and difficulty, generate a fresh question with Gemini AI,
              and jump straight into the code editor.
            </p>
          </div>
          <button
            type="button"
            onClick={openRandomModal}
            className="btn-primary shrink-0 text-xs"
          >
            <Shuffle className="h-4 w-4" />
            Random Question
          </button>
        </section>

        {/* DSA Topics Grid ONLY */}
        <section className="card-panel p-6">
          <div className="mb-5 flex items-center gap-2">
            <Layers className="h-4 w-4 text-indigo-400" />
            <div>
              <h2 className="text-base font-bold text-white">
                All DSA Topics ({DSA_TOPICS.length})
              </h2>
              <p className="text-xs text-slate-400">
                Click any topic to choose a difficulty level and open a new coding problem.
              </p>
            </div>
          </div>

          <div className="grid gap-3 sm:grid-cols-2 md:grid-cols-3 lg:grid-cols-4">
            {DSA_TOPICS.map((topic) => (
              <button
                key={topic.name}
                type="button"
                onClick={() => openTopicModal(topic.name)}
                className="card-panel group flex flex-col justify-between p-4 text-left transition hover:border-indigo-400/70 hover:bg-indigo-500/10"
              >
                <div>
                  <div className="flex items-center justify-between gap-2">
                    <span className="rounded border border-indigo-500/30 bg-indigo-500/10 px-2 py-0.5 font-mono text-[10px] text-indigo-300">
                      {topic.tag}
                    </span>
                    <Sparkles className="h-3.5 w-3.5 text-indigo-400 opacity-75 group-hover:opacity-100" />
                  </div>
                  <h3 className="mt-3 text-sm font-bold text-white group-hover:text-indigo-300">
                    {topic.name}
                  </h3>
                  <p className="mt-1 text-xs text-slate-400">{topic.desc}</p>
                </div>
                <p className="mt-3 font-mono text-[11px] font-semibold text-indigo-300">
                  Generate &amp; Solve →
                </p>
              </button>
            ))}
          </div>
        </section>
      </main>

      {/* Difficulty Selection Modal (Topic or Random Question) */}
      {modalMode && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4 backdrop-blur-sm"
          onClick={() => !generatingAi && setModalMode(null)}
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
                  {modalMode.kind === 'RANDOM'
                    ? 'Random DSA Challenge'
                    : `Topic: ${modalMode.topicName}`}
                </h2>
              </div>
              <button
                type="button"
                disabled={generatingAi}
                onClick={() => setModalMode(null)}
                className="rounded-lg p-1 text-slate-400 hover:bg-elevated hover:text-white"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <p className="mb-3 text-xs text-slate-300">
              {modalMode.kind === 'RANDOM'
                ? 'Choose a difficulty level (or Random) to generate a random DSA topic problem:'
                : `Choose the difficulty level for your ${modalMode.topicName} coding challenge:`}
            </p>

            {aiError && (
              <div className="mb-4 flex items-start gap-2 rounded-lg border border-rose-500/40 bg-rose-500/10 p-3 text-xs text-rose-200">
                <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-rose-400" />
                <span>{aiError}</span>
              </div>
            )}

            <div className="grid grid-cols-2 gap-3">
              {DIFFICULTY_OPTIONS.map((opt) => {
                const isSelected = selectedDifficulty === opt.level;
                return (
                  <button
                    key={opt.level}
                    type="button"
                    disabled={generatingAi}
                    onClick={() => setSelectedDifficulty(opt.level)}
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

              {modalMode.kind === 'RANDOM' && (
                <button
                  type="button"
                  disabled={generatingAi}
                  onClick={() => setSelectedDifficulty('RANDOM')}
                  className={`col-span-2 rounded-xl border p-3.5 text-left transition ${
                    selectedDifficulty === 'RANDOM'
                      ? 'border-indigo-400 bg-indigo-500/25 text-white ring-2 ring-indigo-500/40'
                      : 'border-indigo-500/35 bg-indigo-500/10 text-indigo-100 hover:border-indigo-400'
                  }`}
                >
                  <div className="flex items-center gap-2 text-xs font-bold">
                    <Shuffle className="h-3.5 w-3.5 text-indigo-300" />
                    Random Difficulty (Surprise Me)
                  </div>
                  <p className="mt-1 text-[11px] text-slate-300/80">
                    Randomly selects both the DSA topic and difficulty level.
                  </p>
                </button>
              )}
            </div>

            <div className="mt-6 flex justify-end gap-3 border-t border-borderSubtle pt-4">
              <button
                type="button"
                disabled={generatingAi}
                onClick={() => setModalMode(null)}
                className="btn-secondary text-xs"
              >
                Cancel
              </button>
              <button
                type="button"
                disabled={generatingAi}
                onClick={() => void handleGenerate()}
                className="btn-primary text-xs"
              >
                <Sparkles className="h-4 w-4" />
                {generatingAi ? 'Generating & Opening Editor...' : 'Generate & Open Editor'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
