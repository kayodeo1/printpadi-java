/* Stamp designer + pdf.js placement — ported nearly verbatim from tools/stamp.html.
   DOM ids for the designer controls are unchanged; form hidden fields and submit
   use JSF client ids from window.PRINTPADI_STAMP. */
(function () {
  if (typeof pdfjsLib === 'undefined') return;
  pdfjsLib.GlobalWorkerOptions.workerSrc =
    'https://cdn.jsdelivr.net/npm/pdfjs-dist@3.11.174/build/pdf.worker.min.js';

  const cfg = window.PRINTPADI_STAMP || {};
  const byId = (id) => document.getElementById(id);
  const $ = (id) => byId(id);

  function field(cfgKey, fallbackId) {
    return byId(cfg[cfgKey] || fallbackId);
  }

  /* ---------- Shared state (declared first: renderStamp runs at load) ---------- */
  let pdfDoc = null,
    currentPage = 1,
    placementActive = false;
  const pos = { x: 0.5, y: 0.5, scale: 0.3 };

  /* ---------- Designer ---------- */
  const D = {
    shape: 'round',
    ink: '#1d4ed8',
    top: '',
    line1: '',
    line2: '',
    bottom: '',
    dateOn: true,
    date: new Date().toISOString().slice(0, 10),
    logo: null,
    double: true,
  };
  const controls = {
    shape: 'd-shape',
    ink: 'd-ink',
    top: 'd-top',
    line1: 'd-line1',
    line2: 'd-line2',
    bottom: 'd-bottom',
    date: 'd-date',
  };

  function esc(s) {
    return (s || '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/"/g, '&quot;');
  }

  function fmtDate(iso) {
    if (!iso) return '';
    const d = new Date(iso + 'T00:00:00');
    const months = ['JAN', 'FEB', 'MAR', 'APR', 'MAY', 'JUN', 'JUL', 'AUG', 'SEP', 'OCT', 'NOV', 'DEC'];
    return `${String(d.getDate()).padStart(2, '0')} ${months[d.getMonth()]} ${d.getFullYear()}`;
  }

  function stampSVG() {
    const ink = D.ink,
      S = 400,
      cx = 200,
      cy = 200;
    let borders = '',
      topPath = '',
      bottomPath = '',
      straightTop = '',
      straightBottom = '';
    if (D.shape === 'round') {
      borders =
        `<circle cx="200" cy="200" r="192" fill="none" stroke="${ink}" stroke-width="8"/>` +
        (D.double
          ? `<circle cx="200" cy="200" r="176" fill="none" stroke="${ink}" stroke-width="3"/>`
          : '');
      topPath = 'M 52 200 A 148 148 0 0 1 348 200';
      bottomPath = 'M 60 200 A 140 140 0 0 0 340 200';
    } else if (D.shape === 'oval') {
      borders =
        `<ellipse cx="200" cy="200" rx="192" ry="132" fill="none" stroke="${ink}" stroke-width="8"/>` +
        (D.double
          ? `<ellipse cx="200" cy="200" rx="176" ry="116" fill="none" stroke="${ink}" stroke-width="3"/>`
          : '');
      topPath = 'M 56 200 A 144 88 0 0 1 344 200';
      bottomPath = 'M 64 200 A 136 80 0 0 0 336 200';
    } else {
      borders =
        `<rect x="12" y="76" width="376" height="248" fill="none" stroke="${ink}" stroke-width="8" rx="10"/>` +
        (D.double
          ? `<rect x="26" y="90" width="348" height="220" fill="none" stroke="${ink}" stroke-width="3" rx="6"/>`
          : '');
      straightTop = `<text x="200" y="128" text-anchor="middle" fill="${ink}" font-size="24" font-weight="bold" font-family="Georgia, serif" letter-spacing="2">${esc(D.top)}</text>`;
      straightBottom = `<text x="200" y="296" text-anchor="middle" fill="${ink}" font-size="20" font-weight="bold" font-family="Georgia, serif" letter-spacing="2">${esc(D.bottom)}</text>`;
    }
    const arcs =
      D.shape === 'rect'
        ? straightTop + straightBottom
        : `
      <defs><path id="tp" d="${topPath}"/><path id="bp" d="${bottomPath}"/></defs>
      <text fill="${ink}" font-size="26" font-weight="bold" font-family="Georgia, serif" letter-spacing="3">
        <textPath href="#tp" startOffset="50%" text-anchor="middle">${esc(D.top)}</textPath></text>
      <text fill="${ink}" font-size="22" font-weight="bold" font-family="Georgia, serif" letter-spacing="3">
        <textPath href="#bp" startOffset="50%" text-anchor="middle">${esc(D.bottom)}</textPath></text>`;
    const logo = D.logo
      ? `<image href="${D.logo}" x="152" y="108" width="96" height="96" opacity="0.9" preserveAspectRatio="xMidYMid meet"/>`
      : '';
    const centreY = D.logo ? 232 : 178;
    const centre = `
      ${D.line1 ? `<text x="200" y="${centreY}" text-anchor="middle" fill="${ink}" font-size="30" font-weight="bold" font-family="Georgia, serif">${esc(D.line1)}</text>` : ''}
      ${D.line2 ? `<text x="200" y="${centreY + 28}" text-anchor="middle" fill="${ink}" font-size="20" font-family="Georgia, serif">${esc(D.line2)}</text>` : ''}
      ${D.dateOn ? `<text x="200" y="${centreY + (D.line2 ? 56 : 30)}" text-anchor="middle" fill="${ink}" font-size="19" font-weight="bold" font-family="Georgia, serif" letter-spacing="1">${fmtDate(D.date)}</text>` : ''}`;
    return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${S} ${S}" width="${S}" height="${S}">
      <g opacity="0.92">${borders}${arcs}${logo}${centre}</g></svg>`;
  }

  let pngDirty = true;
  function renderStamp() {
    const preview = $('stamp-preview');
    if (preview) preview.innerHTML = stampSVG();
    pngDirty = true;
    const overlay = $('stamp-overlay');
    if (overlay && placementActive) {
      overlay.src = 'data:image/svg+xml;charset=utf-8,' + encodeURIComponent(stampSVG());
    }
    try {
      localStorage.setItem('printpadi-stamp', JSON.stringify(D));
    } catch (e) {}
  }

  function stampToPNG() {
    return new Promise((resolve, reject) => {
      const img = new Image();
      const svg = stampSVG();
      img.onload = () => {
        const c = document.createElement('canvas');
        c.width = 800;
        c.height = 800;
        c.getContext('2d').drawImage(img, 0, 0, 800, 800);
        resolve(c.toDataURL('image/png'));
      };
      img.onerror = reject;
      img.src = 'data:image/svg+xml;charset=utf-8,' + encodeURIComponent(svg);
    });
  }

  // wire controls
  for (const [key, id] of Object.entries(controls)) {
    const el = $(id);
    if (el) el.addEventListener('input', () => {
      D[key] = $(id).value;
      renderStamp();
    });
  }
  if ($('d-date-on'))
    $('d-date-on').addEventListener('change', () => {
      D.dateOn = $('d-date-on').checked;
      renderStamp();
    });
  if ($('d-double'))
    $('d-double').addEventListener('change', () => {
      D.double = $('d-double').checked;
      renderStamp();
    });
  if ($('d-logo'))
    $('d-logo').addEventListener('change', () => {
      const f = $('d-logo').files[0];
      if (!f) {
        D.logo = null;
        renderStamp();
        return;
      }
      const r = new FileReader();
      r.onload = () => {
        D.logo = r.result;
        renderStamp();
      };
      r.readAsDataURL(f);
    });

  // restore saved design
  try {
    const saved = JSON.parse(localStorage.getItem('printpadi-stamp') || 'null');
    if (saved) Object.assign(D, saved, { date: D.date }); // date always defaults to today
  } catch (e) {}
  for (const [key, id] of Object.entries(controls)) {
    if ($(id)) $(id).value = D[key] || (key === 'date' ? D.date : '');
  }
  if ($('d-date-on')) $('d-date-on').checked = D.dateOn;
  if ($('d-double')) $('d-double').checked = D.double;
  renderStamp();

  /* ---------- Placement ---------- */
  async function loadDocument(source) {
    try {
      pdfDoc = await pdfjsLib.getDocument(source).promise;
    } catch (e) {
      alert("Couldn't open that PDF — if it has a password, unlock it first with the Unlock tool.");
      return;
    }
    $('placement').classList.remove('hidden');
    placementActive = true;
    const strip = $('thumb-strip');
    strip.innerHTML = '';
    const n = Math.min(pdfDoc.numPages, 40);
    for (let p = 1; p <= n; p++) {
      const page = await pdfDoc.getPage(p);
      const vp = page.getViewport({ scale: 64 / page.getViewport({ scale: 1 }).width });
      const c = document.createElement('canvas');
      c.width = vp.width;
      c.height = vp.height;
      await page.render({ canvasContext: c.getContext('2d'), viewport: vp }).promise;
      const b = document.createElement('button');
      b.type = 'button';
      b.className = 'shrink-0 rounded border-2 ' + (p === 1 ? 'border-brand-600' : 'border-slate-200');
      b.dataset.page = p;
      b.appendChild(c);
      b.addEventListener('click', () => selectPage(p));
      strip.appendChild(b);
    }
    selectPage(1);
  }

  async function selectPage(p) {
    currentPage = p;
    const posPage = field('posPageId', 'pos-page');
    if (posPage) posPage.value = p;
    document.querySelectorAll('#thumb-strip button').forEach(
      (b) =>
        (b.className =
          'shrink-0 rounded border-2 ' + (+b.dataset.page === p ? 'border-brand-600' : 'border-slate-200'))
    );
    const page = await pdfDoc.getPage(p);
    const holderWidth = $('page-holder').clientWidth || 400;
    const vp = page.getViewport({ scale: (holderWidth * 2) / page.getViewport({ scale: 1 }).width });
    const canvas = $('page-canvas');
    canvas.width = vp.width;
    canvas.height = vp.height;
    await page.render({ canvasContext: canvas.getContext('2d'), viewport: vp }).promise;
    $('stamp-overlay').src = 'data:image/svg+xml;charset=utf-8,' + encodeURIComponent(stampSVG());
    positionOverlay();
  }

  function positionOverlay() {
    const holder = $('page-holder');
    const overlay = $('stamp-overlay');
    const w = holder.clientWidth * pos.scale;
    overlay.style.width = w + 'px';
    overlay.style.left = pos.x * holder.clientWidth - w / 2 + 'px';
    overlay.style.top = pos.y * holder.clientHeight - w / 2 + 'px';
    const posX = field('posXId', 'pos-x');
    const posY = field('posYId', 'pos-y');
    const posScale = field('posScaleId', 'pos-scale');
    if (posX) posX.value = pos.x.toFixed(4);
    if (posY) posY.value = pos.y.toFixed(4);
    if (posScale) posScale.value = pos.scale.toFixed(4);
  }

  let dragging = false;
  if ($('page-holder')) {
    $('page-holder').addEventListener('pointerdown', (e) => {
      dragging = true;
      movePointer(e);
    });
  }
  window.addEventListener('pointermove', (e) => {
    if (dragging) movePointer(e);
  });
  window.addEventListener('pointerup', () => {
    dragging = false;
  });
  function movePointer(e) {
    const r = $('page-holder').getBoundingClientRect();
    pos.x = Math.min(1, Math.max(0, (e.clientX - r.left) / r.width));
    pos.y = Math.min(1, Math.max(0, (e.clientY - r.top) / r.height));
    positionOverlay();
    e.preventDefault();
  }
  if ($('size-slider'))
    $('size-slider').addEventListener('input', () => {
      pos.scale = $('size-slider').value / 100;
      positionOverlay();
    });

  function resolveFileInput() {
    if (cfg.fileInputSelector) {
      const el = document.querySelector(cfg.fileInputSelector);
      if (el) return el;
    }
    return document.querySelector('#stamp-form input[type=file], form#stamp-form input[type=file]');
  }
  const fileInput = resolveFileInput();
  if (fileInput)
    fileInput.addEventListener('change', () => {
      if (fileInput.files.length) loadDocument(URL.createObjectURL(fileInput.files[0]));
    });
  if (cfg.draftUrl) {
    loadDocument(cfg.draftUrl);
  }

  /* ---------- Submit: bake the PNG first ----------
     JSF needs the commandButton as request source, so we re-click the
     submit control after baking (native form.submit() drops the action). */
  const form = byId(cfg.formId || 'stamp-form') || document.querySelector('form');
  let baking = false;
  if (form) {
    form.addEventListener('submit', async (e) => {
      const stampPng = field('stampPngId', 'stamp-png');
      // Second pass: PNG already baked — let JSF post through with the button source
      if (stampPng && stampPng.value && !pngDirty) return;
      if (baking) return;
      e.preventDefault();
      e.stopPropagation();
      if (!D.top && !D.line1 && !D.bottom && !D.logo) {
        alert('Design your stamp first — add some text.');
        return;
      }
      try {
        baking = true;
        if (stampPng) stampPng.value = await stampToPNG();
        pngDirty = false;
        const submitBtn =
          byId('stamp-form:stamp-submit') ||
          form.querySelector('input[type=submit], button[type=submit]');
        if (submitBtn) {
          submitBtn.click();
        } else {
          HTMLFormElement.prototype.submit.call(form);
        }
      } catch (err) {
        alert('Could not render the stamp — try removing the logo image.');
      } finally {
        baking = false;
      }
    });
  }
})();
