package com.printpadi.web;

import com.printpadi.domain.PricingRate;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

/** Port of core.views.home: the landing page's cheapest active per-page rate. */
@Named("homeBean")
@RequestScoped
public class HomeBean {

    @Inject
    private OrderFlowService orders;

    private PricingRate cheapest;

    @PostConstruct
    void init() {
        cheapest = orders.cheapestRate();
    }

    public PricingRate getCheapest() {
        return cheapest;
    }
}
