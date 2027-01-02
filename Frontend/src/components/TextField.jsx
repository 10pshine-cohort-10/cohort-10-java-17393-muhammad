import { useId, useState } from 'react';
import { EyeIcon, EyeOffIcon } from './icons.jsx';

export default function TextField({ label, icon, error, hint, type = 'text', ...inputProps }) {
  const id = useId();
  const [visible, setVisible] = useState(false);
  const isPassword = type === 'password';

  let describedBy;
  if (error) {
    describedBy = `${id}-error`;
  } else if (hint) {
    describedBy = `${id}-hint`;
  }

  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      <div className="field-control">
        {icon && <span className="field-icon">{icon}</span>}
        <input
          id={id}
          className={`field-input${isPassword ? ' has-toggle' : ''}${icon ? '' : ' no-icon'}`}
          type={isPassword && visible ? 'text' : type}
          aria-invalid={error ? 'true' : 'false'}
          aria-describedby={describedBy}
          {...inputProps}
        />
        {isPassword && (
          <button
            type="button"
            className="field-toggle"
            onClick={() => setVisible((current) => !current)}
            aria-label={visible ? 'Hide password' : 'Show password'}
          >
            {visible ? <EyeOffIcon size={18} /> : <EyeIcon size={18} />}
          </button>
        )}
      </div>
      {error && (
        <p id={`${id}-error`} className="field-error">
          {error}
        </p>
      )}
      {!error && hint && (
        <p id={`${id}-hint`} className="field-hint">
          {hint}
        </p>
      )}
    </div>
  );
}