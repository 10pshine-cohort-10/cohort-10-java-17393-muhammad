export default function ContactSkeleton({ count = 6 }) {
  return (
    <div className="contact-grid" aria-busy="true" aria-label="Loading contacts">
      {Array.from({ length: count }, (_, index) => (
        <div key={index} className="contact-card">
          <div className="contact-avatar skeleton-block" />
          <div className="contact-main">
            <div className="skeleton-block skeleton-line skeleton-line-lg" />
            <div className="skeleton-block skeleton-line skeleton-line-md" />
            <div className="skeleton-block skeleton-line skeleton-line-lg" />
          </div>
        </div>
      ))}
    </div>
  );
}