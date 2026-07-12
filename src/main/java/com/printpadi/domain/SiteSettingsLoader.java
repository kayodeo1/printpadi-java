package com.printpadi.domain;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;

/**
 * Port of core.models.SiteSetting.load() — the singleton settings row cached for
 * 5 minutes and invalidated on save. Django caches via the shared cache; here we
 * keep an in-process cached reference with a TTL (the whole app is one JVM).
 *
 * <p>The row is pinned to id=1, matching Django's {@code get_or_create(pk=1)}.
 */
@ApplicationScoped
public class SiteSettingsLoader {

    static final long TTL_MILLIS = 5 * 60 * 1000L; // Django caches for 300s

    @PersistenceContext(unitName = "printpadi")
    private EntityManager em;

    private volatile SiteSetting cached;
    private volatile long cachedAtMillis;

    /** Cached — this runs on effectively every request via the JSF/JAX-RS layer. */
    @Transactional
    public SiteSetting load() {
        SiteSetting current = cached;
        if (current != null && (now() - cachedAtMillis) < TTL_MILLIS) {
            return current;
        }
        SiteSetting row = em.find(SiteSetting.class, 1L);
        if (row == null) {
            row = new SiteSetting();
            row.setId(1L);
            em.persist(row);
        }
        cached = row;
        cachedAtMillis = now();
        return row;
    }

    /**
     * Persist an edited settings row and drop the cache, mirroring
     * SiteSetting.save() deleting the cache key.
     */
    @Transactional
    public SiteSetting save(SiteSetting setting) {
        if (setting.getId() == null) {
            setting.setId(1L);
        }
        SiteSetting merged = em.merge(setting);
        invalidate();
        return merged;
    }

    /** Drop the cached row so the next load() re-reads from the database. */
    public void invalidate() {
        cached = null;
        cachedAtMillis = 0L;
    }

    long now() {
        return System.currentTimeMillis();
    }
}
