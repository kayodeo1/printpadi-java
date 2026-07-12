/**
 * Upload page helpers — file list + XHR progress bar.
 * Ported from templates/printing/upload.html; adapted for PrimeFaces file input.
 */
(function () {
  function findFileInput() {
    return document.querySelector(
      '#upload-form input[type=file], form#upload-form input[type=file], #file-input input[type=file], input[type=file]'
    );
  }

  const list = document.getElementById('file-list');
  const input = findFileInput();
  if (input && list) {
    input.addEventListener('change', () => {
      list.innerHTML = '';
      [...input.files].forEach((f) => {
        const li = document.createElement('li');
        li.className = 'flex justify-between gap-3 bg-slate-50 rounded-lg px-3 py-2';
        const mb = (f.size / 1048576).toFixed(1);
        li.innerHTML =
          `<span class="truncate">${f.name}</span><span class="text-slate-400 shrink-0">${mb} MB</span>`;
        list.appendChild(li);
      });
    });
  }

  // Upload via XHR so big files show real progress; plain POST is the no-JS fallback.
  const form = document.getElementById('upload-form') || document.querySelector('form');
  if (!form) return;
  form.addEventListener('submit', (e) => {
    const fileInput = findFileInput();
    if (!window.XMLHttpRequest || !fileInput || !fileInput.files.length) return;
    e.preventDefault();
    const btn =
      document.getElementById('upload-btn') ||
      form.querySelector('[id$="upload-btn"]') ||
      form.querySelector('button[type="submit"], input[type="submit"]');
    const wrap = document.getElementById('upload-progress');
    const bar = document.getElementById('upload-bar');
    const pct = document.getElementById('upload-percent');
    if (btn) {
      btn.disabled = true;
      btn.classList.add('opacity-50');
    }
    if (wrap) wrap.classList.remove('hidden');

    const xhr = new XMLHttpRequest();
    xhr.open('POST', window.location.href);
    xhr.upload.onprogress = (ev) => {
      if (!ev.lengthComputable || !bar || !pct) return;
      const p = Math.round((ev.loaded / ev.total) * 100);
      bar.style.width = p + '%';
      pct.textContent = p < 100 ? p + '%' : 'Processing…';
    };
    xhr.onload = () => {
      if (xhr.responseURL && xhr.responseURL !== window.location.href) {
        window.location.assign(xhr.responseURL);
      } else {
        document.open();
        document.write(xhr.responseText);
        document.close();
      }
    };
    xhr.onerror = () => {
      if (btn) {
        btn.disabled = false;
        btn.classList.remove('opacity-50');
      }
      if (wrap) wrap.classList.add('hidden');
      alert('Upload failed — check your connection and try again.');
    };
    xhr.send(new FormData(form));
  });
})();
