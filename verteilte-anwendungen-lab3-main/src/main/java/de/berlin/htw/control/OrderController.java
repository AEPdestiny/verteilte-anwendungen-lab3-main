package de.berlin.htw.control;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.NotFoundException;

import de.berlin.htw.boundary.dto.Item;
import de.berlin.htw.boundary.dto.Order;
import de.berlin.htw.boundary.dto.Orders;
import de.berlin.htw.entity.dao.OrderRepository;
import de.berlin.htw.entity.dao.UserRepository;
import de.berlin.htw.entity.dto.OrderEntity;
import de.berlin.htw.entity.dto.OrderItemEntity;
import de.berlin.htw.entity.dto.UserEntity;

@Dependent
public class OrderController {

    @Inject
    OrderRepository orderRepository;

    @Inject
    UserRepository userRepository;

    // ── Checkout ──────────────────────────────────────────────────────────────
    @Transactional //Alles in dieser Methode läuft in einer Transaktion. Wenn Fehler, alles zurückgerollt (Guthaben, Bestellung, etc.).
    public Order checkout(UserEntity user, BasketController basketController) { //user und warenkorb
        String userId = String.valueOf(user.getId()); //holt benutzer id daraus string
        List<Item> items = basketController.getItems(userId); //holt alle items aus warenkorb, ergebnis liste

        if (items == null || items.isEmpty()) { //wenn leer oder gibt keine
            throw new NotFoundException("Warenkorb ist leer"); //404
        }

        float total = items.stream() //gesamtpreis berechnen stream über alle items
                .map(i -> i.getPrice() * i.getCount()) //Für jedes Item: Preis × Menge.
                .reduce(0f, Float::sum); //addiert alle Einzelpreise zu einem Gesamtpreis.
        //Ergebnis: total = Gesamtsumme der Bestellung.

        // Kontostand abziehen, Guthaben des Benutzers reduziert.
        user.setBalance(user.getBalance() - total); ////Neues Guthaben = altes Guthaben minus Bestellsumme.
        userRepository.persistUser(user); //Speichert den veränderten Benutzer in der Datenbank.

        // Bestellung in MySQL speichern anlegen
        OrderEntity orderEntity = new OrderEntity(); //Neue Datenbank-Bestellung wird erzeugt
        orderEntity.setUser(user); // Bestellung bekommt den Benutzer.
        orderEntity.setTotal(total); // Bestellung bekommt den Gesamtpreis.

        List<OrderItemEntity> orderItems = new ArrayList<>(); //Neue Liste für die einzelnen Bestellpositionen.
        for (Item item : items) { //Für jedes Item aus Warenkorb ein OrderItemEntity
            OrderItemEntity oi = new OrderItemEntity(); //Neues Bestellpositions-Objekt.
            oi.setOrder(orderEntity); //Verknüpft die Position mit der Bestellung.
            oi.setProductId(item.getProductId()); //Kopiert die Daten aus dem Warenkorb-Item in das Bestell-Item.
            oi.setProductName(item.getProductName()); //name
            oi.setCount(item.getCount()); //anzahl
            oi.setPrice(item.getPrice()); //preis
            orderItems.add(oi); //Fügt die neue Position der Liste hinzu
        }
        orderEntity.setItems(orderItems); //Hängt alle Positionen an die Bestellung
        orderRepository.persistOrder(orderEntity); //speichert Bestellung in datenbank

        // nach speichern Warenkorb leeren
        basketController.clearBasket(userId);

        // Response-Objekt bauen, antwort an client
        Order order = new Order();
        order.setItems(items); // bekommt artikel
        order.setTotal(total); //summe
        return order; //fertige bestellantwort
    }

    // ── Alle Bestellungen eines Users abfragen ─────────────────────────────────────────
    public Orders getOrders(UserEntity user) {
        List<OrderEntity> entities = orderRepository.findOrdersByUser(user); //Rückgabe ist Orders, also eine Sammlung von Bestellungen.

        List<Order> orderList = entities.stream().map(e -> { // mappst jede OrderEntity auf DTO Order und jedes OrderItemEntity auf Item.
            Order o = new Order();
            o.setTotal(e.getTotal()); //gesamtpreis wird aus entity genommen
            List<Item> items = e.getItems().stream().map(i -> { //Jetzt werden die einzelnen Bestellpositionen der Entity umgewandelt.  Aus OrderItemEntity wird Item.
                Item item = new Item(); //immer für jedes item, daten kopieren und zrkgeben
                item.setProductId(i.getProductId());
                item.setProductName(i.getProductName());
                item.setCount(i.getCount());
                item.setPrice(i.getPrice());
                return item;
            }).collect(Collectors.toList()); //aus stream wieder liste
            o.setItems(items); //liste wird gestezt und zrkgegebn
            return o;
        }).collect(Collectors.toList());

        Orders orders = new Orders();
        orders.setOrders(orderList);
        orders.setBalance(user.getBalance());
        return orders; //Orders enthält alle Bestellungen plus aktuelles Guthaben
    }
}