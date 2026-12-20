import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  AlertCircle,
  Check,
  Database,
  Download,
  FileUp,
  Pencil,
  Plus,
  Search,
  Trash2,
  X,
} from 'lucide-react';
import { Navbar } from '../components/Navbar';
import { questionService } from '../services/questionService';
import { extractApiError } from '../services/apiClient';
import {
  BulkImportResult,
  CategoryItem,
  CreateQuestionPayload,
  DifficultyLevel,
  ExamSection,
  QuestionBankStats,
  QuestionItem,
  QuestionStatus,
  SourceType,
} from '../types/question';

const SECTIONS: ExamSection[] = ['NUMERICAL', 'VERBAL', 'REASONING', 'ADVANCED_APTITUDE', 'CODING'];
const DIFFICULTIES: DifficultyLevel[] = ['EASY', 'MEDIUM', 'HARD', 'EXPERT'];
const STATUSES: QuestionStatus[] = ['APPROVED', 'PENDING', 'REJECTED', 'ARCHIVED'];
const SOURCES: SourceType[] = [
  'ADMIN_ADDED',
  'CODE_GENERATED',
  'AI_GENERATED',
  'OFFICIAL_SAMPLE',
  'REPORTED_PATTERN',
  'PATTERN_INSPIRED',
];

const DIFFICULTY_BADGE: Record<DifficultyLevel, string> = {
  EASY: 'border-emerald-500/30 bg-emerald-500/10 text-emerald-300',
  MEDIUM: 'border-cyan-500/30 bg-cyan-500/10 text-cyan-300',
  HARD: 'border-amber-500/30 bg-amber-500/10 text-amber-300',
  EXPERT: 'border-rose-500/30 bg-rose-500/10 text-rose-300',
};

const STATUS_BADGE: Record<QuestionStatus, string> = {
  APPROVED: 'border-emerald-500/30 bg-emerald-500/10 text-emerald-300',
  PENDING: 'border-amber-500/30 bg-amber-500/10 text-amber-300',
  REJECTED: 'border-rose-500/30 bg-rose-500/10 text-rose-300',
  ARCHIVED: 'border-slate-500/30 bg-slate-500/10 text-slate-300',
};

const CSV_TEMPLATE = `section,topic,subtopic,difficulty,questionText,optionA,optionB,optionC,optionD,correctOption,explanation,expectedTimeSeconds,marks,sourceType
NUMERICAL,Percentages,Successive & Reverse Percentages,EASY,"If a price rises by 25%, by what percent must it fall to return to the original price?",15%,20%,25%,30%,B,"25 / 125 * 100 = 20%.",45,1.00,ADMIN_ADDED
`;

export const AdminQuestionBankPage: React.FC = () => {
  const [questions, setQuestions] = useState<QuestionItem[]>([]);
  const [stats, setStats] = useState<QuestionBankStats | null>(null);
  const [categories, setCategories] = useState<CategoryItem[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [totalPages, setTotalPages] = useState(1);

  const [section, setSection] = useState<ExamSection | ''>('');
  const [difficulty, setDifficulty] = useState<DifficultyLevel | ''>('');
  const [status, setStatus] = useState<QuestionStatus | ''>('');
  const [sourceType, setSourceType] = useState<SourceType | ''>('');
  const [search, setSearch] = useState('');
  const [page, setPage] = useState(0);

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  // Create / Edit Modal
  const [showEditor, setShowEditor] = useState(false);
  const [editingItem, setEditingItem] = useState<QuestionItem | null>(null);
  const [formSection, setFormSection] = useState<ExamSection>('NUMERICAL');
  const [formTopic, setFormTopic] = useState('Percentages');
  const [formSubtopic, setFormSubtopic] = useState('General');
  const [formDifficulty, setFormDifficulty] = useState<DifficultyLevel>('MEDIUM');
  const [formSource, setFormSource] = useState<SourceType>('ADMIN_ADDED');
  const [formStatus, setFormStatus] = useState<QuestionStatus>('APPROVED');
  const [formText, setFormText] = useState('');
  const [formExplanation, setFormExplanation] = useState('');
  const [formSteps, setFormSteps] = useState('');
  const [formHint, setFormHint] = useState('');
  const [formTime, setFormTime] = useState('60');
  const [formMarks, setFormMarks] = useState('1.00');
  const [formOptions, setFormOptions] = useState<string[]>(['', '', '', '']);
  const [correctIndex, setCorrectIndex] = useState<number>(0);
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  // Bulk Import Modal
  const [showImport, setShowImport] = useState(false);
  const [importMode, setImportMode] = useState<'csv' | 'json'>('csv');
  const [csvFile, setCsvFile] = useState<File | null>(null);
  const [jsonText, setJsonText] = useState('');
  const [importing, setImporting] = useState(false);
  const [importResult, setImportResult] = useState<BulkImportResult | null>(null);
  const [importError, setImportError] = useState<string | null>(null);

  const loadAll = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [pageRes, statsRes, catRes] = await Promise.all([
        questionService.listQuestions({
          section,
          difficulty,
          status,
          sourceType,
          search,
          page,
          size: 12,
        }),
        questionService.getStats(),
        questionService.getCategories(),
      ]);
      setQuestions(pageRes.content);
      setTotalElements(pageRes.totalElements);
      setTotalPages(Math.max(pageRes.totalPages, 1));
      setStats(statsRes);
      setCategories(catRes);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  }, [section, difficulty, status, sourceType, search, page]);

  useEffect(() => {
    void loadAll();
  }, [loadAll]);

  const topicSuggestions = useMemo(() => {
    const set = new Set(
      categories.filter((c) => c.section === formSection).map((c) => c.topic)
    );
    return Array.from(set);
  }, [categories, formSection]);

  const openCreateModal = () => {
    setEditingItem(null);
    setFormSection('NUMERICAL');
    setFormTopic('Percentages');
    setFormSubtopic('General');
    setFormDifficulty('MEDIUM');
    setFormSource('ADMIN_ADDED');
    setFormStatus('APPROVED');
    setFormText('');
    setFormExplanation('');
    setFormSteps('');
    setFormHint('');
    setFormTime('60');
    setFormMarks('1.00');
    setFormOptions(['', '', '', '']);
    setCorrectIndex(0);
    setFormError(null);
    setShowEditor(true);
  };

  const openEditModal = (item: QuestionItem) => {
    setEditingItem(item);
    setFormSection(item.section);
    setFormTopic(item.topic);
    setFormSubtopic(item.subtopic);
    setFormDifficulty(item.difficulty);
    setFormSource(item.sourceType);
    setFormStatus(item.status);
    setFormText(item.questionText);
    setFormExplanation(item.explanation || '');
    setFormSteps(item.solutionSteps || '');
    setFormHint(item.formulaHint || '');
    setFormTime(String(item.expectedTimeSeconds));
    setFormMarks(String(item.marks));
    const texts = item.options.map((o) => o.optionText);
    while (texts.length < 4) texts.push('');
    setFormOptions(texts.slice(0, 4));
    const corrIdx = item.options.findIndex((o) => o.correct === true);
    setCorrectIndex(corrIdx >= 0 ? corrIdx : 0);
    setFormError(null);
    setShowEditor(true);
  };

  const handleSaveQuestion = async (e: React.FormEvent) => {
    e.preventDefault();
    setFormError(null);

    const trimmedOptions = formOptions
      .map((text, idx) => ({ optionText: text.trim(), correct: idx === correctIndex }))
      .filter((o) => o.optionText.length > 0);

    if (trimmedOptions.length < 2) {
      setFormError('Please provide at least 2 non-empty answer options.');
      return;
    }
    if (!trimmedOptions.some((o) => o.correct)) {
      setFormError('Please mark one non-empty option as the correct answer.');
      return;
    }

    const payload: CreateQuestionPayload = {
      section: formSection,
      topic: formTopic.trim(),
      subtopic: formSubtopic.trim() || 'General',
      difficulty: formDifficulty,
      questionType: 'MCQ',
      sourceType: formSource,
      status: formStatus,
      questionText: formText.trim(),
      explanation: formExplanation.trim() || undefined,
      solutionSteps: formSteps.trim() || undefined,
      formulaHint: formHint.trim() || undefined,
      expectedTimeSeconds: Number(formTime) || 60,
      marks: Number(formMarks) || 1,
      negativeMarks: 0,
      options: trimmedOptions,
    };

    setSaving(true);
    try {
      if (editingItem) {
        await questionService.updateQuestion(editingItem.id, payload);
      } else {
        await questionService.createQuestion(payload);
      }
      setShowEditor(false);
      await loadAll();
    } catch (err) {
      setFormError(extractApiError(err).message);
    } finally {
      setSaving(false);
    }
  };

  const handleStatusChange = async (id: number, nextStatus: QuestionStatus) => {
    try {
      await questionService.updateStatus(id, nextStatus);
      await loadAll();
    } catch (err) {
      setError(extractApiError(err).message);
    }
  };

  const handleDelete = async (id: number) => {
    if (!window.confirm('Delete this question permanently from the bank?')) return;
    try {
      await questionService.deleteQuestion(id);
      await loadAll();
    } catch (err) {
      setError(extractApiError(err).message);
    }
  };

  const handleImportSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setImportError(null);
    setImportResult(null);
    setImporting(true);
    try {
      if (importMode === 'csv') {
        if (!csvFile) {
          setImportError('Please select a CSV file.');
          return;
        }
        const res = await questionService.importCsv(csvFile);
        setImportResult(res);
      } else {
        const parsed = JSON.parse(jsonText) as CreateQuestionPayload[];
        if (!Array.isArray(parsed)) {
          setImportError('JSON payload must be an array of question objects.');
          return;
        }
        const res = await questionService.importJson(parsed);
        setImportResult(res);
      }
      await loadAll();
    } catch (err) {
      setImportError(err instanceof SyntaxError ? 'Invalid JSON syntax.' : extractApiError(err).message);
    } finally {
      setImporting(false);
    }
  };

  const downloadCsvTemplate = () => {
    const blob = new Blob([CSV_TEMPLATE], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = 'nqt_master_question_template.csv';
    link.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="min-h-screen bg-canvas">
      <Navbar />

      <main className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
        <div className="flex flex-wrap items-center justify-between gap-4 border-b border-borderSubtle pb-6">
          <div>
            <p className="font-mono text-xs uppercase tracking-wider text-indigo-400">
              Admin Workbench · Phase 2
            </p>
            <h1 className="mt-1 text-2xl font-bold text-white">Verified Question Bank</h1>
            <p className="mt-1 text-sm text-slate-400">
              Curate, validate, import (CSV/JSON), and moderate placement questions across all sections.
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-3">
            <button
              type="button"
              onClick={() => {
                setImportResult(null);
                setImportError(null);
                setShowImport(true);
              }}
              className="btn-secondary"
            >
              <FileUp className="h-4 w-4" />
              Bulk Import (CSV / JSON)
            </button>
            <button type="button" onClick={openCreateModal} className="btn-primary">
              <Plus className="h-4 w-4" />
              Add Question
            </button>
          </div>
        </div>

        {/* Stats Summary */}
        <section className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <div className="card-panel p-5">
            <div className="flex items-center justify-between">
              <span className="text-xs text-slate-400">Approved Pool</span>
              <Database className="h-4 w-4 text-emerald-400" />
            </div>
            <p className="mt-2 text-2xl font-bold text-white">{stats?.totalApproved ?? 0}</p>
            <p className="mt-1 text-xs text-slate-400">Ready for randomized mocks</p>
          </div>

          <div className="card-panel p-5">
            <span className="text-xs text-slate-400">Pending Review</span>
            <p className="mt-2 text-2xl font-bold text-amber-300">{stats?.totalPending ?? 0}</p>
            <p className="mt-1 text-xs text-slate-400">Awaiting admin verification</p>
          </div>

          <div className="card-panel p-5">
            <span className="text-xs text-slate-400">Rejected / Archived</span>
            <p className="mt-2 text-2xl font-bold text-slate-200">
              {(stats?.totalRejected ?? 0) + (stats?.totalArchived ?? 0)}
            </p>
            <p className="mt-1 text-xs text-slate-400">Excluded from live exams</p>
          </div>

          <div className="card-panel p-5">
            <span className="text-xs text-slate-400">Syllabus Categories</span>
            <p className="mt-2 text-2xl font-bold text-indigo-300">{categories.length}</p>
            <p className="mt-1 text-xs text-slate-400">Topics across 5 exam sections</p>
          </div>
        </section>

        {/* Filter Toolbar */}
        <section className="card-panel mt-6 p-4">
          <div className="grid gap-3 md:grid-cols-5">
            <div className="relative md:col-span-2">
              <Search className="pointer-events-none absolute left-3 top-3 h-4 w-4 text-slate-500" />
              <input
                type="text"
                value={search}
                onChange={(e) => {
                  setSearch(e.target.value);
                  setPage(0);
                }}
                placeholder="Search question text or explanation..."
                className="input-field pl-9"
              />
            </div>

            <select
              value={section}
              onChange={(e) => {
                setSection(e.target.value as ExamSection | '');
                setPage(0);
              }}
              className="input-field"
            >
              <option value="">All Sections</option>
              {SECTIONS.map((s) => (
                <option key={s} value={s}>
                  {s}
                </option>
              ))}
            </select>

            <select
              value={difficulty}
              onChange={(e) => {
                setDifficulty(e.target.value as DifficultyLevel | '');
                setPage(0);
              }}
              className="input-field"
            >
              <option value="">All Difficulties</option>
              {DIFFICULTIES.map((d) => (
                <option key={d} value={d}>
                  {d}
                </option>
              ))}
            </select>

            <div className="flex gap-2">
              <select
                value={status}
                onChange={(e) => {
                  setStatus(e.target.value as QuestionStatus | '');
                  setPage(0);
                }}
                className="input-field"
              >
                <option value="">All Statuses</option>
                {STATUSES.map((st) => (
                  <option key={st} value={st}>
                    {st}
                  </option>
                ))}
              </select>

              <select
                value={sourceType}
                onChange={(e) => {
                  setSourceType(e.target.value as SourceType | '');
                  setPage(0);
                }}
                className="input-field"
              >
                <option value="">All Sources</option>
                {SOURCES.map((src) => (
                  <option key={src} value={src}>
                    {src}
                  </option>
                ))}
              </select>
            </div>
          </div>
        </section>

        {error && (
          <div className="mt-4 flex items-center gap-2 rounded-lg border border-rose-500/40 bg-rose-500/10 p-3 text-xs text-rose-200">
            <AlertCircle className="h-4 w-4 shrink-0" />
            <span>{error}</span>
          </div>
        )}

        {/* Questions Table */}
        <section className="card-panel mt-6 overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-borderSubtle bg-canvas/80 text-xs uppercase tracking-wider text-slate-400">
                <tr>
                  <th className="px-4 py-3">Question</th>
                  <th className="px-4 py-3">Section / Topic</th>
                  <th className="px-4 py-3">Difficulty</th>
                  <th className="px-4 py-3">Source</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-borderSubtle">
                {loading ? (
                  <tr>
                    <td colSpan={6} className="px-4 py-10 text-center text-slate-400">
                      Loading verified questions...
                    </td>
                  </tr>
                ) : questions.length === 0 ? (
                  <tr>
                    <td colSpan={6} className="px-4 py-10 text-center text-slate-400">
                      No questions match the current filters.
                    </td>
                  </tr>
                ) : (
                  questions.map((q) => (
                    <tr key={q.id} className="hover:bg-elevated/40">
                      <td className="max-w-md px-4 py-3.5">
                        <p className="line-clamp-2 font-medium text-slate-100">{q.questionText}</p>
                        <p className="mt-1 font-mono text-[11px] text-slate-400">
                          #{q.id} · {q.options.length} options · {q.marks}m · {q.expectedTimeSeconds}s
                        </p>
                      </td>
                      <td className="px-4 py-3.5 text-xs">
                        <p className="font-semibold text-indigo-300">{q.section}</p>
                        <p className="text-slate-400">{q.topic}</p>
                      </td>
                      <td className="px-4 py-3.5">
                        <span
                          className={`inline-block rounded border px-2 py-0.5 font-mono text-[11px] ${DIFFICULTY_BADGE[q.difficulty]}`}
                        >
                          {q.difficulty}
                        </span>
                      </td>
                      <td className="px-4 py-3.5 text-xs text-slate-300">{q.sourceLabel}</td>
                      <td className="px-4 py-3.5">
                        <span
                          className={`inline-block rounded border px-2 py-0.5 font-mono text-[11px] ${STATUS_BADGE[q.status]}`}
                        >
                          {q.status}
                        </span>
                      </td>
                      <td className="px-4 py-3.5">
                        <div className="flex items-center justify-end gap-1.5">
                          {q.status !== 'APPROVED' && (
                            <button
                              type="button"
                              title="Approve"
                              onClick={() => handleStatusChange(q.id, 'APPROVED')}
                              className="rounded-md border border-emerald-500/30 bg-emerald-500/10 p-1.5 text-emerald-300 hover:bg-emerald-500/20"
                            >
                              <Check className="h-3.5 w-3.5" />
                            </button>
                          )}
                          {q.status !== 'REJECTED' && (
                            <button
                              type="button"
                              title="Reject"
                              onClick={() => handleStatusChange(q.id, 'REJECTED')}
                              className="rounded-md border border-amber-500/30 bg-amber-500/10 p-1.5 text-amber-300 hover:bg-amber-500/20"
                            >
                              <X className="h-3.5 w-3.5" />
                            </button>
                          )}
                          <button
                            type="button"
                            title="Edit"
                            onClick={() => openEditModal(q)}
                            className="rounded-md border border-borderSubtle bg-elevated p-1.5 text-slate-300 hover:border-indigo-500/40 hover:text-indigo-300"
                          >
                            <Pencil className="h-3.5 w-3.5" />
                          </button>
                          <button
                            type="button"
                            title="Delete"
                            onClick={() => handleDelete(q.id)}
                            className="rounded-md border border-rose-500/30 bg-rose-500/10 p-1.5 text-rose-300 hover:bg-rose-500/20"
                          >
                            <Trash2 className="h-3.5 w-3.5" />
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>

          <div className="flex items-center justify-between border-t border-borderSubtle px-4 py-3 text-xs text-slate-400">
            <span>
              Showing page {page + 1} of {totalPages} ({totalElements} total)
            </span>
            <div className="flex gap-2">
              <button
                type="button"
                disabled={page === 0}
                onClick={() => setPage((p) => Math.max(0, p - 1))}
                className="btn-secondary px-3 py-1 text-xs disabled:opacity-40"
              >
                Previous
              </button>
              <button
                type="button"
                disabled={page + 1 >= totalPages}
                onClick={() => setPage((p) => p + 1)}
                className="btn-secondary px-3 py-1 text-xs disabled:opacity-40"
              >
                Next
              </button>
            </div>
          </div>
        </section>
      </main>

      {/* Create / Edit Question Modal */}
      {showEditor && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4">
          <div className="card-panel max-h-[90vh] w-full max-w-2xl overflow-y-auto p-6">
            <div className="mb-4 flex items-center justify-between border-b border-borderSubtle pb-3">
              <h2 className="text-lg font-bold text-white">
                {editingItem ? `Edit Question #${editingItem.id}` : 'Add New Question'}
              </h2>
              <button
                type="button"
                onClick={() => setShowEditor(false)}
                className="text-slate-400 hover:text-white"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            {formError && (
              <div className="mb-4 rounded-lg border border-rose-500/40 bg-rose-500/10 p-3 text-xs text-rose-200">
                {formError}
              </div>
            )}

            <form onSubmit={handleSaveQuestion} className="space-y-4">
              <div className="grid gap-3 sm:grid-cols-3">
                <div>
                  <label className="mb-1 block text-xs text-slate-300">Section</label>
                  <select
                    value={formSection}
                    onChange={(e) => setFormSection(e.target.value as ExamSection)}
                    className="input-field"
                  >
                    {SECTIONS.map((s) => (
                      <option key={s} value={s}>
                        {s}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="mb-1 block text-xs text-slate-300">Topic</label>
                  <input
                    list="topic-suggestions"
                    required
                    value={formTopic}
                    onChange={(e) => setFormTopic(e.target.value)}
                    className="input-field"
                  />
                  <datalist id="topic-suggestions">
                    {topicSuggestions.map((t) => (
                      <option key={t} value={t} />
                    ))}
                  </datalist>
                </div>

                <div>
                  <label className="mb-1 block text-xs text-slate-300">Subtopic</label>
                  <input
                    type="text"
                    value={formSubtopic}
                    onChange={(e) => setFormSubtopic(e.target.value)}
                    className="input-field"
                  />
                </div>
              </div>

              <div className="grid gap-3 sm:grid-cols-4">
                <div>
                  <label className="mb-1 block text-xs text-slate-300">Difficulty</label>
                  <select
                    value={formDifficulty}
                    onChange={(e) => setFormDifficulty(e.target.value as DifficultyLevel)}
                    className="input-field"
                  >
                    {DIFFICULTIES.map((d) => (
                      <option key={d} value={d}>
                        {d}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="mb-1 block text-xs text-slate-300">Source Label</label>
                  <select
                    value={formSource}
                    onChange={(e) => setFormSource(e.target.value as SourceType)}
                    className="input-field"
                  >
                    {SOURCES.map((src) => (
                      <option key={src} value={src}>
                        {src}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="mb-1 block text-xs text-slate-300">Status</label>
                  <select
                    value={formStatus}
                    onChange={(e) => setFormStatus(e.target.value as QuestionStatus)}
                    className="input-field"
                  >
                    {STATUSES.map((st) => (
                      <option key={st} value={st}>
                        {st}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="grid grid-cols-2 gap-2">
                  <div>
                    <label className="mb-1 block text-xs text-slate-300">Sec</label>
                    <input
                      type="number"
                      min={10}
                      max={3600}
                      value={formTime}
                      onChange={(e) => setFormTime(e.target.value)}
                      className="input-field"
                    />
                  </div>
                  <div>
                    <label className="mb-1 block text-xs text-slate-300">Marks</label>
                    <input
                      type="number"
                      step="0.25"
                      min={0.25}
                      value={formMarks}
                      onChange={(e) => setFormMarks(e.target.value)}
                      className="input-field"
                    />
                  </div>
                </div>
              </div>

              <div>
                <label className="mb-1 block text-xs text-slate-300">Question Text</label>
                <textarea
                  required
                  rows={3}
                  minLength={10}
                  value={formText}
                  onChange={(e) => setFormText(e.target.value)}
                  className="input-field"
                  placeholder="Enter the complete question statement..."
                />
              </div>

              <div>
                <label className="mb-2 block text-xs text-slate-300">
                  Options (select radio for the single correct answer)
                </label>
                <div className="space-y-2">
                  {formOptions.map((opt, idx) => (
                    <div key={idx} className="flex items-center gap-2">
                      <input
                        type="radio"
                        name="correctOption"
                        checked={correctIndex === idx}
                        onChange={() => setCorrectIndex(idx)}
                        className="h-4 w-4 accent-indigo-500"
                      />
                      <span className="w-6 font-mono text-xs text-slate-400">
                        {String.fromCharCode(65 + idx)}
                      </span>
                      <input
                        type="text"
                        value={opt}
                        onChange={(e) => {
                          const next = [...formOptions];
                          next[idx] = e.target.value;
                          setFormOptions(next);
                        }}
                        placeholder={`Option ${String.fromCharCode(65 + idx)}`}
                        className="input-field"
                      />
                    </div>
                  ))}
                </div>
              </div>

              <div className="grid gap-3 sm:grid-cols-2">
                <div>
                  <label className="mb-1 block text-xs text-slate-300">Explanation</label>
                  <textarea
                    rows={2}
                    value={formExplanation}
                    onChange={(e) => setFormExplanation(e.target.value)}
                    className="input-field"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs text-slate-300">Solution Steps</label>
                  <textarea
                    rows={2}
                    value={formSteps}
                    onChange={(e) => setFormSteps(e.target.value)}
                    className="input-field"
                  />
                </div>
              </div>

              <div>
                <label className="mb-1 block text-xs text-slate-300">Formula / Short Hint</label>
                <input
                  type="text"
                  value={formHint}
                  onChange={(e) => setFormHint(e.target.value)}
                  className="input-field"
                />
              </div>

              <div className="flex justify-end gap-3 pt-2">
                <button type="button" onClick={() => setShowEditor(false)} className="btn-secondary">
                  Cancel
                </button>
                <button type="submit" disabled={saving} className="btn-primary">
                  {saving ? 'Saving...' : editingItem ? 'Save Changes' : 'Create Question'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Bulk Import Modal */}
      {showImport && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4">
          <div className="card-panel w-full max-w-xl p-6">
            <div className="mb-4 flex items-center justify-between border-b border-borderSubtle pb-3">
              <h2 className="text-lg font-bold text-white">Bulk Import Questions</h2>
              <button
                type="button"
                onClick={() => setShowImport(false)}
                className="text-slate-400 hover:text-white"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="mb-4 flex items-center justify-between">
              <div className="flex gap-2">
                <button
                  type="button"
                  onClick={() => setImportMode('csv')}
                  className={importMode === 'csv' ? 'btn-primary px-3 py-1.5 text-xs' : 'btn-secondary px-3 py-1.5 text-xs'}
                >
                  CSV Upload
                </button>
                <button
                  type="button"
                  onClick={() => setImportMode('json')}
                  className={importMode === 'json' ? 'btn-primary px-3 py-1.5 text-xs' : 'btn-secondary px-3 py-1.5 text-xs'}
                >
                  JSON Array
                </button>
              </div>

              <button
                type="button"
                onClick={downloadCsvTemplate}
                className="inline-flex items-center gap-1.5 text-xs font-medium text-indigo-400 hover:text-indigo-300"
              >
                <Download className="h-3.5 w-3.5" />
                Download CSV Template
              </button>
            </div>

            {importError && (
              <div className="mb-4 rounded-lg border border-rose-500/40 bg-rose-500/10 p-3 text-xs text-rose-200">
                {importError}
              </div>
            )}

            {importResult && (
              <div className="mb-4 rounded-lg border border-emerald-500/40 bg-emerald-500/10 p-3 text-xs text-emerald-200">
                <p className="font-semibold">
                  Import Summary: {importResult.importedCount} imported ·{' '}
                  {importResult.skippedDuplicateCount} duplicates skipped · {importResult.failedCount}{' '}
                  failed (out of {importResult.totalReceived})
                </p>
                {importResult.errors.length > 0 && (
                  <ul className="mt-2 list-disc pl-4 text-rose-300">
                    {importResult.errors.map((errMsg, idx) => (
                      <li key={idx}>{errMsg}</li>
                    ))}
                  </ul>
                )}
              </div>
            )}

            <form onSubmit={handleImportSubmit} className="space-y-4">
              {importMode === 'csv' ? (
                <div>
                  <label className="mb-1.5 block text-xs text-slate-300">Select `.csv` file</label>
                  <input
                    type="file"
                    accept=".csv,text/csv"
                    onChange={(e) => setCsvFile(e.target.files?.[0] || null)}
                    className="input-field"
                  />
                </div>
              ) : (
                <div>
                  <label className="mb-1.5 block text-xs text-slate-300">
                    Paste JSON array of CreateQuestionRequest objects
                  </label>
                  <textarea
                    rows={8}
                    value={jsonText}
                    onChange={(e) => setJsonText(e.target.value)}
                    placeholder='[{"section":"NUMERICAL","topic":"Percentages","difficulty":"EASY","questionText":"...","options":[{"optionText":"20%","correct":true},{"optionText":"25%","correct":false}]}]'
                    className="input-field font-mono text-xs"
                  />
                </div>
              )}

              <div className="flex justify-end gap-3">
                <button type="button" onClick={() => setShowImport(false)} className="btn-secondary">
                  Close
                </button>
                <button type="submit" disabled={importing} className="btn-primary">
                  {importing ? 'Importing...' : 'Run Import'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
