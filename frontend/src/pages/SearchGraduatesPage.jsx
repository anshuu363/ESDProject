import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { api, toApiError } from '../api/client';
import ErrorAlert from '../components/ErrorAlert.jsx';
import { useAuth } from '../context/AuthContext.jsx';

const CURRENT_YEAR = new Date().getFullYear();
const YEARS = Array.from({ length: CURRENT_YEAR - 1999 }, (_, i) => CURRENT_YEAR - i);

/** Step 1 of 8.2 – search the graduate by graduation year + name. */
export default function SearchGraduatesPage() {
  const { user, isAdmin } = useAuth();
  const navigate = useNavigate();
  const [year, setYear] = useState('');
  const [name, setName] = useState('');
  const [results, setResults] = useState(null);
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  const search = async (e) => {
    e.preventDefault();
    setError(null);
    if (!year) return setError({ message: 'Please select the graduation year' });
    if (name.trim().length < 2) return setError({ message: 'Please enter at least 2 characters of the name' });
    setBusy(true);
    try {
      setResults(await api.searchGraduates(year, name.trim()));
    } catch (err) {
      setResults(null);
      setError(toApiError(err));
    } finally {
      setBusy(false);
    }
  };

  const canRegister = (s) => !s.alreadyRegistered && (isAdmin || s.email?.toLowerCase() === user.email.toLowerCase());

  return (
    <>
      <div className="card">
        <h2>Step 1 · Find the graduate</h2>
        <p className="muted">Search by graduation year and name (first, last or full name).
          {!isAdmin && ' As a normal user you can register only your own record.'}</p>
        <form className="row" onSubmit={search}>
          <label>Graduation year
            <select value={year} onChange={(e) => setYear(e.target.value)}>
              <option value="">-- select --</option>
              {YEARS.map((y) => <option key={y} value={y}>{y}</option>)}
            </select>
          </label>
          <label className="grow">Name
            <input value={name} onChange={(e) => setName(e.target.value)} placeholder="e.g. Rahul" maxLength={100} />
          </label>
          <button className="btn" disabled={busy}>{busy ? 'Searching…' : 'Search'}</button>
        </form>
        <ErrorAlert error={error} />
      </div>

      {results && (
        <div className="card">
          <h3>{results.length} graduate(s) found</h3>
          {results.length === 0 ? (
            <p className="muted">No graduated student matches “{name}” in {year}. Check the spelling or the year.</p>
          ) : (
            <table>
              <thead>
                <tr><th>Roll no.</th><th>Name</th><th>Domain</th><th>Specialisation</th><th>Year</th><th>Status</th><th></th></tr>
              </thead>
              <tbody>
                {results.map((s) => (
                  <tr key={s.studentId}>
                    <td>{s.rollNumber}</td>
                    <td>{s.firstName} {s.lastName}</td>
                    <td>{s.domain || '—'}</td>
                    <td>{s.specialisation || '—'}</td>
                    <td>{s.graduationYear}</td>
                    <td>{s.alreadyRegistered
                      ? <span className="badge badge-done">Registered</span>
                      : <span className="badge">Not registered</span>}</td>
                    <td>
                      {canRegister(s) ? (
                        <button className="btn btn-small" onClick={() => navigate(`/register/${s.studentId}`)}>Register</button>
                      ) : !s.alreadyRegistered && <span className="hint">Not your record</span>}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      )}
    </>
  );
}
