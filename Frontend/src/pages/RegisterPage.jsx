import { useState } from 'react';
import { Link, Navigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext.jsx';
import AuthLayout from '../components/AuthLayout.jsx';
import { LockIcon, MailIcon, PhoneIcon } from '../components/icons.jsx';
import TextField from '../components/TextField.jsx';

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const PHONE_PATTERN = /^\+?[0-9]{10,15}$/;
const MAX_PASSWORD_BYTES = 72;

function passwordStrength(password) {
  if (!password) {
    return { level: 0, label: '' };
  }
  if (password.length < 8) {
    return { level: 1, label: 'Too short' };
  }
  let level = 2;
  if (password.length >= 12) {
    level += 1;
  }
  if (/[a-z]/.test(password) && /[A-Z]/.test(password) && /\d/.test(password)) {
    level += 1;
  }
  level = Math.min(level, 4);
  return { level, label: ['', 'Too short', 'Fair', 'Good', 'Strong'][level] };
}

function validate({ email, phone, password, confirm }) {
  const errors = {};
  if (!email && !phone) {
    errors.contact = 'Enter an email address, a phone number, or both.';
  }
  if (email && !EMAIL_PATTERN.test(email)) {
    errors.email = 'Enter a valid email address.';
  }
  if (phone && !PHONE_PATTERN.test(phone)) {
    errors.phone = 'Use 10-15 digits, optionally starting with +.';
  }
  if (password.length < 8) {
    errors.password = 'Password must be at least 8 characters.';
  } else if (new TextEncoder().encode(password).length > MAX_PASSWORD_BYTES) {
    errors.password = 'Password is too long (72 bytes at most; non-English characters take more than one).';
  }
  if (confirm !== password) {
    errors.confirm = 'Passwords do not match.';
  }
  return errors;
}

export default function RegisterPage() {
  const { isAuthenticated, register } = useAuth();

  const [email, setEmail] = useState('');
  const [phone, setPhone] = useState('');
  const [password, setPassword] = useState('');
  const [confirm, setConfirm] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  if (isAuthenticated) {
    return <Navigate to="/contacts" replace />;
  }

  const strength = passwordStrength(password);

  async function handleSubmit(event) {
    event.preventDefault();
    setError('');

    const cleaned = {
      email: email.trim(),
      phone: phone.replace(/[\s-]/g, ''),
      password,
      confirm,
    };

    const errors = validate(cleaned);
    const { contact, ...fieldOnly } = errors;
    setFieldErrors(fieldOnly);
    if (Object.keys(errors).length > 0) {
      setError(contact || '');
      return;
    }

    setSubmitting(true);
    try {
      await register({
        email: cleaned.email || null,
        phone: cleaned.phone || null,
        password: cleaned.password,
      });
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
      title="Create your account"
      subtitle="It only takes a minute to get started."
      footer={
        <>
          Already have an account? <Link to="/login">Sign in</Link>
        </>
      }
    >
      <form className="auth-form" onSubmit={handleSubmit} noValidate>
        {error && (
          <div className="alert" role="alert">
            {error}
          </div>
        )}

        <div className="note">Sign up with an email address, a phone number, or both.</div>

        <TextField
          label="Email address"
          name="email"
          type="email"
          icon={<MailIcon size={18} />}
          value={email}
          onChange={(event) => setEmail(event.target.value)}
          error={fieldErrors.email}
          autoComplete="email"
          placeholder="you@example.com"
          autoFocus
        />

        <TextField
          label="Phone number"
          name="phone"
          type="tel"
          icon={<PhoneIcon size={18} />}
          value={phone}
          onChange={(event) => setPhone(event.target.value)}
          error={fieldErrors.phone}
          autoComplete="tel"
          placeholder="+923001234567"
        />

        <div>
          <TextField
            label="Password"
            name="password"
            type="password"
            icon={<LockIcon size={18} />}
            value={password}
            onChange={(event) => setPassword(event.target.value)}
            error={fieldErrors.password}
            autoComplete="new-password"
            placeholder="At least 8 characters"
          />
          {password && (
            <>
              <div className="strength" data-level={strength.level} aria-hidden="true">
                <span />
                <span />
                <span />
                <span />
              </div>
              <p className="strength-label" aria-live="polite">
                Password strength: {strength.label}
              </p>
            </>
          )}
        </div>

        <TextField
          label="Confirm password"
          name="confirm"
          type="password"
          icon={<LockIcon size={18} />}
          value={confirm}
          onChange={(event) => setConfirm(event.target.value)}
          error={fieldErrors.confirm}
          autoComplete="new-password"
          placeholder="Repeat your password"
        />

        <button type="submit" className="btn btn-primary" disabled={submitting}>
          {submitting && <span className="spinner" aria-hidden="true" />}
          {submitting ? 'Creating account...' : 'Create account'}
        </button>
      </form>
    </AuthLayout>
  );
}