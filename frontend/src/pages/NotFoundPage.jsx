import { Link } from 'react-router-dom';

export default function NotFoundPage() {
  return (
    <div className="container">
      <div className="card">
        <h2>Page not found (404)</h2>
        <Link to="/">Go home</Link>
      </div>
    </div>
  );
}
