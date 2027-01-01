import { labelText } from '../utils/labels.js';
import { EditIcon, MailIcon, PhoneIcon } from './icons.jsx';

const AVATAR_COLORS = ['#4f46e5', '#0891b2', '#db2777', '#ea580c', '#16a34a', '#7c3aed', '#0d9488'];

function initials(contact) {
  return `${contact.firstName?.[0] || ''}${contact.lastName?.[0] || ''}`.toUpperCase();
}

function avatarColor(id) {
  return AVATAR_COLORS[Math.abs(Number(id)) % AVATAR_COLORS.length];
}

export default function ContactCard({ contact, onEdit }) {
  const fullName = `${contact.firstName} ${contact.lastName}`;
  const email = contact.emails[0];
  const phone = contact.phones[0];
  const extra = Math.max(contact.emails.length - 1, 0) + Math.max(contact.phones.length - 1, 0);

  return (
    <article className="contact-card">
      <div className="contact-avatar" style={{ background: avatarColor(contact.id) }} aria-hidden="true">
        {initials(contact)}
      </div>

      <div className="contact-main">
        <h2 className="contact-name">{fullName}</h2>
        {contact.title && <p className="contact-title">{contact.title}</p>}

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

      <div className="contact-actions">
        <button type="button" className="icon-button" aria-label={`Edit ${fullName}`} onClick={() => onEdit(contact)}>
          <EditIcon size={16} />
        </button>
      </div>
    </article>
  );
}