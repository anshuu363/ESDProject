import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { api, toApiError } from '../api/client';
import ErrorAlert from '../components/ErrorAlert.jsx';

const today = () => new Date().toISOString().slice(0, 10);
const THIS_YEAR = new Date().getFullYear();
const emptyEducation = () => ({ degree: '', collegeName: '', joiningYear: '', passingYear: '', address: '' });
const emptyWork = () => ({ organisationId: '', position: '', joiningDate: '', leavingDate: '', current: false });

/** Same rules as the backend, checked early for a better user experience. */
function validate(form) {
  const errors = {};
  if (!/^\S+@\S+\.\S+$/.test(form.email.trim())) errors.email = 'Enter a valid email address';
  if (!/^\+?[0-9]{10,14}$/.test(form.contactNumber.trim())) errors.contactNumber = 'Contact number must have 10 to 14 digits (optional leading +)';
  form.educations.forEach((e, i) => {
    const p = `educations[${i}]`;
    if (!e.degree.trim()) errors[`${p}.degree`] = 'Degree is required';
    if (!e.collegeName.trim()) errors[`${p}.collegeName`] = 'College name is required';
    if (!e.joiningYear) errors[`${p}.joiningYear`] = 'Joining year is required';
    if (!e.passingYear) errors[`${p}.passingYear`] = 'Passing year is required';
    if (e.joiningYear && Number(e.joiningYear) > THIS_YEAR) errors[`${p}.joiningYear`] = 'Joining year cannot be in the future';
    if (e.joiningYear && e.passingYear && Number(e.joiningYear) > Number(e.passingYear))
      errors[`${p}.passingYear`] = 'Passing year must be on/after joining year';
  });
  form.organisations.forEach((o, i) => {
    const p = `organisations[${i}]`;
    if (!o.organisationId) errors[`${p}.organisationId`] = 'Select an organisation';
    if (!o.position.trim()) errors[`${p}.position`] = 'Position is required';
    if (!o.joiningDate) errors[`${p}.joiningDate`] = 'Joining date is required';
    else if (o.joiningDate > today()) errors[`${p}.joiningDate`] = 'Joining date cannot be in the future';
    if (!o.current) {
      if (!o.leavingDate) errors[`${p}.leavingDate`] = 'Leaving date is required (or tick "currently working")';
      else if (o.leavingDate > today()) errors[`${p}.leavingDate`] = 'Leaving date cannot be in the future';
      else if (o.joiningDate && o.leavingDate < o.joiningDate) errors[`${p}.leavingDate`] = 'Leaving date cannot be before joining date';
    }
  });
  return errors;
}

/** Step 2 of 8.2 – contact info, further education and organisations (drop-down). */
export default function RegisterAlumniPage() {
  const { studentId } = useParams();
  const navigate = useNavigate();
  const [student, setStudent] = useState(null);
  const [organisations, setOrganisations] = useState([]);
  const [form, setForm] = useState({ email: '', contactNumber: '', educations: [], organisations: [] });
  const [errors, setErrors] = useState({});
  const [apiError, setApiError] = useState(null);
  const [loadError, setLoadError] = useState(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    Promise.all([api.getStudent(studentId), api.getOrganisations()])
      .then(([s, orgs]) => {
        setStudent(s);
        setOrganisations(orgs);
        setForm((f) => ({ ...f, email: s.email || '' }));
      })
      .catch((err) => setLoadError(toApiError(err)));
  }, [studentId]);

  const set = (field, value) => setForm((f) => ({ ...f, [field]: value }));
  const setRow = (list, index, field, value) =>
    setForm((f) => ({ ...f, [list]: f[list].map((r, i) => (i === index ? { ...r, [field]: value } : r)) }));
  const addRow = (list, factory) => setForm((f) => ({ ...f, [list]: [...f[list], factory()] }));
  const removeRow = (list, index) => setForm((f) => ({ ...f, [list]: f[list].filter((_, i) => i !== index) }));

  const submit = async (e) => {
    e.preventDefault();
    setApiError(null);
    const v = validate(form);
    setErrors(v);
    if (Object.keys(v).length) return;

    const payload = {
      studentId: Number(studentId),
      email: form.email.trim(),
      contactNumber: form.contactNumber.trim(),
      educations: form.educations.map((ed) => ({
        degree: ed.degree.trim(), collegeName: ed.collegeName.trim(),
        joiningYear: Number(ed.joiningYear), passingYear: Number(ed.passingYear),
        address: ed.address.trim() || null,
      })),
      organisations: form.organisations.map((o) => ({
        organisationId: Number(o.organisationId), position: o.position.trim(),
        joiningDate: o.joiningDate, leavingDate: o.current ? null : o.leavingDate,
      })),
    };
    setSaving(true);
    try {
      const saved = await api.registerAlumni(payload);
      navigate(`/alumni/${saved.id}`, { state: { justRegistered: true } });
    } catch (err) {
      const apiErr = toApiError(err);
      setApiError(apiErr);
      setErrors(apiErr.fieldErrors || {});
      window.scrollTo({ top: 0, behavior: 'smooth' });
    } finally {
      setSaving(false);
    }
  };

  if (loadError) return <div className="card"><ErrorAlert error={loadError} /><Link to="/">← Back to search</Link></div>;
  if (!student) return <div className="center muted">Loading…</div>;
  if (student.alreadyRegistered) {
    return (
      <div className="card">
        <div className="alert alert-info">{student.firstName} {student.lastName} ({student.rollNumber}) is already registered as alumni.</div>
        <Link to="/">← Back to search</Link>
      </div>
    );
  }

  const err = (key) => errors[key] && <span className="field-error">{errors[key]}</span>;

  return (
    <form onSubmit={submit} noValidate>
      <ErrorAlert error={apiError} />

      <div className="card">
        <h2>Step 2 · Register {student.firstName} {student.lastName} as alumni</h2>
        <div className="summary">
          <div><span>Roll number</span>{student.rollNumber}</div>
          <div><span>Domain</span>{student.domain || '—'}</div>
          <div><span>Specialisation</span>{student.specialisation || '—'}</div>
          <div><span>Graduation year</span>{student.graduationYear}</div>
        </div>
      </div>

      <div className="card">
        <h3>Contact information</h3>
        <div className="grid2">
          <label>Email *
            <input type="email" value={form.email} onChange={(e) => set('email', e.target.value)} maxLength={100} />
            {err('email')}
          </label>
          <label>Contact number *
            <input value={form.contactNumber} onChange={(e) => set('contactNumber', e.target.value)} placeholder="9876543210" maxLength={15} />
            {err('contactNumber')}
          </label>
        </div>
      </div>

      <div className="card">
        <div className="section-head">
          <h3>Further educational qualifications</h3>
          <button type="button" className="btn btn-small btn-ghost" onClick={() => addRow('educations', emptyEducation)}>+ Add education</button>
        </div>
        {form.educations.length === 0 && <p className="muted">None added (optional).</p>}
        {form.educations.map((ed, i) => (
          <div className="subcard" key={i}>
            <div className="grid3">
              <label>Degree *<input value={ed.degree} onChange={(e) => setRow('educations', i, 'degree', e.target.value)} placeholder="MBA / MS / PhD" />{err(`educations[${i}].degree`)}</label>
              <label>College name *<input value={ed.collegeName} onChange={(e) => setRow('educations', i, 'collegeName', e.target.value)} />{err(`educations[${i}].collegeName`)}</label>
              <label>Address<input value={ed.address} onChange={(e) => setRow('educations', i, 'address', e.target.value)} />{err(`educations[${i}].address`)}</label>
              <label>Joining year *<input type="number" value={ed.joiningYear} onChange={(e) => setRow('educations', i, 'joiningYear', e.target.value)} min="1950" max={THIS_YEAR} />{err(`educations[${i}].joiningYear`)}</label>
              <label>Passing year *<input type="number" value={ed.passingYear} onChange={(e) => setRow('educations', i, 'passingYear', e.target.value)} min="1950" />{err(`educations[${i}].passingYear`)}</label>
              <div className="row-end"><button type="button" className="btn btn-small btn-danger" onClick={() => removeRow('educations', i)}>Remove</button></div>
            </div>
          </div>
        ))}
      </div>

      <div className="card">
        <div className="section-head">
          <h3>Organisations worked / working for</h3>
          <button type="button" className="btn btn-small btn-ghost" onClick={() => addRow('organisations', emptyWork)}>+ Add organisation</button>
        </div>
        {form.organisations.length === 0 && <p className="muted">None added (optional).</p>}
        {form.organisations.map((o, i) => (
          <div className="subcard" key={i}>
            <div className="grid3">
              <label>Organisation *
                <select value={o.organisationId} onChange={(e) => setRow('organisations', i, 'organisationId', e.target.value)}>
                  <option value="">-- select organisation --</option>
                  {organisations.map((org) => <option key={org.id} value={org.id}>{org.name}</option>)}
                </select>
                {err(`organisations[${i}].organisationId`)}
              </label>
              <label>Position *<input value={o.position} onChange={(e) => setRow('organisations', i, 'position', e.target.value)} placeholder="Software Engineer" />{err(`organisations[${i}].position`)}</label>
              <label className="checkbox">
                <input type="checkbox" checked={o.current} onChange={(e) => setRow('organisations', i, 'current', e.target.checked)} />
                Currently working here
              </label>
              <label>Joining date *<input type="date" value={o.joiningDate} max={today()} onChange={(e) => setRow('organisations', i, 'joiningDate', e.target.value)} />{err(`organisations[${i}].joiningDate`)}</label>
              {!o.current && (
                <label>Leaving date *<input type="date" value={o.leavingDate} max={today()} onChange={(e) => setRow('organisations', i, 'leavingDate', e.target.value)} />{err(`organisations[${i}].leavingDate`)}</label>
              )}
              <div className="row-end"><button type="button" className="btn btn-small btn-danger" onClick={() => removeRow('organisations', i)}>Remove</button></div>
            </div>
          </div>
        ))}
      </div>

      <div className="actions">
        <Link to="/" className="btn btn-ghost">Cancel</Link>
        <button className="btn" disabled={saving}>{saving ? 'Registering…' : 'Register as alumni'}</button>
      </div>
    </form>
  );
}
