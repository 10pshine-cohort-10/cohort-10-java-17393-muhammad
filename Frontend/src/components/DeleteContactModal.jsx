import { useState } from 'react';
import { deleteContact } from '../api/contacts.js';
import { fullName } from '../utils/contacts.js';
import { TrashIcon } from './icons.jsx';
import Modal from './Modal.jsx';

export default function DeleteContactModal({ contact, onClose, onDeleted }) {
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  async function handleDelete() {
    setSubmitting(true);
    setError('');
    try {
      await deleteContact(contact.id);
      onDeleted(contact);
    } catch (err) {
      if (err.status === 404) {
        // Already deleted somewhere else, which is the outcome the user wanted
        onDeleted(contact);
        return;
      }
      setError(err.message);
      setSubmitting(false);
    }
  }

  return (
    <Modal title="Delete contact" onClose={onClose} busy={submitting} size="md">
      <div className="modal-body">
        {error && (
          <div className="alert" role="alert">
            {error}
          </div>
        )}
        <div className="confirm-body">
          <div className="confirm-icon">
            <TrashIcon size={22} />
          </div>
          <div>
            <p className="confirm-text">
              Delete <strong>{fullName(contact)}</strong>?
            </p>
            <p className="field-hint">
              This permanently removes the contact together with all of their email addresses and phone numbers. It
              cannot be undone.
            </p>
          </div>
        </div>
      </div>

      <footer className="modal-footer">
        <button type="button" className="btn btn-ghost" onClick={onClose} disabled={submitting} data-autofocus="true">
          Cancel
        </button>
        <button type="button" className="btn btn-danger btn-auto" onClick={handleDelete} disabled={submitting}>
          {submitting && <span className="spinner" aria-hidden="true" />}
          {submitting ? 'Deleting...' : 'Delete contact'}
        </button>
      </footer>
    </Modal>
  );
}