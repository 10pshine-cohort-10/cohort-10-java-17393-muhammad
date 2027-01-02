import { avatarColor, fullName, initials } from '../utils/contacts.js';
import { labelText } from '../utils/labels.js';
import { EditIcon, MailIcon, PhoneIcon, TrashIcon } from './icons.jsx';

export default function ContactCard({ contact, onOpen, onEdit, onDelete }) {
  const name = fullName(contact);
  const email = contact.emails[0];
  const phone = contact.phones[0];
  const extra = Math.max(contact.emails.length - 1, 0) + Math.max(contact.phones.length - 1, 0);

  return (
    <article className="contact-card">
      <div className="contact-avatar" style={{ background: avatarColor(contact.id) }} aria-hidden="true">
        {initials(contact)}
      </div>

      <div className="contact-main">
        <div className="contact-head">
          <div className="contact-head-text">
            <h2 className="contact-name">
              {/* The whole card is clickable through this button's stretched ::after */}
              <button type="button" className="contact-open" onClick={() => onOpen(contact)}>
                {name}
              </button>
            </h2>
            {contact.title && <p className="contact-title">{contact.title}</p>}
          </div>

          <div className="contact-actions">
            <button type="button" className="icon-button" aria-label={`Edit ${name}`} onClick={() => onEdit(contact)}>
              <EditIcon size={16} />
            </button>
            <button
              type="button"
              className="icon-button danger"
              aria-label={`Delete ${name}`}
              onClick={() => onDelete(contact)}
            >
              <TrashIcon size={16} />
            </button>
          </div>
        </div>

        {(email || phone) && (
          <ul className="contact-details">
            {email && (
              <li>
                <MailIcon size={16} />
                <span className="contact-detail-text">{email.address}</span>
                <span className="chip">{labelText(email.label)}</span>
              </li>
            )}
            {phone && (
              <li>
                <PhoneIcon size={16} />
                <span className="contact-detail-text">{phone.number}</span>
                <span className="chip">{labelText(phone.label)}</span>
              </li>
            )}
          </ul>
        )}

        {extra > 0 && <p className="contact-more">+{extra} more</p>}
      </div>
    </article>
  );
}