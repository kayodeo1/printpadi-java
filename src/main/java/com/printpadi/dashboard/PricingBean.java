package com.printpadi.dashboard;

import com.printpadi.domain.PricingRate;
import com.printpadi.domain.VolumeDiscount;
import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Port of dashboard pricing view (rates + volume discounts formsets). */
@Named("pricingBean")
@ViewScoped
public class PricingBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @Inject
    private DashboardRepository repository;

    private List<PricingRate> rates = new ArrayList<>();
    private List<VolumeDiscount> volumes = new ArrayList<>();
    private VolumeDiscount newVolume = emptyVolume();

    @PostConstruct
    void init() {
        reload();
    }

    private void reload() {
        rates = new ArrayList<>(repository.allRates());
        volumes = new ArrayList<>(repository.allVolumes());
        newVolume = emptyVolume();
    }

    private static VolumeDiscount emptyVolume() {
        VolumeDiscount v = new VolumeDiscount();
        v.setMinPages(0);
        v.setPercent(BigDecimal.ZERO);
        v.setActive(true);
        return v;
    }

    public String saveRates() {
        for (PricingRate r : rates) {
            repository.mergeRate(r);
        }
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO, "Prices saved.", null));
        return "/dashboard/pricing.xhtml?faces-redirect=true";
    }

    public String saveVolumes() {
        for (VolumeDiscount v : volumes) {
            repository.mergeVolume(v);
        }
        if (newVolume.getMinPages() > 0
                || (newVolume.getPercent() != null && newVolume.getPercent().signum() != 0)) {
            repository.persistVolume(newVolume);
        }
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO, "Bulk discounts saved.", null));
        return "/dashboard/pricing.xhtml?faces-redirect=true";
    }

    public String rateLabel(PricingRate r) {
        if (r == null) {
            return "";
        }
        return r.getPaperSize().getLabel() + " · " + r.getColor().getLabel() + " · " + r.getSides().getLabel();
    }

    public List<PricingRate> getRates() {
        return rates;
    }

    public List<VolumeDiscount> getVolumes() {
        return volumes;
    }

    public VolumeDiscount getNewVolume() {
        return newVolume;
    }

    public void setNewVolume(VolumeDiscount newVolume) {
        this.newVolume = newVolume;
    }
}
