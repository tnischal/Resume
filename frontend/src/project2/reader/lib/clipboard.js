/**
 * Copies exactly `text` (one verse, with its meaning on the Read page) to the clipboard. Returns true on success.
 * The text comes from memory, never from the page, so the rest of the site stays non-selectable.
 */
export async function copyText(text) {
  try {
    if (navigator.clipboard && window.isSecureContext) {
      await navigator.clipboard.writeText(text);
      return true;
    }
  } catch {
    /* permission refused or unsupported: use the fallback below */
  }
  return legacyCopy(text);
}

// Older browsers and plain-http pages: select a hidden textarea and run the copy command.
// The "allow-input" class lets guard.js leave this one copy alone.
function legacyCopy(text) {
  const area = document.createElement('textarea');
  area.value = text;
  area.setAttribute('readonly', '');
  area.className = 'allow-input clipboard-helper';
  document.body.appendChild(area);
  const previous = document.activeElement;
  try {
    area.focus();
    area.select();
    return document.execCommand('copy');
  } catch {
    return false;
  } finally {
    area.remove();
    if (previous && previous.focus) previous.focus();
  }
}
