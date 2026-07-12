/* File-list preview for tools/tool.xhtml (ported from tools/tool.html). */
(function () {
  function findFileInput() {
    return document.querySelector('#toolForm input[type=file], form#toolForm input[type=file], input[type=file]');
  }
  const list = document.getElementById('file-list');
  const input = findFileInput();
  if (!input || !list) return;
  input.addEventListener('change', () => {
    list.innerHTML = '';
    [...input.files].forEach((f) => {
      const li = document.createElement('li');
      li.className = 'flex justify-between gap-3 bg-slate-50 rounded-lg px-3 py-2';
      li.innerHTML =
        `<span class="truncate">${f.name}</span><span class="text-slate-400 shrink-0">${(f.size / 1048576).toFixed(1)} MB</span>`;
      list.appendChild(li);
    });
  });
})();
