import { useState } from 'react';
import { createContact, updateContact } from '../api/contacts.js';
import { EMAIL_LABELS, PHONE_LABELS, labelText } from '../utils/labels.js';
import { PlusIcon, TrashIcon } from './icons.jsx';
import Modal from './Modal.jsx';
import TextField from './TextField.jsx';

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const PHONE_PATTERN = /^\+?[0-9]{10,15}$/;
const MAX_ROWS = 10;
const MAX_TEXT = 100;
const TOP_LEVEL_FIELDS = ['firstName', 'lastName', 'title'];

let rowCounter = 0;

function newRow(value = '', label = 'WORK') {
  rowCounter += 1;
  return { key: rowCounter, value, label };
}

function normalizePhone(value) {
  return value.replace(/[\s-]/g, '');
}

function updateRow(setRows, key, changes) {
  setRows((rows) => rows.map((row) => (row.key === key ? { ...row, ...changes } : row)));
}

function removeRow(setRows, key) {
  setRows((rows) => rows.filter((row) => row.key !== key));
}

function addRow(setRows, label) {
  setRows((rows) => (rows.length >= MAX_ROWS ? rows : [...rows, newRow('', label)]));
}

function validate({ firstName, lastName, title, emails, phones }) {
  const fields = {};
  const emailRows = {};
  const phoneRows = {};

  const first = firstName.trim();
  if (!first) {
    fields.firstName = 'First name is required.';
  } else if (first.length > MAX_TEXT) {
    fields.firstName = `First name must be at most ${MAX_TEXT} characters.`;
  }

  const last = lastName.trim();
  if (!last) {
    fields.lastName = 'Last name is required.';
  } else if (last.length > MAX_TEXT) {
    fields.lastName = `Last name must be at most ${MAX_TEXT} characters.`;
  }

  if (title.trim().length > MAX_TEXT) {
    fields.title = `Title must be at most ${MAX_TEXT} characters.`;
  }

  emails.forEach((row) => {
    const value = row.value.trim();
    if (!value) {
      return;
    }
    if (!EMAIL_PATTERN.test(value)) {
      emailRows[row.key] = 'Enter a valid email address.';
    } else if (value.length > 255) {
      emailRows[row.key] = 'Email must be at most 255 characters.';
    }
  });

  phones.forEach((row) => {
    const value = normalizePhone(row.value);
    if (value && !PHONE_PATTERN.test(value)) {
      phoneRows[row.key] = 'Use 10-15 digits, optionally starting with +.';
    }
  });

  const hasErrors =
    Object.keys(fields).length > 0 || Object.keys(emailRows).length > 0 || Object.keys(phoneRows).length > 0;

  return { fields, emailRows, phoneRows, hasErrors };
}

function RowGroup({
  legend,
  singular,
  rows,
  labels,
  inputType,
  inputMode,
  placeholder,
  maxLength,
  addText,
  errors,
  onChange,
  onRemove,
  onAdd,
}) {
  return (
    <fieldset className="row-group">
      <legend>{legend}</legend>
      {rows.length === 0 && <p className="field-hint">None added yet.</p>}

      {rows.map((row, index) => (
        <div className="row-item" key={row.key}>
          <div className="row-fields">
            <input
              className="row-input"
              type={inputType}
              inputMode={inputMode}
              value={row.value}
              placeholder={placeholder}
              maxLength={maxLength}
              autoComplete="off"
              aria-label={`${singular} ${index + 1}`}
              aria-invalid={errors[row.key] ? 'true' : 'false'}
              aria-describedby={errors[row.key] ? `contact-${singular.toLowerCase()}-error-${row.key}` : undefined}
              onChange={(event) => onChange(row.key, { value: event.target.value })}
            />

            <select
              className="row-select"
              value={row.label}
              aria-label={`${singular} ${index + 1} label`}
              onChange={(event) => onChange(row.key, { label: event.target.value })}
            >
              {labels.map((label) => (
                <option key={label} value={label}>
                  {labelText(label)}
                </option>
              ))}
            </select>

            <button
              type="button"
              className="icon-button danger"
              aria-label={`Remove ${singular.toLowerCase()} ${index + 1}`}
              onClick={() => onRemove(row.key)}
            >
              <TrashIcon size={16} />
            </button>
          </div>

          {errors[row.key] && (
            <p
              id={`contact-${singular.toLowerCase()}-error-${row.key}`}
              className="field-error"
            >
              {errors[row.key]}
            </p>
          )}
        </div>
      ))}

      <button
        type="button"
        className="btn btn-ghost btn-add"
        onClick={onAdd}
        disabled={rows.length >= MAX_ROWS}
      >
        <PlusIcon size={16} /> {addText}
      </button>
    </fieldset>
  );
}

export default function ContactFormModal({ contact, onClose, onSaved }) {
  const editing = Boolean(contact);

  const [firstName, setFirstName] = useState(contact?.firstName ?? '');
  const [lastName, setLastName] = useState(contact?.lastName ?? '');
  const [title, setTitle] = useState(contact?.title ?? '');

  const [emails, setEmails] = useState(() =>
    contact
      ? contact.emails.map((email) => newRow(email.address, email.label))
      : [newRow('', 'WORK')]
  );

  const [phones, setPhones] = useState(() =>
    contact
      ? contact.phones.map((phone) => newRow(phone.number, phone.label))
      : [newRow('', 'PERSONAL')]
  );

  const [errors, setErrors] = useState({ fields: {}, emailRows: {}, phoneRows: {} });
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setError('');

    const result = validate({ firstName, lastName, title, emails, phones });
    setErrors(result);

    if (result.hasErrors) {
      return;
    }

    const payload = {
      firstName: firstName.trim(),
      lastName: lastName.trim(),
      title: title.trim() || null,
      emails: emails
        .filter((row) => row.value.trim())
        .map((row) => ({ address: row.value.trim(), label: row.label })),
      phones: phones
        .filter((row) => normalizePhone(row.value))
        .map((row) => ({ number: normalizePhone(row.value), label: row.label })),
    };

    setSubmitting(true);

    try {
      const saved = editing
        ? await updateContact(contact.id, payload)
        : await createContact(payload);

      onSaved(saved, editing ? 'updated' : 'created');
    } catch (err) {
      const fields = {};
      const other = [];

      Object.entries(err.fieldErrors || {}).forEach(([name, message]) => {
        if (TOP_LEVEL_FIELDS.includes(name)) {
          fields[name] = message;
        } else {
          other.push(message);
        }
      });

      setErrors({ fields, emailRows: {}, phoneRows: {} });

      let message = '';

      if (other.length > 0) {
        message = other.join(' ');
      } else if (Object.keys(fields).length === 0) {
        message = err.message;
      }

      setError(message);
      setSubmitting(false);
    }
  }

  return (
    <Modal
      title={editing ? 'Edit contact' : 'New contact'}
      onClose={onClose}
      busy={submitting}
      closeOnBackdrop={false}
      size="lg"
    >
      <form className="modal-form" onSubmit={handleSubmit} noValidate>
        <div className="modal-body">
          {error && (
            <div className="alert" role="alert">
              {error}
            </div>
          )}

          <div className="form-grid">
            <TextField
              label="First name"
              name="firstName"
              value={firstName}
              onChange={(event) => setFirstName(event.target.value)}
              error={errors.fields.firstName}
              maxLength={MAX_TEXT}
              autoComplete="off"
              data-autofocus="true"
            />

            <TextField
              label="Last name"
              name="lastName"
              value={lastName}
              onChange={(event) => setLastName(event.target.value)}
              error={errors.fields.lastName}
              maxLength={MAX_TEXT}
              autoComplete="off"
            />

            <div className="span-2">
              <TextField
                label="Title (optional)"
                name="title"
                value={title}
                onChange={(event) => setTitle(event.target.value)}
                error={errors.fields.title}
                maxLength={MAX_TEXT}
                placeholder="For example: Product Manager"
                autoComplete="off"
              />
            </div>
          </div>

          <RowGroup
            legend="Email addresses"
            singular="Email"
            rows={emails}
            labels={EMAIL_LABELS}
            inputType="email"
            inputMode="email"
            placeholder="name@example.com"
            maxLength={255}
            addText="Add email"
            errors={errors.emailRows}
            onChange={(key, changes) => updateRow(setEmails, key, changes)}
            onRemove={(key) => removeRow(setEmails, key)}
            onAdd={() => addRow(setEmails, 'WORK')}
          />

          <RowGroup
            legend="Phone numbers"
            singular="Phone"
            rows={phones}
            labels={PHONE_LABELS}
            inputType="tel"
            inputMode="tel"
            placeholder="+923001234567"
            maxLength={30}
            addText="Add phone"
            errors={errors.phoneRows}
            onChange={(key, changes) => updateRow(setPhones, key, changes)}
            onRemove={(key) => removeRow(setPhones, key)}
            onAdd={() => addRow(setPhones, 'PERSONAL')}
          />
        </div>

        <footer className="modal-footer">
          <button
            type="button"
            className="btn btn-ghost"
            onClick={onClose}
            disabled={submitting}
          >
            Cancel
          </button>

          <button
            type="submit"
            className="btn btn-primary btn-auto"
            disabled={submitting}
          >
            {submitting && <span className="spinner" aria-hidden="true" />}
            {submitting ? 'Saving...' : editing ? 'Save changes' : 'Create contact'}
          </button>
        </footer>
      </form>
    </Modal>
  );
}
