import React from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { Terminal, LogOut, LayoutDashboard, ClipboardList, Database, Code2, BrainCircuit, BarChart3, Shield } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { appConfig } from '../config/appConfig';

export const Navbar: React.FC = () => {
  const { user, isAuthenticated, logout } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();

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
    <header className="sticky top-0 z-30 border-b border-borderSubtle bg-canvas/85 backdrop-blur-md">
      <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6 lg:px-8">
        <div className="flex items-center gap-8">
          <Link to={isAuthenticated ? '/dashboard' : '/'} className="flex items-center gap-2.5">
            <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-indigo-600/20 border border-indigo-500/40 text-indigo-400">
              <Terminal className="h-5 w-5" />
            </div>
            <div>
              <span className="text-base font-bold tracking-tight text-slate-100">
                {appConfig.appName}
              </span>
              <span className="ml-2 hidden rounded border border-borderSubtle bg-surface px-1.5 py-0.5 font-mono text-[10px] uppercase tracking-wider text-slate-400 sm:inline-block">
                Phase 1
              </span>
            </div>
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

        <div className="flex items-center gap-3">
          {isAuthenticated && user ? (
            <>
              <div className="hidden text-right sm:block">
                <p className="text-xs font-semibold text-slate-200">{user.fullName}</p>
                <p className="font-mono text-[11px] text-slate-400">{user.email}</p>
              </div>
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
  );
};
