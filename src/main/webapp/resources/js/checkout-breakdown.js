/**
 * Live checkout breakdown — replaces Django htmx POST to printing:breakdown.
 * POSTs fulfillment/zone/pickup/coupon to /api/print/breakdown and fills #breakdown.
 *
 * Expects: window.PRINTPADI = { contextPath: '...' } (optional).
 */
(function () {
  const breakdownEl = document.getElementById('breakdown');
  const form = document.getElementById('checkout-form');
  if (!breakdownEl || !form) return;

  const ctx = (window.PRINTPADI && window.PRINTPADI.contextPath) || '';
  const url = ctx + '/api/print/breakdown';

  function escapeHtml(s) {
    return String(s == null ? '' : s)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  function money(display) {
    return '₦' + escapeHtml(display);
  }

  function render(data) {
    if (data.error) {
      breakdownEl.innerHTML =
        `<div class="rounded-lg bg-amber-50 border border-amber-200 text-amber-800 px-3 py-2 text-xs font-medium">${escapeHtml(data.error)}</div>`;
      return;
    }
    const q = data.quote;
    if (!q) return;

    let html = '<div class="text-sm space-y-1">';
    html += `<div class="flex justify-between"><span>Printing</span><span>${money(q.subtotalDisplay)}</span></div>`;

    const discount = parseFloat(q.discount || '0');
    if (discount) {
      html +=
        `<div class="flex justify-between text-brand-700 font-semibold">` +
        `<span>${escapeHtml(q.discountLabel)}</span>` +
        `<span>−${money(q.discountDisplay)}</span></div>`;
    }

    const fee = parseFloat(q.serviceFee || '0');
    if (fee) {
      html +=
        `<div class="flex justify-between text-slate-500"><span>Service charge</span>` +
        `<span>${money(q.serviceFeeDisplay)}</span></div>`;
    }

    html +=
      `<div class="flex justify-between text-slate-500"><span>Delivery</span>` +
      `<span>${money(q.deliveryFeeDisplay)}</span></div>`;
    html +=
      `<div class="flex justify-between font-extrabold text-lg border-t border-slate-200 pt-2 mt-2">` +
      `<span>Total</span><span>${money(q.totalDisplay)}</span></div>`;

    if (q.couponError) {
      html +=
        `<div class="rounded-lg bg-amber-50 border border-amber-200 text-amber-800 px-3 py-2 text-xs font-medium">` +
        `${escapeHtml(q.couponError)}</div>`;
    } else if (q.couponCode) {
      html +=
        `<div class="text-xs text-brand-700 font-semibold">Coupon ${escapeHtml(q.couponCode)} applied 🎉</div>`;
    }
    html += '</div>';
    breakdownEl.innerHTML = html;
  }

  function fieldValue(name) {
    const el = form.querySelector(`[name="${name}"]`);
    if (!el) return '';
    if (el.type === 'radio') {
      const checked = form.querySelector(`input[name="${name}"]:checked`);
      return checked ? checked.value : '';
    }
    return el.value || '';
  }

  let timer = null;
  function refresh() {
    clearTimeout(timer);
    timer = setTimeout(async () => {
      try {
        const body = new URLSearchParams();
        body.set('fulfillment', fieldValue('fulfillment') || 'pickup');
        body.set('zone', fieldValue('zone'));
        body.set('pickup', fieldValue('pickup'));
        body.set('coupon_code', fieldValue('coupon_code'));
        const res = await fetch(url, {
          method: 'POST',
          headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
          body: body.toString(),
          credentials: 'same-origin',
        });
        if (!res.ok) {
          const text = await res.text();
          render({ error: text || 'Session expired.' });
          return;
        }
        render(await res.json());
      } catch (e) {
        render({ error: 'Could not update price.' });
      }
    }, 300);
  }

  form.addEventListener('change', refresh);
  const coupon = form.querySelector('input[name="coupon_code"]');
  if (coupon) {
    coupon.addEventListener('keyup', () => {
      clearTimeout(timer);
      timer = setTimeout(refresh, 500);
    });
  }
})();
