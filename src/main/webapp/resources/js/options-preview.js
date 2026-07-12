/**
 * pdf.js page previews + mixed colour-page picker — ported from
 * templates/printing/options.html. Depends on pdfjsLib and canvasIsColoured
 * (colour-detect.js). Expects .preview boxes with data-index, data-pages, data-url.
 */
(function () {
  if (typeof pdfjsLib === 'undefined') return;
  pdfjsLib.GlobalWorkerOptions.workerSrc =
    'https://cdn.jsdelivr.net/npm/pdfjs-dist@3.11.174/build/pdf.worker.min.js';

  const MAX_THUMBS = 60;

  function parsePages(text, max) {
    const out = new Set();
    for (const part of (text || '').replace(/\s/g, '').split(',')) {
      if (!part) continue;
      const m = part.match(/^(\d+)(?:-(\d+))?$/);
      if (!m) continue;
      const a = +m[1], b = m[2] ? +m[2] : a;
      for (let p = a; p <= b && p <= max; p++) if (p >= 1) out.add(p);
    }
    return out;
  }

  function pagesToText(set) {
    return [...set].sort((a, b) => a - b).join(',');
  }

  document.querySelectorAll('.preview').forEach(async (box) => {
    const idx = box.dataset.index;
    const pages = +box.dataset.pages;
    const thumbs = box.querySelector('.thumbs');
    const note = box.querySelector('.loading-note');
    const input = box.querySelector(`input[name="color_pages-${idx}"]`);
    const colourSelect = document.querySelector(`select[name="color-${idx}"]`);
    const detected = new Set();

    // Skeleton tiles appear instantly so the user knows the preview is coming.
    const skeletons = [];
    for (let p = 1; p <= Math.min(pages, MAX_THUMBS); p++) {
      const sk = document.createElement('div');
      sk.className = 'aspect-[3/4] rounded-lg bg-slate-200 animate-pulse';
      thumbs.appendChild(sk);
      skeletons.push(sk);
    }

    // Single-page files can't be "mixed" — remove the option.
    if (pages < 2 && colourSelect) {
      const opt = colourSelect.querySelector('option[value="mixed"]');
      if (opt) opt.remove();
    }

    const isMixed = () => colourSelect && colourSelect.value === 'mixed';
    const mixedUi = box.querySelector('.mixed-ui');
    if (mixedUi) mixedUi.classList.toggle('hidden', !isMixed());

    function paint() {
      if (!input) return;
      const selected = parsePages(input.value, pages);
      thumbs.querySelectorAll('[data-page]').forEach((el) => {
        const on = isMixed() && selected.has(+el.dataset.page);
        el.classList.toggle('ring-4', on);
        el.classList.toggle('ring-brand-600', on);
        const badge = el.querySelector('.badge');
        if (badge) {
          badge.classList.toggle('bg-brand-600', on);
          badge.classList.toggle('bg-slate-500', !on);
        }
      });
    }

    function setSelection(set) {
      if (!input) return;
      input.value = pagesToText(set);
      paint();
      input.dispatchEvent(new Event('change', { bubbles: true })); // refresh the price bar
    }

    if (colourSelect) {
      colourSelect.addEventListener('change', () => {
        if (mixedUi) mixedUi.classList.toggle('hidden', !isMixed());
        if (isMixed() && input && !input.value) setSelection(detected);
        else paint();
      });
    }
    if (input) input.addEventListener('input', paint);

    try {
      const pdf = await pdfjsLib.getDocument(box.dataset.url).promise;
      const n = Math.min(pdf.numPages, MAX_THUMBS);
      for (let p = 1; p <= n; p++) {
        const page = await pdf.getPage(p);
        const viewport = page.getViewport({ scale: 140 / page.getViewport({ scale: 1 }).width });
        const canvas = document.createElement('canvas');
        canvas.width = viewport.width;
        canvas.height = viewport.height;
        await page.render({ canvasContext: canvas.getContext('2d'), viewport }).promise;

        if (typeof canvasIsColoured === 'function' && canvasIsColoured(canvas)) {
          detected.add(p);
        }

        const cell = document.createElement('button');
        cell.type = 'button';
        cell.dataset.page = p;
        cell.className = 'relative rounded-lg overflow-hidden border border-slate-200 focus:outline-none';
        canvas.className = 'w-full h-auto';
        cell.appendChild(canvas);
        const badge = document.createElement('span');
        badge.className = 'badge absolute bottom-1 right-1 text-white text-[10px] font-bold rounded px-1 bg-slate-500';
        badge.textContent = p;
        cell.appendChild(badge);
        cell.addEventListener('click', () => {
          if (!isMixed() || !input) return;
          const set = parsePages(input.value, pages);
          set.has(p) ? set.delete(p) : set.add(p);
          setSelection(set);
        });
        skeletons[p - 1].replaceWith(cell);
        if (p === n && note) note.remove();
      }
      if (pdf.numPages > MAX_THUMBS) {
        const extra = document.createElement('p');
        extra.className = 'text-xs text-slate-500 col-span-full';
        extra.textContent =
          `Showing first ${MAX_THUMBS} of ${pdf.numPages} pages — you can still type any page numbers below.`;
        thumbs.appendChild(extra);
      }
      if (isMixed() && input && !input.value) setSelection(detected);
      else paint();
    } catch (e) {
      skeletons.forEach((sk) => sk.remove());
      if (note) note.remove();
      thumbs.innerHTML =
        '<p class="text-xs text-slate-400 col-span-full">Preview unavailable — you can still type colour page numbers below.</p>';
    }
  });
})();
