import { useEffect, useState } from 'react';
import { Link, useLocation, useParams } from 'react-router-dom';
import { api, toApiError } from '../api/client';
import ErrorAlert from '../components/ErrorAlert.jsx';

/** Shows a registered alumni profile (own profile at /me, or /alumni/:id). */
export default function AlumniProfilePage({ mine = false }) {
  const { id } = useParams();
  const location = useLocation();
  const [profile, setProfile] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    setProfile(null);
    setError(null);
    (mine ? api.myProfile() : api.getAlumni(id))
      .then(setProfile)
      .catch((err) => setError(toApiError(err)));
  }, [mine, id]);

  if (error) {
    return (
      <div className="card">
        <ErrorAlert error={error} />
        <Link to="/">Go to alumni registration →</Link>
      </div>
    );
  }
  if (!profile) return <div className="center muted">Loading…</div>;
  const s = profile.student;

  return (
    <>
      {location.state?.justRegistered && <div className="alert alert-success">Alumni registered successfully.</div>}
      <div className="card">
        <h2>{s.firstName} {s.lastName}</h2>
        <div className="summary">
          <div><span>Alumni id</span>{profile.id}</div>
          <div><span>Roll number</span>{s.rollNumber}</div>
          <div><span>Domain</span>{s.domain || '—'}</div>
          <div><span>Specialisation</span>{s.specialisation || '—'}</div>
          <div><span>Graduation year</span>{s.graduationYear}</div>
          <div><span>Email</span>{profile.email}</div>
          <div><span>Contact</span>{profile.contactNumber}</div>
        </div>
      </div>

      <div className="card">
        <h3>Further education</h3>
        {profile.educations.length === 0 ? <p className="muted">No entries.</p> : (
          <table>
            <thead><tr><th>Degree</th><th>College</th><th>Joining</th><th>Passing</th><th>Address</th></tr></thead>
            <tbody>{profile.educations.map((e) => (
              <tr key={e.id}><td>{e.degree}</td><td>{e.collegeName}</td><td>{e.joiningYear}</td><td>{e.passingYear}</td><td>{e.address || '—'}</td></tr>
            ))}</tbody>
          </table>
        )}
      </div>

      <div className="card">
        <h3>Organisations</h3>
        {profile.organisations.length === 0 ? <p className="muted">No entries.</p> : (
          <table>
            <thead><tr><th>Organisation</th><th>Position</th><th>Joining date</th><th>Leaving date</th></tr></thead>
            <tbody>{profile.organisations.map((o) => (
              <tr key={o.id}><td>{o.organisationName}</td><td>{o.position}</td><td>{o.joiningDate}</td>
                <td>{o.currentlyWorking ? <span className="badge badge-done">Currently working</span> : o.leavingDate}</td></tr>
            ))}</tbody>
          </table>
        )}
      </div>
    </>
  );
}
