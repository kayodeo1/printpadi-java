/**
 * Show delivery vs pickup panels based on fulfillment radio — ported from
 * templates/printing/checkout.html inline script.
 */
(function () {
  function syncPanels() {
    const value =
      document.querySelector('input[name="fulfillment"]:checked')?.value || 'pickup';
    document.querySelectorAll('[data-fulfillment-panel]').forEach((el) => {
      el.classList.toggle('hidden', el.dataset.fulfillmentPanel !== value);
    });
  }
  document.querySelectorAll('input[name="fulfillment"]').forEach((r) =>
    r.addEventListener('change', syncPanels)
  );
  syncPanels();
})();
