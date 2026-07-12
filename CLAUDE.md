# PrintPadi (Java) — Jakarta EE rewrite of the Django app

Full rewrite of `/Users/mac/Desktop/cybercafe` (Django, live at
printpadi.onrender.com) into the owner's main stack: **Jakarta EE 10, EJB, JSF
(Mojarra) + PrimeFaces 15, Apache TomEE 10 Plume, PDFBox 3, Java 17, Maven**.
New repo, will deploy to a VPS. The Django app stays live until this reaches
feature parity.

- Read `docs/PORTING_GUIDE.md` first — package layout, conventions, source map,
  and the behavioural landmines that MUST be preserved.
- Build: `export PATH=$HOME/tools/apache-maven-3.9.16/bin:$PATH && mvn compile`
  (JDK 17 Corretto at /usr/bin/java). Tests: `mvn test`.
- The Django repo's CLAUDE.md documents business context and gotchas; the
  Django code is the behavioural spec.
