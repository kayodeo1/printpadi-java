package com.printpadi.dashboard;

import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpSession;

/** Owner login form for dashboard/login.xhtml. */
@Named("loginBean")
@RequestScoped
public class LoginBean {

    @Inject
    private DashboardAuth auth;

    public String login() {
        if (auth.login()) {
            FacesContext fc = FacesContext.getCurrentInstance();
            if (fc != null) {
                HttpSession session = (HttpSession) fc.getExternalContext().getSession(true);
                session.setAttribute("dashboardLoggedIn", Boolean.TRUE);
            }
            return "/dashboard/queue.xhtml?faces-redirect=true";
        }
        return null;
    }

    public String logout() {
        auth.logout();
        FacesContext fc = FacesContext.getCurrentInstance();
        if (fc != null) {
            HttpSession session = (HttpSession) fc.getExternalContext().getSession(false);
            if (session != null) {
                session.removeAttribute("dashboardLoggedIn");
            }
        }
        return "/dashboard/login.xhtml?faces-redirect=true";
    }
}
