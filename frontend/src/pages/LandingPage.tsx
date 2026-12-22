import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { motion } from 'framer-motion';
import {
  ArrowRight,
  BrainCircuit,
  Code2,
  Database,
  ShieldCheck,
  Sparkles,
  Timer,
} from 'lucide-react';
import { Navbar } from '../components/Navbar';
import { healthService } from '../services/healthService';
import { HealthStatus } from '../types/auth';
import { useAuth } from '../context/AuthContext';

const highlights = [
  {
    icon: Timer,
    title: 'Configurable Exam Simulation',
    description:
      'Practice with Foundation (Numerical, Verbal, Reasoning) and Advanced tracks inspired by TCS NQT hiring patterns.',
  },
  {
    icon: BrainCircuit,
    title: 'Hybrid Question Architecture',
    description:
      'Combines a verified permanent question bank with modular AI generation slots ready for upcoming phases.',
  },
  {
    icon: Code2,
    title: 'Isolated Coding Sandbox Ready',
    description:
      'Structured for Java 21, Python 3, and C++ evaluation via Judge0 in a dedicated later phase.',
  },
  {
    icon: ShieldCheck,
    title: 'JWT Security & MySQL Persistence',
    description:
      'Stateless Spring Security authentication, BCrypt hashing, Flyway migrations, and server-side validation.',
  },
];

export const LandingPage: React.FC = () => {
  const { isAuthenticated } = useAuth();
  const [health, setHealth] = useState<HealthStatus | null>(null);
  const [healthError, setHealthError] = useState<boolean>(false);

  useEffect(() => {
    healthService
      .getHealth()
      .then((res) => {
        setHealth(res);
        setHealthError(false);
      })
      .catch(() => {
        setHealthError(true);
      });
  }, []);

  return (
    <div className="min-h-screen bg-canvas">
      <Navbar />

      <main className="mx-auto max-w-7xl px-4 py-14 sm:px-6 lg:px-8">
        <motion.section
          initial={{ opacity: 0, y: 12 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.35 }}
          className="relative overflow-hidden rounded-2xl border border-borderSubtle bg-gradient-to-br from-surface via-canvas to-elevated p-8 sm:p-12"
        >
          <div className="max-w-3xl">
            <div className="mb-5 inline-flex items-center gap-2 rounded-full border border-indigo-500/30 bg-indigo-500/10 px-3.5 py-1 text-xs font-medium text-indigo-300">
              <Sparkles className="h-3.5 w-3.5" />
              AI-Powered Assessment, Coding &amp; Placement Preparation
            </div>

            <h1 className="text-3xl font-extrabold tracking-tight text-white sm:text-5xl">
              Placement-Grade Preparation for{' '}
              <span className="bg-gradient-to-r from-indigo-300 to-indigo-400 bg-clip-text text-transparent">
                TCS NQT
              </span>
            </h1>

            <p className="mt-4 text-base leading-relaxed text-slate-300 sm:text-lg">
              Code_Here is a full-stack online assessment platform engineered with React, TypeScript,
              Spring Boot, and MySQL. Built as a configurable practice environment for Foundation,
              Advanced Quantitative, and Coding assessments.
            </p>

            <div className="mt-8 flex flex-wrap items-center gap-4">
              {isAuthenticated ? (
                <Link to="/dashboard" className="btn-primary px-6 py-3 text-sm">
                  Open Candidate Dashboard
                  <ArrowRight className="h-4 w-4" />
                </Link>
              ) : (
                <>
                  <Link to="/register" className="btn-primary px-6 py-3 text-sm">
                    Start Preparing
                    <ArrowRight className="h-4 w-4" />
                  </Link>
                  <Link to="/login" className="btn-secondary px-6 py-3 text-sm">
                    Candidate Sign In
                  </Link>
                </>
              )}
            </div>
          </div>

          <div className="mt-10 grid gap-3 border-t border-borderSubtle pt-6 sm:grid-cols-3">
            <div className="flex items-center gap-3 rounded-lg border border-borderSubtle bg-canvas/70 px-4 py-3">
              <Database className="h-4 w-4 text-cyan-400" />
              <div>
                <p className="text-[11px] uppercase tracking-wider text-slate-400">Backend & MySQL</p>
                <p className="text-xs font-semibold text-slate-200">
                  {health?.status && health?.database
                    ? `${health.status} · DB ${health.database}`
                    : healthError
                      ? 'Offline (Check backend connection)'
                      : 'Checking health...'}
                </p>
              </div>
            </div>

            <div className="flex items-center gap-3 rounded-lg border border-borderSubtle bg-canvas/70 px-4 py-3">
              <BrainCircuit className="h-4 w-4 text-indigo-400" />
              <div>
                <p className="text-[11px] uppercase tracking-wider text-slate-400">Gemini AI Engine</p>
                <p className="text-xs font-semibold text-slate-200">
                  {health?.integrations?.gemini?.enabled ? 'Active' : 'Ready (Configure Key)'}
                </p>
              </div>
            </div>

            <div className="flex items-center gap-3 rounded-lg border border-borderSubtle bg-canvas/70 px-4 py-3">
              <Code2 className="h-4 w-4 text-emerald-400" />
              <div>
                <p className="text-[11px] uppercase tracking-wider text-slate-400">Coding Sandbox</p>
                <p className="text-xs font-semibold text-slate-200">
                  {health?.integrations?.onlineCompiler?.enabled ||
                  health?.integrations?.judge0?.enabled
                    ? 'Active'
                    : 'Ready (Configure Key)'}
                </p>
              </div>
            </div>
          </div>
        </motion.section>

        <section className="mt-12 grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
          {highlights.map((item) => {
            const Icon = item.icon;
            return (
              <div key={item.title} className="card-panel p-6">
                <div className="mb-4 flex h-10 w-10 items-center justify-center rounded-lg border border-indigo-500/30 bg-indigo-500/10 text-indigo-400">
                  <Icon className="h-5 w-5" />
                </div>
                <h2 className="text-base font-semibold text-white">{item.title}</h2>
                <p className="mt-2 text-sm leading-relaxed text-slate-400">{item.description}</p>
              </div>
            );
          })}
        </section>

        <footer className="mt-14 border-t border-borderSubtle pt-6 text-xs text-slate-500">
          Practice formats are configurable preparation models inspired by common placement patterns
          and are not affiliated with or guaranteed to match official TCS hiring drives.
        </footer>
      </main>
    </div>
  );
};
