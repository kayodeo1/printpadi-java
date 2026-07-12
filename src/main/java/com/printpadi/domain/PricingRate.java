package com.printpadi.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;

/**
 * Port of printing.models.PricingRate — per-page price for a combination of print
 * options. Rates exist only for bw/color; a "mixed" job is priced from those two.
 */
@Entity
@Table(name = "pricing_rate",
        uniqueConstraints = @UniqueConstraint(columnNames = {"color", "paper_size", "sides"}))
public class PricingRate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Convert(converter = ColorConverter.class)
    @Column(name = "color", nullable = false, length = 10)
    private Color color;

    @Convert(converter = PaperSizeConverter.class)
    @Column(name = "paper_size", nullable = false, length = 10)
    private PaperSize paperSize;

    @Convert(converter = SidesConverter.class)
    @Column(name = "sides", nullable = false, length = 10)
    private Sides sides;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal pricePerPage;

    @Column(nullable = false)
    private boolean active = true;

    public PricingRate() {
    }

    public PricingRate(Color color, PaperSize paperSize, Sides sides, BigDecimal pricePerPage) {
        this.color = color;
        this.paperSize = paperSize;
        this.sides = sides;
        this.pricePerPage = pricePerPage;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Color getColor() {
        return color;
    }

    public void setColor(Color color) {
        this.color = color;
    }

    public PaperSize getPaperSize() {
        return paperSize;
    }

    public void setPaperSize(PaperSize paperSize) {
        this.paperSize = paperSize;
    }

    public Sides getSides() {
        return sides;
    }

    public void setSides(Sides sides) {
        this.sides = sides;
    }

    public BigDecimal getPricePerPage() {
        return pricePerPage;
    }

    public void setPricePerPage(BigDecimal pricePerPage) {
        this.pricePerPage = pricePerPage;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
