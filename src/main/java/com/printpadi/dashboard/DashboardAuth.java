package com.printpadi.dashboard;

import jakarta.enterprise.context.SessionScoped;
import jakarta.inject.Named;

import java.io.Serializable;
import java.util.Objects;

/**
 * Session auth for the owner dashboard. Credentials from env
 * {@code DASHBOARD_USERNAME} / {@code DASHBOARD_PASSWORD}
 * (defaults {@code admin} / {@code admin12345} for local dev when unset).
 */
@Named("dashboardAuth")
@SessionScoped
public class DashboardAuth implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String DEFAULT_USERNAME = "admin";
    public static final String DEFAULT_PASSWORD = "admin12345";

    private boolean loggedIn;
    private String username = "";
    private String password = "";
    private String error;

    public boolean login() {
        error = null;
        String expectedUser = envOr("DASHBOARD_USERNAME", DEFAULT_USERNAME);
        String expectedPass = envOr("DASHBOARD_PASSWORD", DEFAULT_PASSWORD);
        if (Objects.equals(username, expectedUser) && Objects.equals(password, expectedPass)) {
            loggedIn = true;
            password = "";
            return true;
        }
        loggedIn = false;
        error = "Wrong username or password.";
        password = "";
        return false;
    }

    public void logout() {
        loggedIn = false;
        username = "";
        password = "";
        error = null;
    }

    public boolean isLoggedIn() {
        return loggedIn;
    }

    /** Package-visible for unit tests / filter logic. */
    void setLoggedIn(boolean loggedIn) {
        this.loggedIn = loggedIn;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getError() {
        return error;
    }

    public static String envOr(String key, String defaultValue) {
        String v = System.getenv(key);
        if (v == null || v.isBlank()) {
            return defaultValue;
        }
        return v;
    }

    /**
     * Pure credential check used by tests (and filter helpers).
     */
    public static boolean credentialsMatch(String user, String pass, String expectedUser, String expectedPass) {
        return Objects.equals(user, expectedUser) && Objects.equals(pass, expectedPass);
    }
}
