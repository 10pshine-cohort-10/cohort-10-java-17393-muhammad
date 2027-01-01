const AVATAR_COLORS = ['#4f46e5', '#0891b2', '#db2777', '#ea580c', '#16a34a', '#7c3aed', '#0d9488'];

export function fullName(contact) {
  return `${contact.firstName} ${contact.lastName}`;
}

export function initials(contact) {
  return `${contact.firstName?.[0] || ''}${contact.lastName?.[0] || ''}`.toUpperCase();
}

export function avatarColor(id) {
  return AVATAR_COLORS[Math.abs(Number(id)) % AVATAR_COLORS.length];
}


/**
 * Builds a mailto: link. The parts of the address are percent-encoded separately and the @ stays
 * literal, so characters such as # or ? in the local part cannot turn into a URL fragment or query.
 */
export function mailtoHref(address) {
  const at = address.lastIndexOf('@');
  if (at < 1) {
    return `mailto:${encodeURIComponent(address)}`;
  }
  return `mailto:${encodeURIComponent(address.slice(0, at))}@${encodeURIComponent(address.slice(at + 1))}`;
}