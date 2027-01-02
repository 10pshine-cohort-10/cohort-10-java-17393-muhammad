export const EMAIL_LABELS = ['WORK', 'PERSONAL', 'OTHER'];
export const PHONE_LABELS = ['WORK', 'HOME', 'PERSONAL', 'OTHER'];

/** Turns WORK into Work. */
export function labelText(label) {
  return label.charAt(0) + label.slice(1).toLowerCase();
}