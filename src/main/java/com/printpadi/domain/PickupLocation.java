package com.printpadi.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

/** Port of core.models.PickupLocation — a place customers can collect their order. */
@Entity
@Table(name = "pickup_location")
public class PickupLocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false, length = 200)
    private String address;

    /** Opening hours shown to customers, e.g. "Mon–Sat 9am–6pm". */
    @Column(nullable = false, length = 120)
    private String hours;

    @Column(nullable = false)
    private boolean active = true;

    public PickupLocation() {
    }

    public PickupLocation(String name, String address, String hours) {
        this.name = name;
        this.address = address;
        this.hours = hours;
    }

    /** Port of the {@code details} property. */
    @Transient
    public String getDetails() {
        return name + " — " + address + " (" + hours + ")";
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getHours() {
        return hours;
    }

    public void setHours(String hours) {
        this.hours = hours;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
