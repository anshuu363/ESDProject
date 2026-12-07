import { Navigate, Route, Routes } from 'react-router-dom';
import Layout from './components/Layout.jsx';
import ProtectedRoute from './components/ProtectedRoute.jsx';
import LoginPage from './pages/LoginPage.jsx';
import SearchGraduatesPage from './pages/SearchGraduatesPage.jsx';
import RegisterAlumniPage from './pages/RegisterAlumniPage.jsx';
import AlumniProfilePage from './pages/AlumniProfilePage.jsx';
import AdminAlumniListPage from './pages/AdminAlumniListPage.jsx';
import NotFoundPage from './pages/NotFoundPage.jsx';

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route element={<ProtectedRoute><Layout /></ProtectedRoute>}>
        <Route path="/" element={<SearchGraduatesPage />} />
        <Route path="/register/:studentId" element={<RegisterAlumniPage />} />
        <Route path="/me" element={<AlumniProfilePage mine />} />
        <Route path="/alumni/:id" element={<AlumniProfilePage />} />
        <Route path="/admin/alumni" element={<ProtectedRoute adminOnly><AdminAlumniListPage /></ProtectedRoute>} />
      </Route>
      <Route path="/home" element={<Navigate to="/" replace />} />
      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  );
}
