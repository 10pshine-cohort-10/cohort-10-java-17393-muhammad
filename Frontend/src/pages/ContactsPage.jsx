import { useCallback, useEffect, useState } from 'react';
import { listContacts } from '../api/contacts.js';
import AppHeader from '../components/AppHeader.jsx';
import ContactCard from '../components/ContactCard.jsx';
import ContactDetailModal from '../components/ContactDetailModal.jsx';
import ContactFormModal from '../components/ContactFormModal.jsx';
import ContactSkeleton from '../components/ContactSkeleton.jsx';
import DeleteContactModal from '../components/DeleteContactModal.jsx';
import { PlusIcon, SearchIcon, UsersIcon, XIcon } from '../components/icons.jsx';
import Pagination from '../components/Pagination.jsx';
import Toast from '../components/Toast.jsx';
import useDebouncedValue from '../hooks/useDebouncedValue.js';
import { fullName } from '../utils/contacts.js';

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

  // null when closed, otherwise { type: 'form' | 'detail' | 'delete', contact }
  // (contact is null for a new contact)
  const [dialog, setDialog] = useState(null);
  const [toast, setToast] = useState(null);
  const dismissToast = useCallback(() => setToast(null), []);

  useEffect(() => {
    // Every new search starts at the first page, even when an earlier search or page is restored later
    setPagination({ search, page: 0 });
  }, [search]);

  function setPage(nextPage) {
    setPagination({ search, page: nextPage });
  }

  function showToast(message) {
    setToast({ id: Date.now(), message });
  }

  function handleSaved(saved, action) {
    showToast(`${fullName(saved)} was ${action}.`);
    if (action === 'created') {
      // The new contact can land on any page of the sorted list, so clear the search and open its details
      setSearchText('');
      setDialog({ type: 'detail', contact: saved });
    } else {
      setDialog(null);
    }
    setReloadKey((key) => key + 1);
  }

  function handleDeleted(contact) {
    setDialog(null);
    showToast(`${fullName(contact)} was deleted.`);
    setReloadKey((key) => key + 1);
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
          <button
            type="button"
            className="btn btn-primary btn-auto"
            onClick={() => setDialog({ type: 'form', contact: null })}
          >
            <PlusIcon size={18} /> New contact
          </button>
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
                <ContactCard
                  key={contact.id}
                  contact={contact}
                  onOpen={(selected) => setDialog({ type: 'detail', contact: selected })}
                  onEdit={(selected) => setDialog({ type: 'form', contact: selected })}
                  onDelete={(selected) => setDialog({ type: 'delete', contact: selected })}
                />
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
            <div className="empty-icon">{searching ? <SearchIcon size={34} /> : <UsersIcon size={34} />}</div>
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
                <p>Add your first contact to get started.</p>
                <button
                  type="button"
                  className="btn btn-primary btn-auto empty-action"
                  onClick={() => setDialog({ type: 'form', contact: null })}
                >
                  <PlusIcon size={18} /> New contact
                </button>
              </>
            )}
          </section>
        )}
      </main>

      {dialog?.type === 'form' && (
        <ContactFormModal
          key={dialog.contact ? dialog.contact.id : 'new'}
          contact={dialog.contact}
          onClose={() => setDialog(null)}
          onSaved={handleSaved}
        />
      )}

      {dialog?.type === 'detail' && (
        <ContactDetailModal
          contact={dialog.contact}
          onClose={() => setDialog(null)}
          onEdit={(selected) => setDialog({ type: 'form', contact: selected })}
          onDelete={(selected) => setDialog({ type: 'delete', contact: selected })}
        />
      )}

      {dialog?.type === 'delete' && (
        <DeleteContactModal contact={dialog.contact} onClose={() => setDialog(null)} onDeleted={handleDeleted} />
      )}

      {toast && <Toast key={toast.id} message={toast.message} onDismiss={dismissToast} />}
    </>
  );
}