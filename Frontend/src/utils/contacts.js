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