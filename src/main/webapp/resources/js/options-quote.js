/**
 * Live printing-cost quote on the options page — replaces Django htmx POST to
 * printing:quote. POSTs form fields to /api/print/quote and renders JSON into #quote.
 *
 * Expects: window.PRINTPADI = { contextPath: '...' } (optional; defaults to '').
 */
(function () {
  const quoteEl = document.getElementById('quote');
  const form = document.getElementById('options-form');
  if (!quoteEl || !form) return;

  const ctx = (window.PRINTPADI && window.PRINTPADI.contextPath) || '';
  const url = ctx + '/api/print/quote';

  function renderQuote(data) {
    if (data.error) {
      quoteEl.innerHTML = `<div class="text-xs font-semibold text-amber-700">${escapeHtml(data.error)}</div>`;
      return;
    }
    const q = data.quote;
    if (!q) {
      quoteEl.innerHTML = '<div class="text-xs text-slate-500">Choose options to see your price</div>';
      return;
    }
    quoteEl.innerHTML =
      '<div>' +
      '<div class="text-xs text-slate-500">Printing cost — discounts &amp; delivery at checkout</div>' +
      `<div class="text-xl font-extrabold">₦${escapeHtml(q.subtotalDisplay)}</div>` +
      '</div>';
  }

  function escapeHtml(s) {
    return String(s == null ? '' : s)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  let timer = null;
  function refresh() {
    clearTimeout(timer);
    timer = setTimeout(async () => {
      try {
        const body = new URLSearchParams();
        // Only option fields — mirrors OptionParser prefixes.
        const prefixes = ['color-', 'size-', 'sides-', 'copies-', 'color_pages-'];
        new FormData(form).forEach((value, key) => {
          if (prefixes.some((p) => key.startsWith(p))) {
            body.append(key, value);
          }
        });
        const res = await fetch(url, {
          method: 'POST',
          headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
          body: body.toString(),
          credentials: 'same-origin',
        });
        if (!res.ok) {
          const text = await res.text();
          renderQuote({ error: text || 'Could not price this job.' });
          return;
        }
        renderQuote(await res.json());
      } catch (e) {
        renderQuote({ error: 'Could not price this job.' });
      }
    }, 150);
  }

  form.addEventListener('change', refresh);
  form.addEventListener('input', (e) => {
    if (e.target && e.target.matches('input[name^="copies-"], input[name^="color_pages-"]')) {
      refresh();
    }
  });
  // Initial quote (Django hx-trigger="load")
  refresh();
})();
