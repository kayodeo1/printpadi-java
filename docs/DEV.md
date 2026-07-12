# Running PrintPadi (Java) locally on TomEE

## Toolchain (this Mac)
- JDK 17 Corretto: `/Library/Java/JavaVirtualMachines/amazon-corretto-17.jdk/Contents/Home`
- Maven 3.9.16: `~/tools/apache-maven-3.9.16/bin/mvn` (not on PATH — export it)
- TomEE 10.1.5 Plume: `~/tools/apache-tomee-plume-10.1.5`

## Build & test
```bash
export PATH=$HOME/tools/apache-maven-3.9.16/bin:$PATH
mvn clean package          # 82 tests, produces target/printpadi.war
```

## Deploy to local TomEE
```bash
export JAVA_HOME=/Library/Java/JavaVirtualMachines/amazon-corretto-17.jdk/Contents/Home
export CATALINA_HOME=~/tools/apache-tomee-plume-10.1.5
export CATALINA_PID=/tmp/tomee.pid
$CATALINA_HOME/bin/catalina.sh stop 10 -force 2>/dev/null
rm -rf $CATALINA_HOME/webapps/ROOT $CATALINA_HOME/webapps/ROOT.war
cp target/printpadi.war $CATALINA_HOME/webapps/ROOT.war   # ROOT = no context prefix
DEBUG=true MAX_UPLOAD_MB=30 $CATALINA_HOME/bin/catalina.sh start
# App: http://localhost:8080/   (give the 25 MB WAR ~10s to deploy)
```
`DEBUG=true` enables the simulated-pay button (no Paystack keys needed locally),
exactly like the Django DEBUG branch.

## Local datasource (already configured in TomEE conf/tomee.xml)
```
jdbc:h2:file:${user.home}/printpadi-files/devdb;MODE=LEGACY;AUTO_SERVER=TRUE
```
- **MODE=LEGACY** — EclipseLink's H2 dialect emits `BIGINT IDENTITY`, which H2
  2.3.x only accepts in legacy mode.
- **AUTO_SERVER=TRUE** — TomEE opens two pools (JTA + an auto-created non-JTA one
  for schema generation); a plain `mem:` DB isn't shared reliably between them and
  gets dropped between EMF init and the first request. A file DB in AUTO_SERVER
  mode is shared and survives. (Do NOT add `DB_CLOSE_ON_EXIT` — H2 rejects it
  together with AUTO_SERVER.)
- Schema is auto-generated (`eclipselink.ddl-generation=create-or-extend-tables`,
  `output-mode=database` in persistence.xml). The harmless
  `Constraint "UNQ_..." already exists` warning on the 2nd+ boot is just
  create-or-extend re-running against the persisted dev file; delete
  `~/printpadi-files/devdb*.db` for a clean slate.

## Integration gotchas already fixed (do not reintroduce)
These were latent because unit tests never boot a CDI container / real DB:
1. **CDI `FileStorage` ambiguity** — `LocalFileStorage`/`R2FileStorage` are built
   by `StorageProducer` via `new`, so both are `@Vetoed`; only the producer's
   `FileStorage` is a bean. Removing `@Vetoed` breaks deploy with
   AmbiguousResolutionException.
2. **Reserved-word column** — `Coupon.value` maps to `@Column(name="discount_value")`
   (`VALUE` is reserved in H2/standard SQL). `Order` is `@Table(name="orders")`
   for the same reason.
3. **`<f:metadata>` placement** — it must be a direct child of the view, supplied
   through `<ui:define name="metadata">` (base.xhtml has the matching
   `<f:metadata><ui:insert name="metadata"/></f:metadata>`). Nesting it inside
   `<ui:define name="content">` makes JSF silently skip every `f:viewAction`
   (JSF1103) — the whole app renders but loads no data.
4. **Facelets is strict XML** — no `&nbsp;`; use `&#160;`.
5. **EL method calls with arguments don't strip `is`/`get`** — a boolean helper
   invoked as `#{bean.fooChecked(x)}` must be named `fooChecked`, not
   `isFooChecked`. Only no-arg property getters may keep the prefix.
