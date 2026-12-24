import { useEffect, useState } from 'react';
import { apiRequest } from '../api/client.js';
import { useAuth } from '../auth/AuthContext.jsx';
import { LogoutIcon, UsersIcon } from '../components/icons.jsx';

export default function ContactsPage() {
  const { logout } = useAuth();
  const [user, setUser] = useState(null);

  useEffect(() => {
    let ignore = false;
    apiRequest('/api/auth/me')
      .then((data) => {
        if (!ignore) {
          setUser(data);
        }
      })
      .catch(() => {
        // An expired token is handled centrally and ends the session
      });
    return () => {
      ignore = true;
    };
  }, []);

  const label = user ? user.email || user.phone || '' : '';
  const initial = label ? label[0].toUpperCase() : '?';

  return (
    <>
      <header className="app-header">
        <div className="logo">
          <span className="logo-mark logo-mark--solid">
            <UsersIcon size={22} />
          </span>
          <span>Contact Manager</span>
        </div>

        <div className="header-user">
          {user && (
            <div className="user-chip">
              <span className="avatar">{initial}</span>
              <span className="user-chip-label">{label}</span>
            </div>
          )}
          <button type="button" className="btn btn-ghost" onClick={logout}>
            <LogoutIcon size={16} /> Sign out
          </button>
        </div>
      </header>

      <main className="page">
        <h1 className="page-title">Your contacts</h1>
        <p className="page-subtitle">Everyone you know, in one place.</p>

        <section className="empty-state">
          <div className="empty-icon">
            <UsersIcon size={34} />
          </div>
          <h2>Your contact list will appear here</h2>
          <p>Searching, adding, editing and deleting contacts arrives in the next update.</p>
        </section>
      </main>
    </>
  );
}