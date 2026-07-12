package com.printpadi.web;

import jakarta.faces.application.NavigationHandler;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Small navigation/message helpers shared by the order-flow backing beans. */
final class Pages {

    private Pages() {
    }

    /** Redirect to a context-relative path (flash-keeping any queued messages). */
    static void redirect(FacesContext fc, String path) {
        try {
            fc.getExternalContext().getFlash().setKeepMessages(true);
            fc.getExternalContext().redirect(fc.getExternalContext().getRequestContextPath() + path);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Redirect to an absolute URL (e.g. the Paystack checkout page). */
    static void redirectAbsolute(FacesContext fc, String url) {
        try {
            fc.getExternalContext().redirect(url);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Render another view at the current URL — Django's render(other_template). */
    static void render(FacesContext fc, String viewId) {
        NavigationHandler nav = fc.getApplication().getNavigationHandler();
        nav.handleNavigation(fc, null, viewId);
    }

    /** 404, matching Django's Http404. */
    static void notFound(FacesContext fc) {
        try {
            fc.getExternalContext().responseSendError(404, "Not found");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        fc.responseComplete();
    }

    /** Global info banner — Django's messages.info. */
    static void info(FacesContext fc, String message) {
        fc.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO, message, null));
    }

    /** Global error banner — Django's messages.error. */
    static void error(FacesContext fc, String message) {
        fc.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, message, null));
    }

    static String urlEncode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }
}
