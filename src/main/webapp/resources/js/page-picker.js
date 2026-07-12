/* Page-tap picker for Extract pages — ported from tools/tool.html. */
(function () {
  if (typeof pdfjsLib === 'undefined') return;
  pdfjsLib.GlobalWorkerOptions.workerSrc =
    'https://cdn.jsdelivr.net/npm/pdfjs-dist@3.11.174/build/pdf.worker.min.js';

  const MAX_THUMBS = 60;
  const picker = document.getElementById('page-picker');
  const thumbs = document.getElementById('picker-thumbs');
  const pagesInput =
    document.querySelector('[data-pages-input]') ||
    document.querySelector('input[name*="pages"]') ||
    document.querySelector('#toolForm\\:pages');
  let pageCount = 0;

  function parsePages(text, max) {
    const out = new Set();
    for (const part of (text || '').replace(/\s/g, '').split(',')) {
      if (!part) continue;
      const m = part.match(/^(\d+)(?:-(\d+))?$/);
      if (!m) continue;
      const a = +m[1],
        b = m[2] ? +m[2] : a;
      for (let p = a; p <= b && p <= max; p++) if (p >= 1) out.add(p);
    }
    return out;
  }

  function paint() {
    if (!pagesInput) return;
    const selected = parsePages(pagesInput.value, pageCount);
    thumbs.querySelectorAll('[data-page]').forEach((el) => {
      const on = selected.has(+el.dataset.page);
      el.classList.toggle('ring-4', on);
      el.classList.toggle('ring-brand-600', on);
      el.querySelector('.badge').classList.toggle('bg-brand-600', on);
      el.querySelector('.badge').classList.toggle('bg-slate-500', !on);
    });
  }

  async function renderPicker(source) {
    thumbs.innerHTML = '';
    picker.classList.remove('hidden');
    try {
      const pdf = await pdfjsLib.getDocument(source).promise;
      pageCount = pdf.numPages;
      const n = Math.min(pdf.numPages, MAX_THUMBS);
      const skeletons = [];
      for (let p = 1; p <= n; p++) {
        const sk = document.createElement('div');
        sk.className = 'aspect-[3/4] rounded-lg bg-slate-200 animate-pulse';
        thumbs.appendChild(sk);
        skeletons.push(sk);
      }
      for (let p = 1; p <= n; p++) {
        const page = await pdf.getPage(p);
        const viewport = page.getViewport({ scale: 140 / page.getViewport({ scale: 1 }).width });
        const canvas = document.createElement('canvas');
        canvas.width = viewport.width;
        canvas.height = viewport.height;
        await page.render({ canvasContext: canvas.getContext('2d'), viewport }).promise;
        const cell = document.createElement('button');
        cell.type = 'button';
        cell.dataset.page = p;
        cell.className = 'relative rounded-lg overflow-hidden border border-slate-200 focus:outline-none';
        canvas.className = 'w-full h-auto';
        cell.appendChild(canvas);
        const badge = document.createElement('span');
        badge.className =
          'badge absolute bottom-1 right-1 text-white text-[10px] font-bold rounded px-1 bg-slate-500';
        badge.textContent = p;
        cell.appendChild(badge);
        cell.addEventListener('click', () => {
          const set = parsePages(pagesInput.value, pageCount);
          set.has(p) ? set.delete(p) : set.add(p);
          pagesInput.value = [...set].sort((a, b) => a - b).join(',');
          paint();
        });
        skeletons[p - 1].replaceWith(cell);
      }
      if (pdf.numPages > MAX_THUMBS) {
        const note = document.createElement('p');
        note.className = 'text-xs text-slate-500 col-span-full';
        note.textContent = `Showing first ${MAX_THUMBS} of ${pdf.numPages} pages — type numbers for the rest.`;
        thumbs.appendChild(note);
      }
      paint();
    } catch (e) {
      picker.classList.add('hidden');
    }
  }

  if (pagesInput) pagesInput.addEventListener('input', paint);
  const fileInput = document.querySelector('#toolForm input[type=file], form#toolForm input[type=file], input[type=file]');
  if (fileInput)
    fileInput.addEventListener('change', () => {
      if (fileInput.files.length) renderPicker(URL.createObjectURL(fileInput.files[0]));
    });
  const cfg = window.PRINTPADI_PAGE_PICKER || {};
  if (cfg.draftUrl && cfg.draftUrl !== 'null' && cfg.draftUrl !== '') {
    renderPicker(cfg.draftUrl);
  }
})();
