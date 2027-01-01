import { avatarColor, fullName, initials, mailtoHref } from '../utils/contacts.js';
import { labelText } from '../utils/labels.js';
import { EditIcon, MailIcon, PhoneIcon, TrashIcon } from './icons.jsx';
import Modal from './Modal.jsx';

function formatDate(value) {
  if (!value) {
    return '';
  }
  return new Date(value).toLocaleDateString(undefined, { year: 'numeric', month: 'short', day: 'numeric' });
}

export default function ContactDetailModal({ contact, onClose, onEdit, onDelete }) {
  const name = fullName(contact);

  return (
    <Modal title="Contact details" onClose={onClose} size="md">
      <div className="modal-body">
        <div className="detail-header">
          <div className="contact-avatar detail-avatar" style={{ background: avatarColor(contact.id) }} aria-hidden="true">
            {initials(contact)}
          </div>
          <div className="detail-heading">
            <h3 className="detail-name">{name}</h3>
            {contact.title && <p className="contact-title">{contact.title}</p>}
          </div>
        </div>

        <section className="detail-section">
          <h4>Email addresses</h4>
          {contact.emails.length === 0 ? (
            <p className="field-hint">No email addresses.</p>
          ) : (
            <ul className="detail-list">
              {contact.emails.map((email, index) => (
                <li key={`${email.address}-${index}`}>
                  <MailIcon size={16} />
                  <a href={mailtoHref(email.address)}>{email.address}</a>
                  <span className="chip">{labelText(email.label)}</span>
                </li>
              ))}
            </ul>
          )}
        </section>

        <section className="detail-section">
          <h4>Phone numbers</h4>
          {contact.phones.length === 0 ? (
            <p className="field-hint">No phone numbers.</p>
          ) : (
            <ul className="detail-list">
              {contact.phones.map((phone, index) => (
                <li key={`${phone.number}-${index}`}>
                  <PhoneIcon size={16} />
                  <a href={`tel:${phone.number}`}>{phone.number}</a>
                  <span className="chip">{labelText(phone.label)}</span>
                </li>
              ))}
            </ul>
          )}
        </section>

        <p className="detail-meta">
          Added {formatDate(contact.createdAt)} &middot; Updated {formatDate(contact.updatedAt)}
        </p>
      </div>

      <footer className="modal-footer">
        <button
          type="button"
          className="btn btn-ghost is-danger modal-footer-start"
          onClick={() => onDelete(contact)}
        >
          <TrashIcon size={16} /> Delete
        </button>
        <button type="button" className="btn btn-ghost" onClick={onClose}>
          Close
        </button>
        <button type="button" className="btn btn-primary btn-auto" onClick={() => onEdit(contact)}>
          <EditIcon size={16} /> Edit
        </button>
      </footer>
    </Modal>
  );
}