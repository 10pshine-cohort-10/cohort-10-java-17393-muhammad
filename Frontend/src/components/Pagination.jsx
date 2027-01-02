import { ChevronLeftIcon, ChevronRightIcon } from './icons.jsx';

export default function Pagination({
  page,
  size,
  totalPages,
  totalElements,
  pageSizes,
  onPageChange,
  onSizeChange,
  disabled,
}) {
  const first = totalElements === 0 ? 0 : page * size + 1;
  const last = Math.min((page + 1) * size, totalElements);

  return (
    <nav className="pagination" aria-label="Pagination">
      <p className="pagination-summary">
        Showing {first}&ndash;{last} of {totalElements}
      </p>

      <div className="pagination-controls">
        <label className="pagination-size">
          Per page
          <select value={size} onChange={(event) => onSizeChange(Number(event.target.value))} disabled={disabled}>
            {pageSizes.map((option) => (
              <option key={option} value={option}>
                {option}
              </option>
            ))}
          </select>
        </label>

        <button
          type="button"
          className="btn btn-ghost btn-icon"
          onClick={() => onPageChange(page - 1)}
          disabled={disabled || page === 0}
          aria-label="Previous page"
        >
          <ChevronLeftIcon size={18} />
        </button>
        <span className="pagination-page">
          Page {page + 1} of {Math.max(totalPages, 1)}
        </span>
        <button
          type="button"
          className="btn btn-ghost btn-icon"
          onClick={() => onPageChange(page + 1)}
          disabled={disabled || page >= totalPages - 1}
          aria-label="Next page"
        >
          <ChevronRightIcon size={18} />
        </button>
      </div>
    </nav>
  );
}