package de.berlin.htw.entity.dto;

import jakarta.persistence.*;

@Entity
@Table(name = "ORDER_ITEM")
public class OrderItemEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @ManyToOne //Viele artikel gehören zu einer bestellung
    @JoinColumn(name = "ORDER_ID", nullable = false) //FK ORDER_ID.
    private OrderEntity order;

    @Column(name = "PRODUCT_ID", nullable = false)
    private String productId;

    @Column(name = "PRODUCT_NAME")
    private String productName;

    @Column(name = "COUNT", nullable = false)
    private Integer count;

    @Column(name = "PRICE", nullable = false)
    private Float price;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public OrderEntity getOrder() { return order; }
    public void setOrder(OrderEntity order) { this.order = order; }
    public String getProductId() { return productId; }
    public void setProductId(String productId) { this.productId = productId; }
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public Integer getCount() { return count; }
    public void setCount(Integer count) { this.count = count; }
    public Float getPrice() { return price; }
    public void setPrice(Float price) { this.price = price; }
}