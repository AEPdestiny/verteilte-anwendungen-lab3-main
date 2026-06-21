package de.berlin.htw.boundary.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class Item {

    @Size(max = 255, message = "Artikelname darf nicht länger als 255 Zeichen sein")
    private String productName;

    @Pattern(regexp = "\\d-\\d-\\d-\\d-\\d-\\d", //ziffer mit bindestrich sechsmal hintereinander
            message = "Artikelnummer muss aus 6 Zahlen bestehen, getrennt durch Bindestriche (z.B. 1-2-3-4-5-6)")
    private String productId;

    @NotNull //Anzahl darf nicht fehlen.
    private Integer count;

    @NotNull //preis muss gesetzt sein
    @DecimalMin(value = "10.0", message = "Preis muss mindestens 10 Euro sein")
    @DecimalMax(value = "100.0", message = "Preis darf maximal 100 Euro sein")
    private Float price;

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public String getProductId() { return productId; }
    public void setProductId(String productId) { this.productId = productId; }
    public Integer getCount() { return count; }
    public void setCount(Integer count) { this.count = count; }
    public Float getPrice() { return price; }
    public void setPrice(Float price) { this.price = price; }
}