import { useState } from 'react';
import { Link, Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext.jsx';
import AuthLayout from '../components/AuthLayout.jsx';
import { LockIcon, UserIcon } from '../components/icons.jsx';
import TextField from '../components/TextField.jsx';

/** Emails are sent as typed; phone numbers lose spaces and hyphens, exactly as in registration. */
function normalizeIdentifier(value) {
  const trimmed = value.trim();
  return trimmed.includes('@') ? trimmed : trimmed.replace(/[\s-]/g, '');
}

export default function LoginPage() {
  const { isAuthenticated, login } = useAuth();
  const location = useLocation();
  const from = location.state?.from;
  const redirectTo = from ? `${from.pathname}${from.search || ''}${from.hash || ''}` : '/contacts';

  const [identifier, setIdentifier] = useState('');
  const [password, setPassword] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  if (isAuthenticated) {
    return <Navigate to={redirectTo} replace />;
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setError('');

    const errors = {};
    if (!identifier.trim()) {
      errors.identifier = 'Enter your email address or phone number.';
    }
    if (!password) {
      errors.password = 'Enter your password.';
    }
    setFieldErrors(errors);
    if (Object.keys(errors).length > 0) {
      return;
    }

    setSubmitting(true);
    try {
      await login(normalizeIdentifier(identifier), password);
      // On success the page redirects automatically
    } catch (err) {
      const serverFieldErrors = err.fieldErrors || {};
      setFieldErrors(serverFieldErrors);
      setError(Object.keys(serverFieldErrors).length > 0 ? '' : err.message);
      setSubmitting(false);
    }
  }

  return (
    <AuthLayout
      title="Welcome back"
      subtitle="Sign in to see your contacts."
      footer={
        <>
          New here? <Link to="/register">Create an account</Link>
        </>
      }
    >
      <form className="auth-form" onSubmit={handleSubmit} noValidate>
        {error && (
          <div className="alert" role="alert">
            {error}
          </div>
        )}

        <TextField
          label="Email or phone number"
          name="identifier"
          icon={<UserIcon size={18} />}
          value={identifier}
          onChange={(event) => setIdentifier(event.target.value)}
          error={fieldErrors.identifier}
          autoComplete="username"
          placeholder="you@example.com"
          autoFocus
        />

        <TextField
          label="Password"
          name="password"
          type="password"
          icon={<LockIcon size={18} />}
          value={password}
          onChange={(event) => setPassword(event.target.value)}
          error={fieldErrors.password}
          autoComplete="current-password"
          placeholder="Your password"
        />

        <button type="submit" className="btn btn-primary" disabled={submitting}>
          {submitting && <span className="spinner" aria-hidden="true" />}
          {submitting ? 'Signing in...' : 'Sign in'}
        </button>
      </form>
    </AuthLayout>
  );
}