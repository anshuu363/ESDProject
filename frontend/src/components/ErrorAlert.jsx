/** Shows the backend error message and any field-wise validation errors. */
export default function ErrorAlert({ error }) {
  if (!error) return null;
  const fields = Object.entries(error.fieldErrors || {});
  return (
    <div className="alert alert-error" role="alert">
      <strong>{error.status ? `Error ${error.status}: ` : ''}</strong>{error.message}
      {fields.length > 0 && (
        <ul>
          {fields.map(([field, msg]) => <li key={field}><code>{field}</code>: {msg}</li>)}
        </ul>
      )}
    </div>
  );
}
