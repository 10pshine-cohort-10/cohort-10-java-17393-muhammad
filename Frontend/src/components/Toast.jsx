import { useEffect } from 'react';
import { CheckIcon, XIcon } from './icons.jsx';

export default function Toast({ message, onDismiss }) {
  useEffect(() => {
    const timer = setTimeout(onDismiss, 4000);
    return () => clearTimeout(timer);
  }, [onDismiss]);

  return (
    <div className="toast" role="status">
      <CheckIcon size={18} />
      <span>{message}</span>
      <button type="button" aria-label="Dismiss" onClick={onDismiss}>
        <XIcon size={16} />
      </button>
    </div>
  );
}