import { NavLink, Outlet } from 'react-router-dom';
import { useAuth } from '../context/AuthContext.jsx';

export default function Layout() {
  const { user, isAdmin, logout } = useAuth();
  return (
    <>
      <header className="topbar">
        <div className="brand">Academic ERP · Alumni Registration</div>
        <nav>
          <NavLink to="/" end>Register Alumni</NavLink>
          <NavLink to="/me">My Alumni Profile</NavLink>
          {isAdmin && <NavLink to="/admin/alumni">All Alumni</NavLink>}
        </nav>
        <div className="user">
          {user.picture && <img src={user.picture} alt="" referrerPolicy="no-referrer" />}
          <span>{user.name}</span>
          <span className={`badge ${isAdmin ? 'badge-admin' : 'badge-user'}`}>{user.role}</span>
          <button className="btn btn-ghost" onClick={logout}>Logout</button>
        </div>
      </header>
      <main className="container">
        <Outlet />
      </main>
    </>
  );
}
