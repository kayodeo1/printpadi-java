package com.printpadi.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** Port of printing.models.PrintJob, including mixed-colour bookkeeping. */
@Entity
@Table(name = "print_job")
public class PrintJob {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    /** Storage key/path of the normalized file (Django FileField.name). */
    @Column(name = "file", nullable = false)
    private String file;

    @Column(nullable = false, length = 255)
    private String originalFilename;

    @Column(nullable = false)
    private int pageCount;

    @Convert(converter = ColorConverter.class)
    @Column(name = "color", nullable = false, length = 10)
    private Color color;

    @Convert(converter = PaperSizeConverter.class)
    @Column(name = "paper_size", nullable = false, length = 10)
    private PaperSize paperSize;

    @Convert(converter = SidesConverter.class)
    @Column(name = "sides", nullable = false, length = 10)
    private Sides sides;

    @Column(nullable = false)
    private int copies = 1;

    /** 1-based page numbers to print in colour (mixed mode only). */
    @Convert(converter = IntListConverter.class)
    @Column(name = "color_pages", columnDefinition = "text")
    private List<Integer> colorPages = new ArrayList<>();

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal linePrice;

    public PrintJob() {
    }

    /** Owner-facing description of how to print this job. Port of color_summary. */
    @Transient
    public String getColorSummary() {
        if (color == Color.MIXED) {
            String pages = colorPages.stream().map(String::valueOf).collect(Collectors.joining(", "));
            return "Mixed — colour pages: " + pages + "; rest B&W";
        }
        return color.getLabel();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Order getOrder() {
        return order;
    }

    public void setOrder(Order order) {
        this.order = order;
    }

    public String getFile() {
        return file;
    }

    public void setFile(String file) {
        this.file = file;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public void setOriginalFilename(String originalFilename) {
        this.originalFilename = originalFilename;
    }

    public int getPageCount() {
        return pageCount;
    }

    public void setPageCount(int pageCount) {
        this.pageCount = pageCount;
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

    public int getCopies() {
        return copies;
    }

    public void setCopies(int copies) {
        this.copies = copies;
    }

    public List<Integer> getColorPages() {
        return colorPages;
    }

    public void setColorPages(List<Integer> colorPages) {
        this.colorPages = colorPages;
    }

    public BigDecimal getLinePrice() {
        return linePrice;
    }

    public void setLinePrice(BigDecimal linePrice) {
        this.linePrice = linePrice;
    }
}
