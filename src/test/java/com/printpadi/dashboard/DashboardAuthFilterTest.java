package com.printpadi.dashboard;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DashboardAuthFilterTest {

    @Test
    void loginPageIsPublic() {
        assertTrue(DashboardAuthFilter.isPublic("/dashboard/login.xhtml"));
        assertTrue(DashboardAuthFilter.isPublic("/dashboard/login"));
        assertFalse(DashboardAuthFilter.requiresAuth("/dashboard/login.xhtml"));
    }

    @Test
    void queueRequiresAuth() {
        assertTrue(DashboardAuthFilter.requiresAuth("/dashboard/queue.xhtml"));
        assertTrue(DashboardAuthFilter.requiresAuth("/dashboard/settings.xhtml"));
        assertTrue(DashboardAuthFilter.requiresAuth("/dashboard/pricing.xhtml"));
        assertFalse(DashboardAuthFilter.isPublic("/dashboard/queue.xhtml"));
    }

    @Test
    void stripsQueryString() {
        assertTrue(DashboardAuthFilter.isPublic("/dashboard/login.xhtml?next=/x"));
        assertTrue(DashboardAuthFilter.requiresAuth("/dashboard/queue.xhtml?tab=active"));
    }

    @Test
    void credentialsMatchUsesDefaultsWhenEnvUnset() {
        assertTrue(DashboardAuth.credentialsMatch(
                DashboardAuth.DEFAULT_USERNAME,
                DashboardAuth.DEFAULT_PASSWORD,
                DashboardAuth.DEFAULT_USERNAME,
                DashboardAuth.DEFAULT_PASSWORD));
        assertFalse(DashboardAuth.credentialsMatch(
                "admin", "wrong",
                DashboardAuth.DEFAULT_USERNAME,
                DashboardAuth.DEFAULT_PASSWORD));
    }

    @Test
    void authBeanLoginLogout() {
        DashboardAuth auth = new DashboardAuth();
        auth.setUsername(DashboardAuth.DEFAULT_USERNAME);
        auth.setPassword(DashboardAuth.DEFAULT_PASSWORD);
        assertTrue(auth.login());
        assertTrue(auth.isLoggedIn());
        auth.logout();
        assertFalse(auth.isLoggedIn());
    }

    @Test
    void authBeanRejectsBadPassword() {
        DashboardAuth auth = new DashboardAuth();
        auth.setUsername("admin");
        auth.setPassword("nope");
        assertFalse(auth.login());
        assertFalse(auth.isLoggedIn());
        assertEqualsMessage(auth.getError());
    }

    private static void assertEqualsMessage(String error) {
        assertTrue(error != null && error.contains("Wrong username"));
    }
}
