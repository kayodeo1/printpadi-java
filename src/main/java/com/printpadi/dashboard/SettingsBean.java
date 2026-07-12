package com.printpadi.dashboard;

import com.printpadi.domain.SiteSetting;
import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import java.io.Serializable;
import java.math.BigDecimal;

/** Port of dashboard settings_view. Saving invalidates SiteSettingsLoader cache. */
@Named("settingsBean")
@ViewScoped
public class SettingsBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @Inject
    private DashboardRepository repository;

    private String businessName;
    private BigDecimal serviceChargePercent;
    private String contactPhone;
    private String notifyEmail;
    private boolean ordersOpen;

    @PostConstruct
    void init() {
        SiteSetting s = repository.loadSettings();
        businessName = s.getBusinessName();
        serviceChargePercent = s.getServiceChargePercent();
        contactPhone = s.getContactPhone();
        notifyEmail = s.getNotifyEmail();
        ordersOpen = s.isOrdersOpen();
    }

    public String save() {
        SiteSetting s = repository.loadSettings();
        s.setBusinessName(businessName);
        s.setServiceChargePercent(serviceChargePercent);
        s.setContactPhone(contactPhone);
        s.setNotifyEmail(notifyEmail);
        s.setOrdersOpen(ordersOpen);
        repository.saveSettings(s); // invalidates cache via SiteSettingsLoader
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO, "Settings saved.", null));
        return "/dashboard/settings.xhtml?faces-redirect=true";
    }

    public String getBusinessName() {
        return businessName;
    }

    public void setBusinessName(String businessName) {
        this.businessName = businessName;
    }

    public BigDecimal getServiceChargePercent() {
        return serviceChargePercent;
    }

    public void setServiceChargePercent(BigDecimal serviceChargePercent) {
        this.serviceChargePercent = serviceChargePercent;
    }

    public String getContactPhone() {
        return contactPhone;
    }

    public void setContactPhone(String contactPhone) {
        this.contactPhone = contactPhone;
    }

    public String getNotifyEmail() {
        return notifyEmail;
    }

    public void setNotifyEmail(String notifyEmail) {
        this.notifyEmail = notifyEmail;
    }

    public boolean isOrdersOpen() {
        return ordersOpen;
    }

    public void setOrdersOpen(boolean ordersOpen) {
        this.ordersOpen = ordersOpen;
    }
}
