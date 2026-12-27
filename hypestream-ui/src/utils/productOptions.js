/**
 * Splits a comma-separated backend attribute (sizes or colors) into clean non-empty options.
 */
export function parseOptionList(raw) {
  if (!raw || typeof raw !== 'string') {
    return [];
  }
  return raw
    .split(',')
    .map((item) => item.trim())
    .filter(Boolean);
}
