import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { ThemeProvider } from './context/ThemeContext';
import { ProtectedRoute } from './components/ProtectedRoute';
import { AdminRoute } from './components/AdminRoute';
import { LandingPage } from './pages/LandingPage';
import { LoginPage } from './pages/LoginPage';
import { RegisterPage } from './pages/RegisterPage';
import { DashboardPage } from './pages/DashboardPage';
import { ExamSelectionPage } from './pages/ExamSelectionPage';
import { ExamBlueprintPage } from './pages/ExamBlueprintPage';
import { ExamRunnerPage } from './pages/ExamRunnerPage';
import { ExamResultsPage } from './pages/ExamResultsPage';
import { CodingWorkspacePage } from './pages/CodingWorkspacePage';
import { CodingSolvePage } from './pages/CodingSolvePage';
import { AnalyticsPage } from './pages/AnalyticsPage';
import { AdminDashboardPage } from './pages/AdminDashboardPage';
import { AdminQuestionBankPage } from './pages/AdminQuestionBankPage';
import { AiStudioPage } from './pages/AiStudioPage';

export const App: React.FC = () => {
  return (
    <ThemeProvider>
      <AuthProvider>
        <BrowserRouter>
        <Routes>
          <Route path="/" element={<LandingPage />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
          <Route
            path="/dashboard"
            element={
              <ProtectedRoute>
                <DashboardPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/exams"
            element={
              <ProtectedRoute>
                <ExamSelectionPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/exams/attempt/:attemptId"
            element={
              <ProtectedRoute>
                <ExamBlueprintPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/exams/attempt/:attemptId/run"
            element={
              <ProtectedRoute>
                <ExamRunnerPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/exams/attempt/:attemptId/results"
            element={
              <ProtectedRoute>
                <ExamResultsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/coding"
            element={
              <ProtectedRoute>
                <CodingWorkspacePage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/coding/:problemId"
            element={
              <ProtectedRoute>
                <CodingSolvePage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/analytics"
            element={
              <ProtectedRoute>
                <AnalyticsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin"
            element={
              <AdminRoute>
                <AdminDashboardPage />
              </AdminRoute>
            }
          />
          <Route
            path="/admin/questions"
            element={
              <AdminRoute>
                <AdminQuestionBankPage />
              </AdminRoute>
            }
          />
          <Route
            path="/admin/ai"
            element={
              <AdminRoute>
                <AiStudioPage />
              </AdminRoute>
            }
          />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
        </BrowserRouter>
      </AuthProvider>
    </ThemeProvider>
  );
};

export default App;
