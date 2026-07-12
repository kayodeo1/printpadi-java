package com.printpadi.dashboard;

import jakarta.inject.Inject;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Guards every {@code /dashboard/*} page except login. Annotation-only — do not
 * register in web.xml.
 */
@WebFilter(urlPatterns = "/dashboard/*")
public class DashboardAuthFilter implements Filter {

    @Inject
    private DashboardAuth auth;

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String path = req.getRequestURI();
        String ctx = req.getContextPath() == null ? "" : req.getContextPath();
        String relative = path.startsWith(ctx) ? path.substring(ctx.length()) : path;

        if (isPublic(relative)) {
            chain.doFilter(request, response);
            return;
        }

        if (isAuthenticated(req)) {
            chain.doFilter(request, response);
            return;
        }

        resp.sendRedirect(ctx + "/dashboard/login.xhtml");
    }

    /** Login page (and static-looking resources under dashboard if any). */
    static boolean isPublic(String relativePath) {
        if (relativePath == null) {
            return false;
        }
        String p = relativePath;
        int q = p.indexOf('?');
        if (q >= 0) {
            p = p.substring(0, q);
        }
        return p.equals("/dashboard/login.xhtml")
                || p.equals("/dashboard/login")
                || p.endsWith("/dashboard/login.xhtml");
    }

    private boolean isAuthenticated(HttpServletRequest req) {
        if (auth != null && auth.isLoggedIn()) {
            return true;
        }
        // Fallback: session flag (helps when CDI injection into filters is unavailable)
        HttpSession session = req.getSession(false);
        if (session == null) {
            return false;
        }
        Object flag = session.getAttribute("dashboardLoggedIn");
        return Boolean.TRUE.equals(flag);
    }

    /**
     * Pure path check for unit tests.
     */
    public static boolean requiresAuth(String relativePath) {
        return !isPublic(relativePath);
    }
}
