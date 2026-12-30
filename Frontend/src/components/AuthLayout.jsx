import { SearchIcon, ShieldIcon, UsersIcon } from './icons.jsx';

const FEATURES = [
  {
    icon: <UsersIcon size={20} />,
    title: 'Everyone in one place',
    text: 'Keep names, titles, emails and phone numbers together, each labeled work, home or personal.',
  },
  {
    icon: <SearchIcon size={20} />,
    title: 'Find anyone instantly',
    text: 'Search by first name, last name or full name and get there in seconds.',
  },
  {
    icon: <ShieldIcon size={20} />,
    title: 'Private by design',
    text: 'Your contacts are visible only to you.',
  },
];

export default function AuthLayout({ title, subtitle, footer, children }) {
  return (
    <div className="auth-shell">
      <aside className="auth-brand">
        <div className="brand-blob brand-blob-a" />
        <div className="brand-blob brand-blob-b" />

        <div className="brand-top logo">
          <span className="logo-mark">
            <UsersIcon size={22} />
          </span>
          <span>Contact Manager</span>
        </div>

        <div className="brand-body">
          <h2>Keep every contact within reach.</h2>
          <p>A simple, secure address book for the people who matter to you.</p>
          <ul className="feature-list">
            {FEATURES.map((feature) => (
              <li key={feature.title}>
                <span className="feature-icon">{feature.icon}</span>
                <div className="feature-text">
                  <strong>{feature.title}</strong>
                  <span>{feature.text}</span>
                </div>
              </li>
            ))}
          </ul>
        </div>

        <p className="brand-footer">Cohort 10 &middot; Java Fullstack</p>
      </aside>

      <main className="auth-main">
        <div className="auth-card">
          <div className="auth-mobile-brand logo">
            <span className="logo-mark logo-mark--solid">
              <UsersIcon size={22} />
            </span>
            <span>Contact Manager</span>
          </div>

          <h1>{title}</h1>
          <p className="auth-subtitle">{subtitle}</p>

          {children}

          <p className="auth-footer">{footer}</p>
        </div>
      </main>
    </div>
  );
}