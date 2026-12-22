import React, { useCallback, useEffect, useState } from 'react';
import {
  AlertCircle,
  BrainCircuit,
  CheckCircle2,
  Cpu,
  Layers,
  ShieldCheck,
  Sparkles,
  XCircle,
} from 'lucide-react';
import { Navbar } from '../components/Navbar';
import { aiService } from '../services/aiService';
import { extractApiError } from '../services/apiClient';
import {
  GenerationLog,
  GenerationStatus,
  PatternProfile,
  ValidationResultItem,
} from '../types/ai';
import { DifficultyLevel, ExamSection, SourceType } from '../types/question';

export const AiStudioPage: React.FC = () => {
  const [status, setStatus] = useState<GenerationStatus | null>(null);
  const [patterns, setPatterns] = useState<PatternProfile[]>([]);
  const [validations, setValidations] = useState<ValidationResultItem[]>([]);
  const [activeTab, setActiveTab] = useState<'generator' | 'patterns' | 'validations'>('generator');

  const [section, setSection] = useState<ExamSection>('VERBAL');
  const [topic, setTopic] = useState('Grammar & Error Spotting');
  const [difficulty, setDifficulty] = useState<DifficultyLevel>('MEDIUM');
  const [sourceType, setSourceType] = useState<SourceType>('PATTERN_INSPIRED');
  const [count, setCount] = useState(3);
  const [autoApprove, setAutoApprove] = useState(true);

  const [generating, setGenerating] = useState(false);
  const [lastRun, setLastRun] = useState<GenerationLog | null>(null);
  const [error, setError] = useState<string | null>(null);

  const loadData = useCallback(async () => {
    try {
      const [s, p, v] = await Promise.all([
        aiService.getStatus(),
        aiService.getPatterns(),
        aiService.getValidationLogs(),
      ]);
      setStatus(s);
      setPatterns(p);
      setValidations(v);
    } catch (err) {
      setError(extractApiError(err).message);
    }
  }, []);

  useEffect(() => {
    void loadData();
  }, [loadData]);

  const handleGenerate = async (e: React.FormEvent) => {
    e.preventDefault();
    setGenerating(true);
    setError(null);
    setLastRun(null);
    try {
      const log = await aiService.generateBatch({
        section,
        topic: topic.trim(),
        difficulty,
        count,
        sourceType,
        autoApproveValidated: autoApprove,
      });
      setLastRun(log);
      await loadData();
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setGenerating(false);
    }
  };

  return (
    <div className="min-h-screen bg-canvas">
      <Navbar />

      <main className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
        <div className="flex flex-wrap items-center justify-between gap-4 border-b border-borderSubtle pb-6">
          <div>
            <p className="font-mono text-xs uppercase tracking-wider text-indigo-400">
              Admin AI Engine · Phase 6
            </p>
            <h1 className="mt-1 text-2xl font-bold text-white">
              Hybrid AI Generator, Pattern Analyzer & 10-Step Validator
            </h1>
            <p className="mt-1 text-sm text-slate-400">
              Pre-generate validated questions ahead of exams, monitor Gemini AI quota, and inspect
              independent solver verification logs.
            </p>
          </div>
          <span
            className={`inline-flex items-center gap-1.5 rounded-full border px-3 py-1 font-mono text-xs ${
              status?.geminiConfigured
                ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-300'
                : 'border-amber-500/40 bg-amber-500/10 text-amber-300'
            }`}
          >
            <BrainCircuit className="h-3.5 w-3.5" />
            {status?.geminiConfigured ? status.providerName : 'Gemini Offline (Fallback Active)'}
          </span>
        </div>

        {/* Status Cards */}
        <section className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <div className="card-panel p-5">
            <span className="text-xs text-slate-400">Daily Gemini Quota</span>
            <p className="mt-2 text-2xl font-bold text-white">
              {status?.requestsUsedToday ?? 0} / {status?.dailyRequestLimit ?? 100}
            </p>
            <p className="mt-1 text-xs text-slate-400">API calls used today (UTC)</p>
          </div>

          <div className="card-panel p-5">
            <span className="text-xs text-slate-400">Pool Refill Threshold</span>
            <p className="mt-2 text-2xl font-bold text-indigo-300">
              {status?.minQuestionsThreshold ?? 10}
            </p>
            <p className="mt-1 text-xs text-slate-400">Min questions per topic/difficulty</p>
          </div>

          <div className="card-panel p-5">
            <span className="text-xs text-slate-400">Validations Passed</span>
            <p className="mt-2 text-2xl font-bold text-emerald-300">
              {status?.totalValidationsPassed ?? 0}
            </p>
            <p className="mt-1 text-xs text-slate-400">Approved by 10-step pipeline</p>
          </div>

          <div className="card-panel p-5">
            <span className="text-xs text-slate-400">Validations Rejected</span>
            <p className="mt-2 text-2xl font-bold text-rose-300">
              {status?.totalValidationsRejected ?? 0}
            </p>
            <p className="mt-1 text-xs text-slate-400">Blocked from question bank</p>
          </div>
        </section>

        {/* Tabs */}
        <div className="mt-6 flex gap-2 border-b border-borderSubtle pb-3">
          <button
            type="button"
            onClick={() => setActiveTab('generator')}
            className={activeTab === 'generator' ? 'btn-primary px-4 py-2 text-xs' : 'btn-secondary px-4 py-2 text-xs'}
          >
            <Sparkles className="h-3.5 w-3.5" />
            Batch Generator & Logs
          </button>
          <button
            type="button"
            onClick={() => setActiveTab('patterns')}
            className={activeTab === 'patterns' ? 'btn-primary px-4 py-2 text-xs' : 'btn-secondary px-4 py-2 text-xs'}
          >
            <Layers className="h-3.5 w-3.5" />
            TCS Pattern Analyzer
          </button>
          <button
            type="button"
            onClick={() => setActiveTab('validations')}
            className={activeTab === 'validations' ? 'btn-primary px-4 py-2 text-xs' : 'btn-secondary px-4 py-2 text-xs'}
          >
            <ShieldCheck className="h-3.5 w-3.5" />
            Validation Audit ({validations.length})
          </button>
        </div>

        {error && (
          <div className="mt-4 flex items-center gap-2 rounded-lg border border-rose-500/40 bg-rose-500/10 p-3 text-xs text-rose-200">
            <AlertCircle className="h-4 w-4 shrink-0" />
            <span>{error}</span>
          </div>
        )}

        {activeTab === 'generator' && (
          <div className="mt-6 grid gap-6 lg:grid-cols-3">
            <div className="card-panel p-6">
              <h2 className="text-base font-bold text-white">Trigger Batch AI Generation</h2>
              <p className="mt-1 text-xs text-slate-400">
                Every generated item passes schema, duplicate, ambiguity, and second-call solver
                verification before entering the bank.
              </p>

              <form onSubmit={handleGenerate} className="mt-4 space-y-4">
                <div>
                  <label className="mb-1 block text-xs text-slate-300">Section</label>
                  <select
                    value={section}
                    onChange={(e) => setSection(e.target.value as ExamSection)}
                    className="input-field"
                  >
                    <option value="VERBAL">VERBAL</option>
                    <option value="REASONING">REASONING</option>
                    <option value="NUMERICAL">NUMERICAL</option>
                    <option value="ADVANCED_APTITUDE">ADVANCED_APTITUDE</option>
                  </select>
                </div>

                <div>
                  <label className="mb-1 block text-xs text-slate-300">Syllabus Topic</label>
                  <input
                    type="text"
                    required
                    value={topic}
                    onChange={(e) => setTopic(e.target.value)}
                    className="input-field"
                  />
                </div>

                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label className="mb-1 block text-xs text-slate-300">Difficulty</label>
                    <select
                      value={difficulty}
                      onChange={(e) => setDifficulty(e.target.value as DifficultyLevel)}
                      className="input-field"
                    >
                      <option value="EASY">EASY</option>
                      <option value="MEDIUM">MEDIUM</option>
                      <option value="HARD">HARD</option>
                      <option value="EXPERT">EXPERT</option>
                    </select>
                  </div>

                  <div>
                    <label className="mb-1 block text-xs text-slate-300">Batch Count (1-10)</label>
                    <input
                      type="number"
                      min={1}
                      max={10}
                      value={count}
                      onChange={(e) => setCount(Number(e.target.value))}
                      className="input-field"
                    />
                  </div>
                </div>

                <div>
                  <label className="mb-1 block text-xs text-slate-300">Source Provenance Label</label>
                  <select
                    value={sourceType}
                    onChange={(e) => setSourceType(e.target.value as SourceType)}
                    className="input-field"
                  >
                    <option value="PATTERN_INSPIRED">Pattern-Inspired Original</option>
                    <option value="AI_GENERATED">AI Generated Original</option>
                  </select>
                </div>

                <label className="flex items-center gap-2 text-xs text-slate-300">
                  <input
                    type="checkbox"
                    checked={autoApprove}
                    onChange={(e) => setAutoApprove(e.target.checked)}
                    className="accent-indigo-500"
                  />
                  Auto-approve items passing all 10 validation checks
                </label>

                <button type="submit" disabled={generating} className="btn-primary w-full">
                  <Cpu className="h-4 w-4" />
                  {generating ? 'Running Pipeline...' : 'Generate & Validate Batch'}
                </button>
              </form>

              {lastRun && (
                <div className="mt-4 rounded-lg border border-borderSubtle bg-canvas p-3 text-xs">
                  <p className="font-mono font-bold text-indigo-300">Run #{lastRun.id}: {lastRun.status}</p>
                  <p className="mt-1 text-slate-300">
                    Generated: {lastRun.generatedCount} · Approved: {lastRun.approvedCount} ·
                    Rejected: {lastRun.rejectedCount} · API calls: {lastRun.apiCallsUsed}
                  </p>
                  {lastRun.errorMessage && (
                    <p className="mt-1 text-amber-300">{lastRun.errorMessage}</p>
                  )}
                </div>
              )}
            </div>

            <div className="card-panel p-6 lg:col-span-2">
              <h2 className="mb-4 text-base font-bold text-white">Recent Generation Jobs</h2>
              <div className="overflow-x-auto">
                <table className="w-full text-left text-xs">
                  <thead className="border-b border-borderSubtle text-slate-400">
                    <tr>
                      <th className="py-2 pr-3">Section / Topic</th>
                      <th className="py-2 pr-3">Status</th>
                      <th className="py-2 pr-3">Approved / Rejected</th>
                      <th className="py-2 pr-3">API Calls</th>
                      <th className="py-2">Time</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-borderSubtle">
                    {(status?.recentLogs || []).map((log) => (
                      <tr key={log.id} className="text-slate-200">
                        <td className="py-2.5 pr-3">
                          <p className="font-semibold text-indigo-300">{log.section} · {log.difficulty}</p>
                          <p className="text-slate-400">{log.topic}</p>
                        </td>
                        <td className="py-2.5 pr-3 font-mono">{log.status}</td>
                        <td className="py-2.5 pr-3 font-mono">
                          <span className="text-emerald-300">{log.approvedCount}</span> /{' '}
                          <span className="text-rose-300">{log.rejectedCount}</span>
                        </td>
                        <td className="py-2.5 pr-3 font-mono">{log.apiCallsUsed}</td>
                        <td className="py-2.5 text-slate-400">
                          {new Date(log.createdAt).toLocaleString()}
                        </td>
                      </tr>
                    ))}
                    {(status?.recentLogs || []).length === 0 && (
                      <tr>
                        <td colSpan={5} className="py-8 text-center text-slate-400">
                          No AI generation jobs triggered yet.
                        </td>
                      </tr>
                    )}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        )}

        {activeTab === 'patterns' && (
          <div className="mt-6 grid gap-5 md:grid-cols-2">
            {patterns.map((p) => (
              <div key={p.section} className="card-panel p-6">
                <div className="flex items-center justify-between">
                  <h2 className="text-lg font-bold text-indigo-300">{p.section}</h2>
                  <span className="font-mono text-xs text-slate-400">{p.difficultyFocus}</span>
                </div>
                <div className="mt-4 space-y-3 text-xs">
                  <div>
                    <p className="font-semibold text-slate-200">Common Topics</p>
                    <p className="mt-1 text-slate-400">{p.commonTopics.join(' · ')}</p>
                  </div>
                  <div>
                    <p className="font-semibold text-slate-200">Repeated Structures</p>
                    <ul className="mt-1 list-disc pl-4 text-slate-400">
                      {p.repeatedStructures.map((s) => (
                        <li key={s}>{s}</li>
                      ))}
                    </ul>
                  </div>
                  <div>
                    <p className="font-semibold text-slate-200">Recommended Techniques</p>
                    <p className="mt-1 text-cyan-300">{p.solvingTechniques.join(' · ')}</p>
                  </div>
                  <p className="border-t border-borderSubtle pt-2 text-[11px] text-slate-500">
                    {p.disclaimer}
                  </p>
                </div>
              </div>
            ))}
          </div>
        )}

        {activeTab === 'validations' && (
          <div className="card-panel mt-6 overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead className="border-b border-borderSubtle bg-canvas/80 text-slate-400">
                  <tr>
                    <th className="px-4 py-3">Candidate Preview</th>
                    <th className="px-4 py-3">Result</th>
                    <th className="px-4 py-3">Independent Solver</th>
                    <th className="px-4 py-3">Duplicate Check</th>
                    <th className="px-4 py-3">Reason</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-borderSubtle">
                  {validations.map((v) => (
                    <tr key={v.id} className="text-slate-200">
                      <td className="max-w-md px-4 py-3">{v.questionTextPreview}</td>
                      <td className="px-4 py-3">
                        {v.passed ? (
                          <span className="inline-flex items-center gap-1 text-emerald-400 font-mono">
                            <CheckCircle2 className="h-3.5 w-3.5" /> PASSED
                          </span>
                        ) : (
                          <span className="inline-flex items-center gap-1 text-rose-400 font-mono">
                            <XCircle className="h-3.5 w-3.5" /> REJECTED
                          </span>
                        )}
                      </td>
                      <td className="px-4 py-3 font-mono">
                        {v.independentSolverMatched ? 'MATCHED' : 'MISMATCH'}
                      </td>
                      <td className="px-4 py-3 font-mono">
                        {v.notDuplicate ? 'UNIQUE' : 'DUPLICATE'}
                      </td>
                      <td className="px-4 py-3 text-slate-400">{v.rejectionReason || '—'}</td>
                    </tr>
                  ))}
                  {validations.length === 0 && (
                    <tr>
                      <td colSpan={5} className="px-4 py-8 text-center text-slate-400">
                        No validation records yet.
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
          </div>
        )}
      </main>
    </div>
  );
};
