import React, { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import {
  BarChart3,
  BrainCircuit,
  CheckCircle2,
  ClipboardList,
  Code2,
  Database,
  LayoutDashboard,
  LogOut,
  Moon,
  Save,
  Shield,
  Sun,
  Terminal,
  User,
  X,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import { appConfig } from '../config/appConfig';
import { extractApiError } from '../services/apiClient';

export const Navbar: React.FC = () => {
  const { user, isAuthenticated, logout, updateProfile } = useAuth();
  const { isDark, toggleTheme } = useTheme();
  const location = useLocation();
  const navigate = useNavigate();

  const [showProfileModal, setShowProfileModal] = useState(false);
  const [fullName, setFullName] = useState(user?.fullName || '');
  const [targetRole, setTargetRole] = useState(user?.targetRole || 'TCS NQT Candidate');
  const [college, setCollege] = useState(user?.college || '');
  const [graduationYear, setGraduationYear] = useState(
    user?.graduationYear ? String(user.graduationYear) : ''
  );
  const [preferredLanguage, setPreferredLanguage] = useState(user?.preferredLanguage || 'JAVA_21');
  const [saving, setSaving] = useState(false);
  const [saveFeedback, setSaveFeedback] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  useEffect(() => {
    if (!user) return;
    setFullName(user.fullName || '');
    setTargetRole(user.targetRole || 'TCS NQT Candidate');
    setCollege(user.college || '');
    setGraduationYear(user.graduationYear ? String(user.graduationYear) : '');
    setPreferredLanguage(user.preferredLanguage || 'JAVA_21');
  }, [user, showProfileModal]);

  const handleOpenProfile = () => {
    setSaveFeedback(null);
    setShowProfileModal(true);
  };

  const handleProfileSave = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setSaveFeedback(null);
    try {
      await updateProfile({
        fullName: fullName.trim(),
        targetRole: targetRole.trim(),
        college: college.trim(),
        graduationYear: graduationYear ? Number(graduationYear) : undefined,
        preferredLanguage,
      });
      setSaveFeedback({ type: 'ok', text: 'Candidate profile updated.' });
    } catch (err) {
      setSaveFeedback({ type: 'err', text: extractApiError(err).message });
    } finally {
      setSaving(false);
    }
  };

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  const navLinkClass = (path: string) =>
    `inline-flex items-center gap-2 rounded-lg px-3 py-1.5 text-sm font-medium transition ${
      location.pathname === path
        ? 'bg-indigo-500/15 text-indigo-300 border border-indigo-500/30'
        : 'text-slate-400 hover:text-slate-100 hover:bg-elevated'
    }`;

  return (
    <>
      <header className="sticky top-0 z-30 border-b border-borderSubtle bg-canvas/85 backdrop-blur-md">
        <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6 lg:px-8">
          <div className="flex items-center gap-8">
            <Link to={isAuthenticated ? '/dashboard' : '/'} className="flex items-center gap-2.5">
              <div className="flex h-9 w-9 items-center justify-center rounded-lg border border-indigo-500/40 bg-indigo-600/20 text-indigo-400">
                <Terminal className="h-5 w-5" />
              </div>
              <span className="text-base font-bold tracking-tight text-slate-100">
                {appConfig.appName}
              </span>
            </Link>

            {isAuthenticated && (
              <nav className="hidden items-center gap-2 md:flex">
                <Link to="/dashboard" className={navLinkClass('/dashboard')}>
                  <LayoutDashboard className="h-4 w-4" />
                  Dashboard
                </Link>
                <Link to="/exams" className={navLinkClass('/exams')}>
                  <ClipboardList className="h-4 w-4" />
                  Exam Formats
                </Link>
                <Link to="/coding" className={navLinkClass('/coding')}>
                  <Code2 className="h-4 w-4" />
                  Coding Lab
                </Link>
                <Link to="/analytics" className={navLinkClass('/analytics')}>
                  <BarChart3 className="h-4 w-4" />
                  Analytics
                </Link>
                {user?.role === 'ROLE_ADMIN' && (
                  <>
                    <Link to="/admin" className={navLinkClass('/admin')}>
                      <Shield className="h-4 w-4" />
                      Admin
                    </Link>
                    <Link to="/admin/questions" className={navLinkClass('/admin/questions')}>
                      <Database className="h-4 w-4" />
                      Question Bank
                    </Link>
                    <Link to="/admin/ai" className={navLinkClass('/admin/ai')}>
                      <BrainCircuit className="h-4 w-4" />
                      AI Engine
                    </Link>
                  </>
                )}
              </nav>
            )}
          </div>

          <div className="flex items-center gap-2.5">
            <button
              type="button"
              onClick={toggleTheme}
              title={isDark ? 'Switch to Bright Mode' : 'Switch to Dark Mode'}
              aria-label={isDark ? 'Switch to Bright Mode' : 'Switch to Dark Mode'}
              className="inline-flex items-center gap-1.5 rounded-lg border border-borderSubtle bg-elevated px-2.5 py-1.5 text-xs font-medium text-ink transition hover:border-indigo-500/50 hover:bg-indigo-500/10"
            >
              {isDark ? (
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

            {isAuthenticated && user ? (
              <>
                <div className="hidden text-right sm:block">
                  <p className="text-xs font-semibold text-slate-200">{user.fullName}</p>
                  <p className="font-mono text-[11px] text-slate-400">{user.email}</p>
                </div>
                <button
                  type="button"
                  onClick={handleOpenProfile}
                  className="inline-flex items-center gap-1.5 rounded-lg border border-indigo-500/35 bg-indigo-500/15 px-3 py-1.5 text-xs font-semibold text-indigo-200 transition hover:border-indigo-400 hover:bg-indigo-500/25 hover:text-white"
                >
                  <User className="h-3.5 w-3.5" />
                  Profile
                </button>
                <button
                  type="button"
                  onClick={handleLogout}
                  className="btn-secondary px-3 py-1.5 text-xs"
                >
                  <LogOut className="h-3.5 w-3.5" />
                  Sign out
                </button>
              </>
            ) : (
              <>
                <Link to="/login" className="btn-secondary px-3.5 py-1.5 text-xs sm:text-sm">
                  Sign in
                </Link>
                <Link to="/register" className="btn-primary px-3.5 py-1.5 text-xs sm:text-sm">
                  Create Account
                </Link>
              </>
            )}
          </div>
        </div>
      </header>

      {/* Candidate Profile Popup Modal */}
      {showProfileModal && isAuthenticated && user && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4 backdrop-blur-sm"
          onClick={() => setShowProfileModal(false)}
        >
          <div
            className="card-panel w-full max-w-xl p-6"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="mb-5 flex items-center justify-between border-b border-borderSubtle pb-3">
              <div className="flex items-center gap-2.5">
                <div className="flex h-9 w-9 items-center justify-center rounded-lg border border-indigo-500/40 bg-indigo-500/15 text-indigo-300">
                  <User className="h-4 w-4" />
                </div>
                <div>
                  <h2 className="text-base font-bold text-white">Candidate Profile</h2>
                  <p className="font-mono text-[11px] text-slate-400">{user.email}</p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setShowProfileModal(false)}
                className="rounded-lg p-1 text-slate-400 hover:bg-elevated hover:text-white"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            {saveFeedback && (
              <div
                className={`mb-4 flex items-center gap-2 rounded-lg border p-3 text-xs ${
                  saveFeedback.type === 'ok'
                    ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-200'
                    : 'border-rose-500/40 bg-rose-500/10 text-rose-200'
                }`}
              >
                <CheckCircle2 className="h-4 w-4 shrink-0" />
                <span>{saveFeedback.text}</span>
              </div>
            )}

            <form onSubmit={handleProfileSave} className="grid gap-4 sm:grid-cols-2">
              <div>
                <label className="mb-1.5 block text-xs font-medium text-slate-300">Full Name</label>
                <input
                  type="text"
                  required
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                  className="input-field"
                />
              </div>

              <div>
                <label className="mb-1.5 block text-xs font-medium text-slate-300">
                  Target Track
                </label>
                <input
                  type="text"
                  value={targetRole}
                  onChange={(e) => setTargetRole(e.target.value)}
                  className="input-field"
                />
              </div>

              <div>
                <label className="mb-1.5 block text-xs font-medium text-slate-300">
                  College / University
                </label>
                <input
                  type="text"
                  value={college}
                  onChange={(e) => setCollege(e.target.value)}
                  placeholder="Enter your college"
                  className="input-field"
                />
              </div>

              <div>
                <label className="mb-1.5 block text-xs font-medium text-slate-300">
                  Graduation Year
                </label>
                <input
                  type="number"
                  min={2000}
                  max={2035}
                  value={graduationYear}
                  onChange={(e) => setGraduationYear(e.target.value)}
                  className="input-field"
                />
              </div>

              <div className="sm:col-span-2">
                <label className="mb-1.5 block text-xs font-medium text-slate-300">
                  Preferred Coding Language
                </label>
                <select
                  value={preferredLanguage}
                  onChange={(e) => setPreferredLanguage(e.target.value)}
                  className="input-field"
                >
                  <option value="JAVA_21">Java 21</option>
                  <option value="JAVA_17">Java 17</option>
                  <option value="PYTHON_3">Python 3</option>
                  <option value="CPP">C++</option>
                </select>
              </div>

              <div className="flex justify-end gap-2.5 border-t border-borderSubtle pt-4 sm:col-span-2">
                <button
                  type="button"
                  onClick={() => setShowProfileModal(false)}
                  className="btn-secondary text-xs"
                >
                  Close
                </button>
                <button type="submit" disabled={saving} className="btn-primary text-xs">
                  <Save className="h-4 w-4" />
                  {saving ? 'Saving...' : 'Save Profile'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </>
  );
};
