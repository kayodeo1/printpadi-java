package com.printpadi.web;

import com.printpadi.domain.SiteSetting;
import com.printpadi.domain.SiteSettingsLoader;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.RequestScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import jakarta.inject.Named;

/**
 * Exposes the cached {@link SiteSetting} row to Facelets/EL as {@code #{siteSettings}}
 * — the shared template ({@code base.xhtml}) and every page reference it (Django's
 * {@code site} context processor). Request-scoped so a mid-session settings change is
 * picked up on the next request (subject to the loader's 5-minute cache).
 */
@ApplicationScoped
public class SiteSettingsProducer {

    @Inject
    private SiteSettingsLoader loader;

    @Produces
    @Named("siteSettings")
    @RequestScoped
    public SiteSetting siteSettings() {
        return loader.load();
    }
}
