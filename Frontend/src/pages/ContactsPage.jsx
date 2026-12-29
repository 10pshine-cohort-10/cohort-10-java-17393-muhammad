import { useEffect, useState } from 'react';
import { listContacts } from '../api/contacts.js';
import AppHeader from '../components/AppHeader.jsx';
import ContactCard from '../components/ContactCard.jsx';
import ContactSkeleton from '../components/ContactSkeleton.jsx';
import { SearchIcon, UsersIcon, XIcon } from '../components/icons.jsx';
import Pagination from '../components/Pagination.jsx';
import useDebouncedValue from '../hooks/useDebouncedValue.js';

const PAGE_SIZES = [10, 20, 50];

export default function ContactsPage() {
  const [searchText, setSearchText] = useState('');
  const search = useDebouncedValue(searchText.trim(), 300);
  const [size, setSize] = useState(PAGE_SIZES[0]);
  // The page belongs to the search it was chosen for, so changing the search starts again at page 1
  const [pagination, setPagination] = useState({ search: '', page: 0 });
  const page = pagination.search === search ? pagination.page : 0;

  const [result, setResult] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [reloadKey, setReloadKey] = useState(0);

  function setPage(nextPage) {
    setPagination({ search, page: nextPage });
  }

  useEffect(() => {
    let ignore = false;
    setLoading(true);
    setError('');

    listContacts({ search, page, size })
      .then((data) => {
        if (ignore) {
          return;
        }
        if (data.content.length === 0 && data.page > 0 && data.totalPages > 0) {
          // This page no longer exists (for example after deleting its last contact)
          setPagination({ search, page: data.totalPages - 1 });
          return;
        }
        setResult(data);
        setLoading(false);
      })
      .catch((err) => {
        if (ignore || err.status === 401) {
          return; // a 401 ends the session centrally
        }
        setError(err.message);
        setLoading(false);
      });

    return () => {
      ignore = true;
    };
  }, [search, page, size, reloadKey]);

  const contacts = result ? result.content : [];
  const searching = search !== '';
  const firstLoad = loading && !result;

  let subtitle = 'Everyone you know, in one place.';
  if (result) {
    const count = result.totalElements;
    subtitle = `${count} ${count === 1 ? 'contact' : 'contacts'}${searching ? ' found' : ''}`;
  }

  return (
    <>
      <AppHeader />

      <main className="page">
        <div className="page-heading">
          <div>
            <h1 className="page-title">Your contacts</h1>
            <p className="page-subtitle">{subtitle}</p>
          </div>
        </div>

        <div className="toolbar">
          <div className="search-box">
            <span className="search-icon">
              <SearchIcon size={18} />
            </span>
            <input
              type="text"
              className="search-input"
              placeholder="Search by first name, last name or full name"
              aria-label="Search contacts"
              maxLength={100}
              value={searchText}
              onChange={(event) => setSearchText(event.target.value)}
            />
            {searchText && (
              <button type="button" className="search-clear" onClick={() => setSearchText('')} aria-label="Clear search">
                <XIcon size={16} />
              </button>
            )}
          </div>
        </div>

        {error && (
          <div className="alert alert-inline" role="alert">
            <span>{error}</span>
            <button type="button" className="btn btn-ghost" onClick={() => setReloadKey((key) => key + 1)}>
              Try again
            </button>
          </div>
        )}

        {firstLoad && <ContactSkeleton count={6} />}

        {result && contacts.length > 0 && (
          <>
            <div className={`contact-grid${loading ? ' is-refreshing' : ''}`} aria-busy={loading}>
              {contacts.map((contact) => (
                <ContactCard key={contact.id} contact={contact} />
              ))}
            </div>
            <Pagination
              page={result.page}
              size={result.size}
              totalPages={result.totalPages}
              totalElements={result.totalElements}
              pageSizes={PAGE_SIZES}
              disabled={loading}
              onPageChange={setPage}
              onSizeChange={(nextSize) => {
                setSize(nextSize);
                setPage(0);
              }}
            />
          </>
        )}

        {result && contacts.length === 0 && (
          <section className="empty-state">
            <div className="empty-icon">
              {searching ? <SearchIcon size={34} /> : <UsersIcon size={34} />}
            </div>
            {searching ? (
              <>
                <h2>No results for &ldquo;{search}&rdquo;</h2>
                <p>Check the spelling, or try a different name.</p>
                <button type="button" className="btn btn-ghost empty-action" onClick={() => setSearchText('')}>
                  Clear search
                </button>
              </>
            ) : (
              <>
                <h2>No contacts yet</h2>
                <p>The contacts you add will show up here.</p>
              </>
            )}
          </section>
        )}
      </main>
    </>
  );
}