import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { apiRequest } from '../api/client.js';
import { useAuth } from '../auth/AuthContext.jsx';
import { LogoutIcon, UsersIcon } from './icons.jsx';

export default function AppHeader() {
  const { logout } = useAuth();
  const [user, setUser] = useState(null);
  const [profileError, setProfileError] = useState('');
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let ignore = false;
    apiRequest('/api/auth/me')
      .then((data) => {
        if (!ignore) {
          setUser(data);
          setProfileError('');
        }
      })
      .catch((err) => {
        // A 401 ends the session centrally; every other failure is shown with a retry option
        if (!ignore && err.status !== 401) {
          setProfileError(err.message);
        }
      });
    return () => {
      ignore = true;
    };
  }, [reloadKey]);

  const label = user ? user.email || user.phone || '' : '';
  const initial = label ? label[0].toUpperCase() : '?';

  return (
    <header className="app-header">
      <Link to="/contacts" className="logo logo-link">
        <span className="logo-mark logo-mark--solid">
          <UsersIcon size={22} />
        </span>
        <span>Contact Manager</span>
      </Link>

      <div className="header-user">
        {user && (
          <div className="user-chip">
            <span className="avatar">{initial}</span>
            <span className="user-chip-label">{label}</span>
          </div>
        )}
        {profileError && (
          <span className="header-error" role="alert">
            Profile unavailable
            <button type="button" className="link-button" onClick={() => setReloadKey((key) => key + 1)}>
              Retry
            </button>
          </span>
        )}
        <button type="button" className="btn btn-ghost" onClick={logout}>
          <LogoutIcon size={16} /> Sign out
        </button>
      </div>
    </header>
  );
}