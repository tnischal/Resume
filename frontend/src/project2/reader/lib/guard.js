/*
 * Copy / save / inspect deterrents (same behaviour as V1).
 * Nothing on the site can be selected, copied, dragged, printed or right-clicked, except inside
 * elements marked with the "allow-input" class (the search box). Verses are copied only through the
 * "Copy verse" button, which writes that one verse to the clipboard (see clipboard.js).
 */
function inAllowedInput(target) {
  return Boolean(target && target.closest && target.closest('.allow-input'));
}

export function installGuard() {
  if (window.top !== window.self) {
    // Never allow the site to be embedded by another site.
    window.top.location = window.self.location;
  }

  ['copy', 'cut'].forEach((type) => {
    document.addEventListener(type, (e) => {
      if (inAllowedInput(e.target)) return;
      e.preventDefault();
      if (e.clipboardData) e.clipboardData.setData('text/plain', '');
    }, true);
  });

  ['contextmenu', 'selectstart', 'dragstart', 'drop'].forEach((type) => {
    document.addEventListener(type, (e) => {
      if (inAllowedInput(e.target)) return;
      e.preventDefault();
    }, true);
  });

  document.addEventListener('keydown', (e) => {
    const key = (e.key || '').toLowerCase();
    const mod = e.ctrlKey || e.metaKey;
    const allowed = inAllowedInput(e.target);

    if (key === 'f12') { e.preventDefault(); return; }
    // Developer tools / view source / save / print
    if (mod && e.shiftKey && ['i', 'j', 'c', 'k'].includes(key)) { e.preventDefault(); return; }
    if (mod && e.altKey && ['i', 'j', 'c', 'u'].includes(key)) { e.preventDefault(); return; }
    if (mod && ['u', 's', 'p'].includes(key)) { e.preventDefault(); return; }
    // Copy / cut / select-all outside the search box
    if (mod && ['c', 'x', 'a'].includes(key) && !allowed) e.preventDefault();
  }, true);

  // Drop any accidental selection outside the search box.
  document.addEventListener('selectionchange', () => {
    if (inAllowedInput(document.activeElement)) return;
    const sel = window.getSelection && window.getSelection();
    if (sel && sel.rangeCount) sel.removeAllRanges();
  });
}
