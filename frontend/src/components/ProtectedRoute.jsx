import { Navigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext.jsx';

/** Client-side guard (the backend enforces the same rules again). */
export default function ProtectedRoute({ children, adminOnly = false }) {
  const { user, loading, isAdmin } = useAuth();
  if (loading) return <div className="center muted">Loading…</div>;
  if (!user) return <Navigate to="/login" replace />;
  if (adminOnly && !isAdmin) {
    return (
      <div className="card">
        <h2>Access denied (403)</h2>
        <p>This page is only for Admin (Outreach department) users.</p>
      </div>
    );
  }
  return children;
}
