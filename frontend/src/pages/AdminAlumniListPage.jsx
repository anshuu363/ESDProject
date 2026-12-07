import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, toApiError } from '../api/client';
import ErrorAlert from '../components/ErrorAlert.jsx';

/** ADMIN only – every registered alumni, with delete for wrong registrations. */
export default function AdminAlumniListPage() {
  const [rows, setRows] = useState(null);
  const [error, setError] = useState(null);
  const [filter, setFilter] = useState('');

  const load = () => api.adminListAlumni().then(setRows).catch((e) => setError(toApiError(e)));
  useEffect(() => { load(); }, []);

  const remove = async (a) => {
    if (!window.confirm(`Delete alumni registration of ${a.name} (${a.rollNumber})?`)) return;
    setError(null);
    try {
      await api.adminDeleteAlumni(a.id);
      await load();
    } catch (e) {
      setError(toApiError(e));
    }
  };

  const q = filter.trim().toLowerCase();
  const visible = (rows || []).filter((a) =>
    !q || [a.name, a.rollNumber, a.domain, a.email, String(a.graduationYear)].some((v) => v?.toLowerCase().includes(q)));

  return (
    <div className="card">
      <div className="section-head">
        <h2>All registered alumni</h2>
        <input className="filter" placeholder="Filter by name, roll no, year…" value={filter} onChange={(e) => setFilter(e.target.value)} />
      </div>
      <ErrorAlert error={error} />
      {!rows ? <p className="muted">Loading…</p> : visible.length === 0 ? <p className="muted">No alumni found.</p> : (
        <table>
          <thead><tr><th>Roll no.</th><th>Name</th><th>Year</th><th>Domain</th><th>Email</th><th>Contact</th><th></th></tr></thead>
          <tbody>{visible.map((a) => (
            <tr key={a.id}>
              <td>{a.rollNumber}</td><td>{a.name}</td><td>{a.graduationYear}</td><td>{a.domain || '—'}</td>
              <td>{a.email}</td><td>{a.contactNumber}</td>
              <td className="nowrap">
                <Link className="btn btn-small btn-ghost" to={`/alumni/${a.id}`}>View</Link>{' '}
                <button className="btn btn-small btn-danger" onClick={() => remove(a)}>Delete</button>
              </td>
            </tr>
          ))}</tbody>
        </table>
      )}
    </div>
  );
}
