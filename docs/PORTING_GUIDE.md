# PrintPadi Java port — conventions & source map

This repo is a full rewrite of the Django app at `/Users/mac/Desktop/cybercafe`
(read it directly — it is the behavioural spec; its CLAUDE.md documents hard-won
gotchas). Target: **Jakarta EE 10 on Apache TomEE 10 Plume** (Mojarra JSF 4.0 +
EclipseLink), PrimeFaces 15, PDFBox 3, Java 17, Maven WAR.

## Build & test

```bash
export PATH=$HOME/tools/apache-maven-3.9.16/bin:$PATH
mvn -q compile          # must always pass before you finish
mvn -q test             # JUnit 5 via surefire
```

Do NOT edit `pom.xml` without checking whether the dependency is already there;
all planned dependencies are pre-declared. If you truly need a new one, add it
with a comment saying which module needs it.

## Package layout (fixed — do not invent new top-level packages)

| Package | Contents |
|---|---|
| `com.printpadi.domain` | JPA entities + enums (port of `core/models.py`, `printing/models.py`, `tools/models.py`) |
| `com.printpadi.pricing` | Pricing engine EJB + discount logic (port of `printing/pricing.py`) |
| `com.printpadi.pdf` | PDFBox services (port of `tools/pdf_ops.py`, `printing/files.py` normalization, stamp merge) |
| `com.printpadi.payment` | Paystack client, webhook servlet, reference generation (port of `printing/paystack.py`) |
| `com.printpadi.storage` | File storage abstraction: local dir in dev, Cloudflare R2 (S3 SDK) in prod |
| `com.printpadi.mail` | Brevo SMTP email service (port of `printing/emails.py`) — async via `@Asynchronous`, 10s timeout |
| `com.printpadi.web` | JSF backing beans + flow for customer order pages (port of `printing/views.py`, `core/views.py`) |
| `com.printpadi.tools` | JSF backing beans for the 11 PDF tools + tool chaining drafts (port of `tools/views.py`, `printing/drafts.py`) |
| `com.printpadi.dashboard` | Owner dashboard backing beans + auth (port of `dashboard/views.py`) |
| `com.printpadi.config` | App-wide config: `@ConfigProperty`-style env lookup helper, constants |

Webapp layout: pages in `src/main/webapp/{print,tools,dashboard,error}/*.xhtml`,
master template `WEB-INF/templates/base.xhtml` (already written — use
`ui:composition template="/WEB-INF/templates/base.xhtml"`), static assets in
`resources/{css,js,img}`.

## Hard conventions

- **Money**: `BigDecimal` everywhere, scale 2, naira. Paystack amounts are in
  **kobo** (`amount.multiply(100)` as long) — the underpayment check in
  `mark_paid` compares kobo; preserve it exactly.
- **Entities**: Lombok is NOT used; write explicit getters/setters. IDs are
  `@GeneratedValue(strategy = IDENTITY)` Long. Timestamps `Instant` with
  `createdAt`/`updatedAt` via `@PrePersist`/`@PreUpdate`.
- **EJBs**: `@Stateless` for services, container-managed JTA transactions.
  Backing beans are CDI (`@Named` + `@ViewScoped`/`@RequestScoped`/
  `@SessionScoped` from `jakarta.faces.view` / CDI, never JSF managed-bean
  annotations).
- **Config from environment variables**, same names as the Django app
  (`PAYSTACK_SECRET_KEY`, `R2_*`, `EMAIL_*`, etc. — see
  `/Users/mac/Desktop/cybercafe/.env.example`). Missing Paystack keys in dev =
  "simulated pay" button, exactly like the Django DEBUG behaviour.
- **Client-side JS is ported, not rewritten**: pdf.js previews, colour-page
  detection, stamp designer SVG code, drag placement. Copy from the Django
  templates into `resources/js/*.js`, adapt only DOM ids/endpoints. Non-JSF
  endpoints that the JS calls (e.g. JSON pricing quotes) are JAX-RS resources
  under `/api/*` (activate with an `@ApplicationPath("/api")` class in
  `com.printpadi.config`).
- **Paystack webhook** is a plain servlet at `/webhooks/paystack` —
  HMAC-SHA512 of the raw body with the secret key, constant-time comparison.
- **Uploaded/generated files** never go in the webapp; storage service writes
  to R2 (prod) or `${user.home}/printpadi-files` (dev). Purge of order files
  24h after completion/cancellation is an EJB `@Schedule` timer (we do NOT
  port the healthz-piggyback hack).
- **Statuses, wording, prices, flows must match the Django app 1:1.** When the
  Django code and this guide disagree, the Django code wins — say so in your
  final report.
- Tests: JUnit 5 + Mockito, no container needed (test logic classes directly).
  Port the *assertions* of the relevant Django tests (`printing/tests.py`,
  `tools/tests.py`, …), not their Django plumbing.

## Source map (Django → here)

| Django file | Port to |
|---|---|
| `core/models.py` (SiteSetting cached 5 min, DeliveryZone, PickupLocation) | `domain` (+ a `@ApplicationScoped` cached loader for SiteSetting) |
| `printing/models.py` (Order, PrintJob w/ `color_pages`, Payment w/ `next_payment_reference`, Coupon, VolumeDiscount) | `domain` |
| `printing/pricing.py` | `pricing` |
| `printing/paystack.py` | `payment` |
| `printing/files.py` | `pdf` (normalization) + `storage` |
| `printing/emails.py` | `mail` |
| `printing/drafts.py` (session drafts for tool chaining) | `tools` |
| `printing/views.py` + `templates/printing/*.html` | `web` + `webapp/print/*.xhtml` |
| `tools/pdf_ops.py` | `pdf` |
| `tools/views.py` + `templates/tools/*.html` | `tools` + `webapp/tools/*.xhtml` |
| `dashboard/views.py` + `templates/dashboard/*.html` | `dashboard` + `webapp/dashboard/*.xhtml` |
| `templates/base.html` | `WEB-INF/templates/base.xhtml` (done) |

## Behavioural landmines (from production debugging — preserve these)

1. New unique Paystack reference **per payment attempt** (duplicate refs made
   payment retries impossible).
2. Reject underpaid confirmations: verify amount in kobo before marking paid.
3. Coupon uses are counted **only on successful payment**, not at apply time.
4. Volume discount vs coupon: best one wins, never both.
5. Email sending must never block a payment callback: async + 10s SMTP timeout.
6. Paystack requires an email; phone-only customers get
   `<reference>@no-email.invalid`.
7. Reopening a completed order cancels its file-purge clock.
