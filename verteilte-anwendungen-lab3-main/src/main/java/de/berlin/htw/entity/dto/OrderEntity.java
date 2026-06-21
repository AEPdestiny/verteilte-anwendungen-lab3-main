package de.berlin.htw.entity.dto;

import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "ORDER_ENTITY")
public class OrderEntity extends AbstractEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @ManyToOne //viele Bestellungen können einem User gehören, manytooone von order zu user
    @JoinColumn(name = "USER_ID", nullable = false) // definiert FS spalte FK USER_ID
    private UserEntity user;

    @Column(name = "TOTAL", nullable = false)
    private Float total;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, fetch = FetchType.EAGER) //eine Bestellung hat viele orderItems
    //ca:wenn eine Bestellung gespeichert wird, werden alle Items automatisch mitgespeichert
    //mbo:zeigt auf order feld in oie
    //fte:Items werden sofort beim Laden der Bestellung mitgeladen.
    private List<OrderItemEntity> items;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public UserEntity getUser() { return user; }
    public void setUser(UserEntity user) { this.user = user; }
    public Float getTotal() { return total; }
    public void setTotal(Float total) { this.total = total; }
    public List<OrderItemEntity> getItems() { return items; }
    public void setItems(List<OrderItemEntity> items) { this.items = items; }
}