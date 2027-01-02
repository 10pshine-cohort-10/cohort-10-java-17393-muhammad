import { useEffect, useId, useRef } from 'react';
import { XIcon } from './icons.jsx';

export default function Modal({ title, onClose, children, busy = false, closeOnBackdrop = true, size = 'md' }) {
  const dialogRef = useRef(null);
  const titleId = useId();

  useEffect(() => {
    const dialog = dialogRef.current;
    dialog.showModal();
    // Put the cursor in the first field that asked for it (the browser would pick the close button)
    dialog.querySelector('[data-autofocus]')?.focus();

    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';

    return () => {
      document.body.style.overflow = previousOverflow;
      dialog.close();
    };
  }, []);

  function handleCancel(event) {
    // Escape key
    event.preventDefault();
    if (!busy) {
      onClose();
    }
  }

  function handleClick(event) {
    // A click on the dimmed backdrop lands on the dialog element itself
    if (closeOnBackdrop && !busy && event.target === event.currentTarget) {
      onClose();
    }
  }

  return (
    <dialog
      ref={dialogRef}
      className={`modal modal-${size}`}
      aria-labelledby={titleId}
      onCancel={handleCancel}
      onClick={handleClick}
    >
      <div className="modal-panel">
        <header className="modal-header">
          <h2 id={titleId}>{title}</h2>
          <button type="button" className="icon-button" aria-label="Close" onClick={onClose} disabled={busy}>
            <XIcon size={18} />
          </button>
        </header>
        {children}
      </div>
    </dialog>
  );
}