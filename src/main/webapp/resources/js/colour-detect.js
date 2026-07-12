/**
 * Client-side colour-page detection — ported from templates/printing/options.html.
 * A page "looks coloured" if enough sampled pixels have channels that differ.
 */
function canvasIsColoured(canvas) {
  const s = document.createElement('canvas');
  const w = 48, h = Math.max(1, Math.round(canvas.height * (48 / canvas.width)));
  s.width = w;
  s.height = h;
  s.getContext('2d').drawImage(canvas, 0, 0, w, h);
  const d = s.getContext('2d').getImageData(0, 0, w, h).data;
  let coloured = 0;
  for (let i = 0; i < d.length; i += 4) {
    const r = d[i], g = d[i + 1], b = d[i + 2];
    if (Math.max(Math.abs(r - g), Math.abs(r - b), Math.abs(g - b)) > 32) coloured++;
  }
  return coloured / (d.length / 4) > 0.005;
}
