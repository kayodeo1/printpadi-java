package com.printpadi.dashboard;

import com.printpadi.domain.DeliveryZone;
import com.printpadi.domain.PickupLocation;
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

/**
 * Delivery zones + pickup locations editor — port of dashboard fulfillment view
 * (not the order-card status UI; that lives on the queue).
 */
@Named("fulfillmentBean")
@ViewScoped
public class FulfillmentBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @Inject
    private DashboardRepository repository;

    private List<DeliveryZone> zones = new ArrayList<>();
    private List<PickupLocation> pickups = new ArrayList<>();
    private DeliveryZone newZone = emptyZone();
    private PickupLocation newPickup = emptyPickup();

    @PostConstruct
    void init() {
        reload();
    }

    private void reload() {
        zones = new ArrayList<>(repository.allZones());
        pickups = new ArrayList<>(repository.allPickups());
        newZone = emptyZone();
        newPickup = emptyPickup();
    }

    private static DeliveryZone emptyZone() {
        DeliveryZone z = new DeliveryZone();
        z.setName("");
        z.setFee(BigDecimal.ZERO);
        z.setActive(true);
        return z;
    }

    private static PickupLocation emptyPickup() {
        PickupLocation p = new PickupLocation();
        p.setName("");
        p.setAddress("");
        p.setHours("");
        p.setActive(true);
        return p;
    }

    public String saveZones() {
        for (DeliveryZone z : zones) {
            repository.mergeZone(z);
        }
        if (newZone.getName() != null && !newZone.getName().isBlank()) {
            repository.persistZone(newZone);
        }
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO, "Delivery zones saved.", null));
        return "/dashboard/fulfillment.xhtml?faces-redirect=true";
    }

    public String savePickups() {
        for (PickupLocation p : pickups) {
            repository.mergePickup(p);
        }
        if (newPickup.getName() != null && !newPickup.getName().isBlank()) {
            repository.persistPickup(newPickup);
        }
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO, "Pickup locations saved.", null));
        return "/dashboard/fulfillment.xhtml?faces-redirect=true";
    }

    public List<DeliveryZone> getZones() {
        return zones;
    }

    public List<PickupLocation> getPickups() {
        return pickups;
    }

    public DeliveryZone getNewZone() {
        return newZone;
    }

    public void setNewZone(DeliveryZone newZone) {
        this.newZone = newZone;
    }

    public PickupLocation getNewPickup() {
        return newPickup;
    }

    public void setNewPickup(PickupLocation newPickup) {
        this.newPickup = newPickup;
    }
}
