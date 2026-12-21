import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  AlertCircle,
  ArrowLeft,
  ArrowRight,
  Building2,
  Clock,
  Code2,
  History,
  Layers,
  Lock,
  Shuffle,
  Sliders,
  Sparkles,
  X,
} from 'lucide-react';
import { Navbar } from '../components/Navbar';
import { examService } from '../services/examService';
import { extractApiError } from '../services/apiClient';
import {
  DifficultyFilterMode,
  ExamAttemptSummary,
  ExamMode,
  ExamPack,
} from '../types/exam';
import { DifficultyLevel, ExamSection } from '../types/question';

const DIFFICULTY_MODES: Array<{
  value: DifficultyFilterMode;
  label: string;
  badge: string;
  hint: string;
  idleClass: string;
  activeClass: string;
  badgeClass: string;
  dotClass: string;
}> = [
  {
    value: 'MIXED',
    label: 'Mixed (Default)',
    badge: 'BALANCED',
    hint: '20% Easy · 40% Med · 30% Hard · 10% Expert',
    idleClass:
      'border-indigo-500/30 bg-indigo-500/[0.06] text-indigo-100 hover:border-indigo-400/70 hover:bg-indigo-500/15',
    activeClass:
      'border-indigo-400 bg-indigo-500/25 text-white ring-2 ring-indigo-500/40 shadow-lg shadow-indigo-500/15',
    badgeClass: 'bg-indigo-500/25 text-indigo-200 border-indigo-400/40',
    dotClass: 'bg-indigo-400',
  },
  {
    value: 'EASY',
    label: 'Easy Only',
    badge: 'LEVEL 1',
    hint: '100% Fundamental concepts',
    idleClass:
      'border-emerald-500/30 bg-emerald-500/[0.06] text-emerald-100 hover:border-emerald-400/70 hover:bg-emerald-500/15',
    activeClass:
      'border-emerald-400 bg-emerald-500/25 text-white ring-2 ring-emerald-500/40 shadow-lg shadow-emerald-500/15',
    badgeClass: 'bg-emerald-500/25 text-emerald-200 border-emerald-400/40',
    dotClass: 'bg-emerald-400',
  },
  {
    value: 'MEDIUM',
    label: 'Medium Only',
    badge: 'LEVEL 2',
    hint: '100% Multi-step problems',
    idleClass:
      'border-cyan-500/30 bg-cyan-500/[0.06] text-cyan-100 hover:border-cyan-400/70 hover:bg-cyan-500/15',
    activeClass:
      'border-cyan-400 bg-cyan-500/25 text-white ring-2 ring-cyan-500/40 shadow-lg shadow-cyan-500/15',
    badgeClass: 'bg-cyan-500/25 text-cyan-200 border-cyan-400/40',
    dotClass: 'bg-cyan-400',
  },
  {
    value: 'HARD',
    label: 'Hard Only',
    badge: 'LEVEL 3',
    hint: '100% Complex reasoning',
    idleClass:
      'border-amber-500/30 bg-amber-500/[0.06] text-amber-100 hover:border-amber-400/70 hover:bg-amber-500/15',
    activeClass:
      'border-amber-400 bg-amber-500/25 text-white ring-2 ring-amber-500/40 shadow-lg shadow-amber-500/15',
    badgeClass: 'bg-amber-500/25 text-amber-200 border-amber-400/40',
    dotClass: 'bg-amber-400',
  },
  {
    value: 'EXPERT',
    label: 'Expert Only',
    badge: 'PRIME',
    hint: '100% Prime-level challenges',
    idleClass:
      'border-rose-500/30 bg-rose-500/[0.06] text-rose-100 hover:border-rose-400/70 hover:bg-rose-500/15',
    activeClass:
      'border-rose-400 bg-rose-500/25 text-white ring-2 ring-rose-500/40 shadow-lg shadow-rose-500/15',
    badgeClass: 'bg-rose-500/25 text-rose-200 border-rose-400/40',
    dotClass: 'bg-rose-400',
  },
  {
    value: 'CUSTOM',
    label: 'Custom % Split',
    badge: 'CUSTOM',
    hint: 'Set your own difficulty percentages',
    idleClass:
      'border-purple-500/30 bg-purple-500/[0.06] text-purple-100 hover:border-purple-400/70 hover:bg-purple-500/15',
    activeClass:
      'border-purple-400 bg-purple-500/25 text-white ring-2 ring-purple-500/40 shadow-lg shadow-purple-500/15',
    badgeClass: 'bg-purple-500/25 text-purple-200 border-purple-400/40',
    dotClass: 'bg-purple-400',
  },
];

const SECTION_OVERRIDE_STYLES: Record<string, string> = {
  '': 'border-borderSubtle bg-surface text-slate-300',
  EASY: 'border-emerald-500/50 bg-emerald-500/15 text-emerald-200',
  MEDIUM: 'border-cyan-500/50 bg-cyan-500/15 text-cyan-200',
  HARD: 'border-amber-500/50 bg-amber-500/15 text-amber-200',
  EXPERT: 'border-rose-500/50 bg-rose-500/15 text-rose-200',
};

const TCS_LOGO_URL =
  'https://give.do/static/img/logos/19WJ/9aad65c4-4ada-437d-a056-cd099c1e88ef.png';

const TcsNqtLogo: React.FC<{ size?: 'md' | 'lg' }> = ({ size = 'lg' }) => (
  <div
    className={`inline-flex shrink-0 items-center justify-center overflow-hidden border border-indigo-400/30 bg-white shadow-lg shadow-indigo-500/10 ${
      size === 'lg' ? 'h-16 w-16 rounded-2xl p-1.5' : 'h-12 w-12 rounded-xl p-1'
    }`}
  >
    <img
      src={TCS_LOGO_URL}
      alt="TCS NQT"
      className="h-full w-full object-contain"
      loading="lazy"
    />
  </div>
);

interface UpcomingTrack {
  id: string;
  name: string;
  subtitle: string;
  badge: string;
}

const UPCOMING_TRACKS: UpcomingTrack[] = [
  {
    id: 'INFOSYS',
    name: 'Infosys',
    subtitle: 'SP / DSE & Systems Engineer practice tracks (Coming Soon)',
    badge: 'UPCOMING',
  },
  {
    id: 'DELOITTE',
    name: 'Deloitte',
    subtitle: 'NLA Aptitude, Verbal & Coding assessment pack (Coming Soon)',
    badge: 'UPCOMING',
  },
];

export const ExamSelectionPage: React.FC = () => {
  const navigate = useNavigate();
  const [selectedTrack, setSelectedTrack] = useState<'TCS_NQT' | null>(null);
  const [packs, setPacks] = useState<ExamPack[]>([]);
  const [attempts, setAttempts] = useState<ExamAttemptSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Configuration Modal
  const [selectedPack, setSelectedPack] = useState<ExamPack | null>(null);
  const [examMode, setExamMode] = useState<ExamMode>('REAL_EXAM');
  const [difficultyMode, setDifficultyMode] = useState<DifficultyFilterMode>('MIXED');
  const [easyPct, setEasyPct] = useState(20);
  const [mediumPct, setMediumPct] = useState(40);
  const [hardPct, setHardPct] = useState(30);
  const [expertPct, setExpertPct] = useState(10);
  const [topicFilter, setTopicFilter] = useState('');
  const [customSection, setCustomSection] = useState<ExamSection>('NUMERICAL');
  const [customQuestionCount, setCustomQuestionCount] = useState('');
  const [seedInput, setSeedInput] = useState('');
  const [sectionOverrides, setSectionOverrides] = useState<Partial<Record<ExamSection, DifficultyLevel>>>({});
  const [generating, setGenerating] = useState(false);
  const [genError, setGenError] = useState<string | null>(null);

  useEffect(() => {
    Promise.all([examService.listPacks(), examService.listAttempts()])
      .then(([packList, attemptList]) => {
        setPacks(packList);
        setAttempts(attemptList);
      })
      .catch((err) => setError(extractApiError(err).message))
      .finally(() => setLoading(false));
  }, []);

  const openConfig = (pack: ExamPack) => {
    setSelectedPack(pack);
    setExamMode(pack.examMode);
    if (pack.code === 'PRIME_CHALLENGE') {
      setDifficultyMode('CUSTOM');
      setEasyPct(0);
      setMediumPct(20);
      setHardPct(50);
      setExpertPct(30);
    } else if (pack.code === 'DIGITAL_CHALLENGE') {
      setDifficultyMode('CUSTOM');
      setEasyPct(10);
      setMediumPct(45);
      setHardPct(35);
      setExpertPct(10);
    } else {
      setDifficultyMode('MIXED');
      setEasyPct(20);
      setMediumPct(40);
      setHardPct(30);
      setExpertPct(10);
    }
    setTopicFilter('');
    setCustomSection('NUMERICAL');
    setCustomQuestionCount('');
    setSeedInput('');
    setSectionOverrides({});
    setGenError(null);
  };

  const customSum = easyPct + mediumPct + hardPct + expertPct;

  const handleGenerate = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedPack) return;
    if (difficultyMode === 'CUSTOM' && customSum !== 100) {
      setGenError('Custom difficulty percentages must add up to exactly 100%.');
      return;
    }

    setGenerating(true);
    setGenError(null);
    try {
      const cleanedOverrides: Partial<Record<ExamSection, DifficultyLevel>> = {};
      Object.entries(sectionOverrides).forEach(([k, v]) => {
        if (v) cleanedOverrides[k as ExamSection] = v;
      });

      const generated = await examService.generateExam({
        examCode: selectedPack.code,
        examMode,
        difficultyMode,
        easyPct: difficultyMode === 'CUSTOM' ? easyPct : undefined,
        mediumPct: difficultyMode === 'CUSTOM' ? mediumPct : undefined,
        hardPct: difficultyMode === 'CUSTOM' ? hardPct : undefined,
        expertPct: difficultyMode === 'CUSTOM' ? expertPct : undefined,
        sectionDifficulties:
          Object.keys(cleanedOverrides).length > 0 ? cleanedOverrides : undefined,
        customSection: selectedPack.code === 'TOPIC_PRACTICE' ? customSection : undefined,
        topicFilter: topicFilter.trim() || undefined,
        customQuestionCount: customQuestionCount ? Number(customQuestionCount) : undefined,
        seed: seedInput.trim() ? Number(seedInput.trim()) : undefined,
      });

      navigate(`/exams/attempt/${generated.attempt.attemptId}`, {
        state: { generatedExam: generated },
      });
    } catch (err) {
      setGenError(extractApiError(err).message);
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
              {selectedTrack === 'TCS_NQT' ? 'TCS NQT Practice Track' : 'Assessment Tracks'}
            </p>
            <h1 className="mt-1 text-2xl font-bold text-white">
              {selectedTrack === 'TCS_NQT'
                ? 'TCS NQT Exam Formats & Mock Builder'
                : 'Choose Your Assessment Track'}
            </h1>
            <p className="mt-1 text-sm text-slate-400">
              {selectedTrack === 'TCS_NQT'
                ? 'Configurable TCS NQT practice formats with randomized question sets, shuffled options, and seeded generation. Practice models only — not official hiring criteria.'
                : 'Select a hiring track to explore its exam formats, section mocks, and practice packs.'}
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            {selectedTrack && (
              <button
                type="button"
                onClick={() => setSelectedTrack(null)}
                className="btn-secondary text-xs"
              >
                <ArrowLeft className="h-4 w-4" />
                All Tracks
              </button>
            )}
            <Link to="/dashboard" className="btn-secondary text-xs">
              <ArrowLeft className="h-4 w-4" />
              Back to Dashboard
            </Link>
          </div>
        </div>

        {error && (
          <div className="mt-6 flex items-center gap-2 rounded-lg border border-rose-500/40 bg-rose-500/10 p-3 text-xs text-rose-200">
            <AlertCircle className="h-4 w-4 shrink-0" />
            <span>{error}</span>
          </div>
        )}

        {loading ? (
          <div className="py-12 text-center text-sm text-slate-400">Loading exam formats...</div>
        ) : !selectedTrack ? (
          <div className="mt-6 space-y-6">
            <div className="grid gap-5 md:grid-cols-2 lg:grid-cols-3">
              {/* Primary TCS NQT Track Card */}
              <button
                type="button"
                onClick={() => setSelectedTrack('TCS_NQT')}
                className="card-panel group flex flex-col justify-between p-6 text-left transition hover:border-indigo-500/70 hover:bg-surface/90"
              >
                <div>
                  <div className="flex items-start justify-between gap-4">
                    <TcsNqtLogo size="lg" />
                    <span className="rounded-md border border-emerald-500/30 bg-emerald-500/10 px-2.5 py-1 font-mono text-[11px] font-semibold text-emerald-300">
                      {packs.length} EXAM FORMATS
                    </span>
                  </div>

                  <h2 className="mt-5 text-xl font-bold text-white group-hover:text-indigo-300">
                    TCS NQT
                  </h2>
                  <p className="mt-2 text-sm text-slate-400">
                    Complete configurable TCS NQT practice suite: Foundation, Advanced Quantitative,
                    Coding, Digital, Prime, Topic Practice & Custom Mock Builder.
                  </p>

                  <div className="mt-4 flex flex-wrap gap-1.5">
                    {['Numerical', 'Verbal', 'Reasoning', 'Advanced', 'Coding'].map((tag) => (
                      <span
                        key={tag}
                        className="rounded border border-borderSubtle bg-canvas/80 px-2 py-0.5 font-mono text-[11px] text-slate-300"
                      >
                        {tag}
                      </span>
                    ))}
                  </div>
                </div>

                <div className="mt-6 inline-flex items-center gap-2 text-sm font-semibold text-indigo-400 group-hover:text-indigo-300">
                  Open TCS NQT Exam Formats
                  <ArrowRight className="h-4 w-4 transition group-hover:translate-x-1" />
                </div>
              </button>

              {/* Extensible Future Company Tracks */}
              {UPCOMING_TRACKS.map((track) => (
                <div
                  key={track.id}
                  className="card-panel flex flex-col justify-between border-dashed p-6 opacity-70"
                >
                  <div>
                    <div className="flex items-start justify-between gap-4">
                      <div className="inline-flex h-16 w-16 items-center justify-center rounded-2xl border border-borderSubtle bg-canvas/80 text-slate-400">
                        <Building2 className="h-7 w-7" />
                      </div>
                      <span className="inline-flex items-center gap-1 rounded-md border border-slate-600/40 bg-slate-800/60 px-2.5 py-1 font-mono text-[11px] text-slate-400">
                        <Lock className="h-3 w-3" />
                        {track.badge}
                      </span>
                    </div>

                    <h2 className="mt-5 text-xl font-bold text-slate-200">{track.name}</h2>
                    <p className="mt-2 text-sm text-slate-400">{track.subtitle}</p>
                  </div>

                  <p className="mt-6 font-mono text-xs text-slate-500">
                    Track slot ready for future question packs
                  </p>
                </div>
              ))}
            </div>
          </div>
        ) : (
          <div className="mt-6 space-y-6">
            <div className="card-panel flex flex-wrap items-center justify-between gap-4 p-5">
              <div className="flex items-center gap-4">
                <TcsNqtLogo size="md" />
                <div>
                  <h2 className="text-lg font-bold text-white">TCS NQT Practice Formats</h2>
                  <p className="text-xs text-slate-400">
                    {packs.length} configurable mock exams & topic practice packs available
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setSelectedTrack(null)}
                className="btn-secondary text-xs"
              >
                <ArrowLeft className="h-3.5 w-3.5" />
                Switch Track
              </button>
            </div>

            <div className="grid gap-5 md:grid-cols-2 lg:grid-cols-3">
              {packs.map((pack) => {
                const totalQ = pack.sections.reduce((acc, s) => acc + s.questionCount, 0);
                return (
                  <div key={pack.id} className="card-panel flex flex-col justify-between p-6">
                    <div>
                      <div className="flex items-center justify-between gap-2">
                        <span className="rounded-md border border-indigo-500/30 bg-indigo-500/10 px-2.5 py-0.5 font-mono text-[11px] text-indigo-300">
                          {pack.examMode === 'PRACTICE' ? 'PRACTICE' : 'TIMED MOCK'}
                        </span>
                        <span className="inline-flex items-center gap-1 text-xs text-slate-400">
                          <Clock className="h-3.5 w-3.5" />
                          {pack.totalDurationMinutes > 0
                            ? `${pack.totalDurationMinutes} mins`
                            : 'Untimed'}
                        </span>
                      </div>

                      <h2 className="mt-4 text-lg font-semibold text-white">{pack.title}</h2>
                      <p className="mt-2 text-sm text-slate-400">{pack.description}</p>

                      <div className="mt-4 space-y-1.5 rounded-lg border border-borderSubtle bg-canvas/70 p-3 text-xs text-slate-300">
                        <div className="flex items-center justify-between font-mono text-[11px] text-slate-400">
                          <span>{pack.sections.length} section(s)</span>
                          <span>{totalQ} questions</span>
                        </div>
                        {pack.sections.map((sec) => (
                          <div key={sec.id} className="flex items-center justify-between gap-2">
                            <span className="inline-flex items-center gap-1.5 truncate">
                              {sec.sectionType === 'CODING' ? (
                                <Code2 className="h-3.5 w-3.5 shrink-0 text-cyan-400" />
                              ) : (
                                <Layers className="h-3.5 w-3.5 shrink-0 text-indigo-400" />
                              )}
                              {sec.title}
                            </span>
                            <span className="shrink-0 font-mono text-[11px] text-slate-400">
                              {sec.questionCount}q
                            </span>
                          </div>
                        ))}
                      </div>
                    </div>

                    <button
                      type="button"
                      onClick={() => openConfig(pack)}
                      className="btn-primary mt-6 w-full text-xs"
                    >
                      <Shuffle className="h-4 w-4" />
                      Configure & Generate Exam
                      <ArrowRight className="h-4 w-4" />
                    </button>
                  </div>
                );
              })}
            </div>
          </div>
        )}

        {/* Recent Generated Attempts */}
        {attempts.length > 0 && (
          <section className="card-panel mt-10 p-6">
            <div className="mb-4 flex items-center gap-2">
              <History className="h-4 w-4 text-indigo-400" />
              <h2 className="text-lg font-semibold text-white">Recent Generated Attempts</h2>
            </div>
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead className="border-b border-borderSubtle text-slate-400">
                  <tr>
                    <th className="py-2 pr-4">Attempt</th>
                    <th className="py-2 pr-4">Exam Pack</th>
                    <th className="py-2 pr-4">Difficulty</th>
                    <th className="py-2 pr-4">Questions</th>
                    <th className="py-2 pr-4">Seed</th>
                    <th className="py-2 text-right">Action</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-borderSubtle">
                  {attempts.slice(0, 8).map((a) => (
                    <tr key={a.attemptId} className="text-slate-200">
                      <td className="py-2.5 pr-4 font-mono">#{a.attemptId}</td>
                      <td className="py-2.5 pr-4 font-medium">{a.examTitle}</td>
                      <td className="py-2.5 pr-4 font-mono text-indigo-300">
                        {a.difficultyMode} ({a.easyPct}/{a.mediumPct}/{a.hardPct}/{a.expertPct})
                      </td>
                      <td className="py-2.5 pr-4">{a.totalQuestions}</td>
                      <td className="py-2.5 pr-4 font-mono text-slate-400">{a.randomSeed}</td>
                      <td className="py-2.5 text-right">
                        {a.status === 'SUBMITTED' || a.status === 'TIMED_OUT' ? (
                          <Link
                            to={`/exams/attempt/${a.attemptId}/results`}
                            className="font-semibold text-emerald-400 hover:text-emerald-300"
                          >
                            View Results ({a.score}/{a.totalMarks}) →
                          </Link>
                        ) : (
                          <Link
                            to={`/exams/attempt/${a.attemptId}/run`}
                            className="font-semibold text-indigo-400 hover:text-indigo-300"
                          >
                            {a.status === 'IN_PROGRESS' ? 'Resume Exam →' : 'Start Exam →'}
                          </Link>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>
        )}
      </main>

      {/* Configuration Modal */}
      {selectedPack && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4">
          <div className="card-panel max-h-[92vh] w-full max-w-2xl overflow-y-auto p-6">
            <div className="mb-4 flex items-center justify-between border-b border-borderSubtle pb-3">
              <div>
                <p className="font-mono text-[11px] uppercase tracking-wider text-indigo-400">
                  Randomized Exam Builder
                </p>
                <h2 className="text-lg font-bold text-white">{selectedPack.title}</h2>
              </div>
              <button
                type="button"
                onClick={() => setSelectedPack(null)}
                className="text-slate-400 hover:text-white"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            {genError && (
              <div className="mb-4 rounded-lg border border-rose-500/40 bg-rose-500/10 p-3 text-xs text-rose-200">
                {genError}
              </div>
            )}

            <form onSubmit={handleGenerate} className="space-y-5">
              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <label className="mb-1.5 block text-xs font-medium text-slate-300">
                    Examination Mode
                  </label>
                  <div className="grid grid-cols-2 gap-2">
                    <button
                      type="button"
                      onClick={() => setExamMode('REAL_EXAM')}
                      className={`rounded-lg border px-3 py-2.5 text-left text-xs transition ${
                        examMode === 'REAL_EXAM'
                          ? 'border-indigo-400 bg-indigo-500/20 font-semibold text-white ring-2 ring-indigo-500/35'
                          : 'border-borderSubtle bg-canvas/70 text-slate-300 hover:border-indigo-500/40'
                      }`}
                    >
                      <span className="block">Real Exam</span>
                      <span className="mt-0.5 block text-[10px] font-normal text-slate-400">
                        Strict timer & proctored
                      </span>
                    </button>
                    <button
                      type="button"
                      onClick={() => setExamMode('PRACTICE')}
                      className={`rounded-lg border px-3 py-2.5 text-left text-xs transition ${
                        examMode === 'PRACTICE'
                          ? 'border-emerald-400 bg-emerald-500/20 font-semibold text-white ring-2 ring-emerald-500/35'
                          : 'border-borderSubtle bg-canvas/70 text-slate-300 hover:border-emerald-500/40'
                      }`}
                    >
                      <span className="block">Practice Mode</span>
                      <span className="mt-0.5 block text-[10px] font-normal text-slate-400">
                        Hints & instant checks
                      </span>
                    </button>
                  </div>
                </div>

                <div>
                  <label className="mb-1.5 block text-xs font-medium text-slate-300">
                    Random Seed (Optional)
                  </label>
                  <input
                    type="number"
                    value={seedInput}
                    onChange={(e) => setSeedInput(e.target.value)}
                    placeholder="Auto-generated if empty"
                    className="input-field font-mono"
                  />
                </div>
              </div>

              <div>
                <label className="mb-2 flex items-center gap-1.5 text-xs font-medium text-slate-300">
                  <Sliders className="h-3.5 w-3.5 text-indigo-400" />
                  Difficulty Filter
                </label>
                <div className="grid gap-2.5 sm:grid-cols-3">
                  {DIFFICULTY_MODES.map((dm) => {
                    const isSelected = difficultyMode === dm.value;
                    return (
                      <button
                        key={dm.value}
                        type="button"
                        onClick={() => setDifficultyMode(dm.value)}
                        className={`rounded-xl border p-3 text-left transition duration-150 ${
                          isSelected ? dm.activeClass : dm.idleClass
                        }`}
                      >
                        <div className="flex items-center justify-between gap-2">
                          <span className="inline-flex items-center gap-1.5 text-xs font-semibold">
                            <span className={`h-2 w-2 rounded-full ${dm.dotClass}`} />
                            {dm.label}
                          </span>
                          <span
                            className={`rounded border px-1.5 py-0.5 font-mono text-[9px] font-bold ${dm.badgeClass}`}
                          >
                            {dm.badge}
                          </span>
                        </div>
                        <p className="mt-1.5 text-[10px] leading-snug text-slate-300/80">
                          {dm.hint}
                        </p>
                      </button>
                    );
                  })}
                </div>
              </div>

              {difficultyMode === 'CUSTOM' && (
                <div className="rounded-lg border border-borderSubtle bg-canvas/70 p-4">
                  <div className="mb-2 flex items-center justify-between text-xs">
                    <span className="font-medium text-slate-200">Custom Difficulty Mix</span>
                    <span
                      className={`font-mono font-semibold ${
                        customSum === 100 ? 'text-emerald-400' : 'text-rose-400'
                      }`}
                    >
                      Total: {customSum}%
                    </span>
                  </div>
                  <div className="grid grid-cols-4 gap-3">
                    <div>
                      <label className="mb-1 block text-[11px] text-emerald-300">Easy %</label>
                      <input
                        type="number"
                        min={0}
                        max={100}
                        value={easyPct}
                        onChange={(e) => setEasyPct(Number(e.target.value))}
                        className="input-field"
                      />
                    </div>
                    <div>
                      <label className="mb-1 block text-[11px] text-cyan-300">Medium %</label>
                      <input
                        type="number"
                        min={0}
                        max={100}
                        value={mediumPct}
                        onChange={(e) => setMediumPct(Number(e.target.value))}
                        className="input-field"
                      />
                    </div>
                    <div>
                      <label className="mb-1 block text-[11px] text-amber-300">Hard %</label>
                      <input
                        type="number"
                        min={0}
                        max={100}
                        value={hardPct}
                        onChange={(e) => setHardPct(Number(e.target.value))}
                        className="input-field"
                      />
                    </div>
                    <div>
                      <label className="mb-1 block text-[11px] text-rose-300">Expert %</label>
                      <input
                        type="number"
                        min={0}
                        max={100}
                        value={expertPct}
                        onChange={(e) => setExpertPct(Number(e.target.value))}
                        className="input-field"
                      />
                    </div>
                  </div>
                </div>
              )}

              {/* Per-section difficulty overrides */}
              {selectedPack.sections.length > 0 && (
                <div className="rounded-lg border border-borderSubtle bg-canvas/60 p-4">
                  <p className="mb-2 text-xs font-medium text-slate-300">
                    Per-Section Difficulty Override (Optional)
                  </p>
                  <div className="grid gap-2 sm:grid-cols-2">
                    {selectedPack.sections.map((sec) => (
                      <div key={sec.id} className="flex items-center justify-between gap-2 text-xs">
                        <span className="truncate text-slate-400">{sec.sectionType}</span>
                        <select
                          value={sectionOverrides[sec.sectionType] || ''}
                          onChange={(e) =>
                            setSectionOverrides((prev) => ({
                              ...prev,
                              [sec.sectionType]: (e.target.value as DifficultyLevel) || undefined,
                            }))
                          }
                          className={`rounded-md border px-2.5 py-1 text-xs font-medium transition ${
                            SECTION_OVERRIDE_STYLES[sectionOverrides[sec.sectionType] || '']
                          }`}
                        >
                          <option value="">Use Global</option>
                          <option value="EASY">EASY</option>
                          <option value="MEDIUM">MEDIUM</option>
                          <option value="HARD">HARD</option>
                          <option value="EXPERT">EXPERT</option>
                        </select>
                      </div>
                    ))}
                  </div>
                </div>
              )}

              <div className="grid gap-4 sm:grid-cols-2">
                {selectedPack.code === 'TOPIC_PRACTICE' && (
                  <div>
                    <label className="mb-1.5 block text-xs font-medium text-slate-300">
                      Target Section
                    </label>
                    <select
                      value={customSection}
                      onChange={(e) => setCustomSection(e.target.value as ExamSection)}
                      className="input-field"
                    >
                      <option value="NUMERICAL">NUMERICAL</option>
                      <option value="ADVANCED_APTITUDE">ADVANCED_APTITUDE</option>
                      <option value="VERBAL">VERBAL</option>
                      <option value="REASONING">REASONING</option>
                    </select>
                  </div>
                )}

                <div>
                  <label className="mb-1.5 block text-xs font-medium text-slate-300">
                    Topic Filter (Optional)
                  </label>
                  <input
                    type="text"
                    value={topicFilter}
                    onChange={(e) => setTopicFilter(e.target.value)}
                    placeholder="e.g. Percentages, Time & Work"
                    className="input-field"
                  />
                </div>

                <div>
                  <label className="mb-1.5 block text-xs font-medium text-slate-300">
                    Question Count Override (Optional)
                  </label>
                  <input
                    type="number"
                    min={1}
                    max={100}
                    value={customQuestionCount}
                    onChange={(e) => setCustomQuestionCount(e.target.value)}
                    placeholder="Pack default"
                    className="input-field"
                  />
                </div>
              </div>

              <div className="flex justify-end gap-3 border-t border-borderSubtle pt-4">
                <button
                  type="button"
                  onClick={() => setSelectedPack(null)}
                  className="rounded-lg border border-slate-600/60 bg-slate-800/70 px-4 py-2 text-xs font-semibold text-slate-200 transition hover:border-rose-500/50 hover:bg-rose-500/10 hover:text-rose-200"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={generating}
                  className="inline-flex items-center gap-2 rounded-lg border border-[#FFC13B]/60 bg-gradient-to-r from-[#F3CA20] via-[#FFC13B] to-[#eab308] px-5 py-2.5 text-xs font-bold text-[#0F172A] shadow-lg shadow-[#F3CA20]/20 transition hover:brightness-105 disabled:opacity-60"
                >
                  <Sparkles className="h-4 w-4" />
                  {generating ? 'Generating Exam...' : 'Generate Randomized Exam'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
