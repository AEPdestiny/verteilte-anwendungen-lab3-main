package de.berlin.htw.control;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;

import de.berlin.htw.boundary.dto.Basket;
import de.berlin.htw.boundary.dto.Item;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.hash.HashCommands;
import io.quarkus.redis.datasource.keys.KeyCommands;

/**
 * @author Alexander Stanik [alexander.stanik@htw-berlin.de]
 */
@Dependent
public class BasketController {

    // 2. Ablaufzeit: 2 Minuten ohne Änderung auf redis key, redis löscht key autom wenn inner 2 keine änderung
    private static final Duration EXPIRY = Duration.ofMinutes(2);
    // Max. 10 Artikel für aufgabe 2
    private static final int MAX_ITEMS = 10;

    @Inject
    protected RedisDataSource redisDS;

    // Hash: Key = "basket:{userId}", Field = productId, Value = Item als JSON
    private HashCommands<String, String, Item> hashCommands; //für die commands hset, hgetall etc
    private KeyCommands<String> keyCommands; //für del, expire etc

    @PostConstruct
    protected void init() {
        hashCommands = redisDS.hash(Item.class);
        keyCommands  = redisDS.key();
    }

    // 1. Redis-Key pro User, jeder user eigenen key User 1 basket:1, User 2 basket:2: User kann nie auf Warenkorb anderer User zugreifen.
    private String basketKey(String userId) {
        return "basket:" + userId;
    }

    // ── Warenkorb holen ───────────────────────────────────────────────────────
    public Basket getBasket(String userId, Float userBalance) {
        String key = basketKey(userId);
        var itemMap = hashCommands.hgetall(key); //lädt alle Items aus dem Redis‑Hash.

        List<Item> items = new ArrayList<>(itemMap.values());
        float total = items.stream() // berechne total
                .map(i -> i.getPrice() * i.getCount())
                .reduce(0f, Float::sum);

        Basket basket = new Basket();
        basket.setItems(items);
        basket.setTotal(total);
        basket.setRemainingBalance(userBalance - total); //so sieht User wieviel Guthaben noch bleibt
        return basket;
    }

    // ── Warenkorb leeren ──────────────────────────────────────────────────────
    public void clearBasket(String userId) {
        keyCommands.del(basketKey(userId)); //DEL löscht kompletten Hash für User
    }

    // ── Artikel hinzufügen ────────────────────────────────────────────────────
    public Basket addItem(String userId, String productId, Item item, Float userBalance) {
        String key = basketKey(userId); //berechne korrekten Redis‑Key für diesen User.

        // specihern warenkorb als hash, oben key, field ist produktid, pro field nur 1 wert pro produktid nur 1 eintrag
        // Prüfen ob Artikel bereits vorhanden → 409 Conflict
        if (hashCommands.hexists(key, productId)) {
            throw new jakarta.ws.rs.WebApplicationException(
                    "Artikel mit dieser ID bereits im Warenkorb",
                    jakarta.ws.rs.core.Response.Status.CONFLICT);
        }

        // Max 10 Artikel prüfen
        long currentSize = hashCommands.hlen(key); //hlen gibt Anzahl Einträge im Hash zurück.
        if (currentSize >= MAX_ITEMS) { //Wenn schon 10 drin sind → neue Artikel werden abgelehnt → 400.
            throw new BadRequestException("Warenkorb darf nicht mehr als 10 Artikel enthalten");
        }

        // Kontostand prüfen
        float currentTotal = getCurrentTotal(userId); //wie viel Warenkorb aktuell kostet
        float newTotal = currentTotal + (item.getPrice() * item.getCount()); //addier Kosten des neuen Artikels.
        if (newTotal > userBalance) { //Überschreitet das den Kontostand
            throw new BadRequestException("Kontostand nicht ausreichend"); //man kann nicht Artikel in Warenkorb, die man nicht leisten kann.
        }

        // productId im Item setzen und speichern
        item.setProductId(productId);
        hashCommands.hset(key, productId, item);

        // 2. TTL nach artikel hinzufügen : Ablaufzeit setzen/erneuern
        keyCommands.expire(key, EXPIRY);

        return getBasket(userId, userBalance); //gibt aktualisierten Warenkorb zurück.
    }

    // ── Artikel entfernen ─────────────────────────────────────────────────────
    public Basket removeItem(String userId, String productId, Float userBalance) {
        String key = basketKey(userId);

        // Prüfen ob Artikel vorhanden → 404
        if (!hashCommands.hexists(key, productId)) {
            throw new NotFoundException("Kein Artikel mit dieser ID im Warenkorb");
        }

        hashCommands.hdel(key, productId); //Löscht das Feld mit hdel

        // Ablaufzeit erneuern
        keyCommands.expire(key, EXPIRY);

        return getBasket(userId, userBalance); //Gibt aktualisierten Basket zurück.
    }

    // ── Anzahl ändern ─────────────────────────────────────────────────────────
    public Basket changeCount(String userId, String productId, Item item, Float userBalance) {
        String key = basketKey(userId);

        // Prüfen ob Artikel vorhanden → 404
        if (!hashCommands.hexists(key, productId)) {
            throw new NotFoundException("Kein Artikel mit dieser ID im Warenkorb");
        }

        Item existing = hashCommands.hget(key, productId); //Holt das existierende Item, ändert count.
        existing.setCount(item.getCount());

        // Kontostand prüfen mit neuer Anzahl, ob neue Gesamtpreis noch zum Guthaben passt.
        float currentTotal = getCurrentTotal(userId);
        float oldItemTotal = existing.getPrice() * existing.getCount();
        float newItemTotal = existing.getPrice() * item.getCount();
        float newTotal = currentTotal - oldItemTotal + newItemTotal;

        if (newTotal > userBalance) {
            throw new BadRequestException("Kontostand nicht ausreichend");
        }

        hashCommands.hset(key, productId, existing); //speichern

        // 2. NACH JEDER ÄNDERUNG Ablaufzeit erneuern
        keyCommands.expire(key, EXPIRY);

        return getBasket(userId, userBalance);
    }

    // ── Gesamtpreis berechnen ─────────────────────────────────────────────────
    public float getCurrentTotal(String userId) {
        var itemMap = hashCommands.hgetall(basketKey(userId));
        return itemMap.values().stream()
                .map(i -> i.getPrice() * i.getCount())
                .reduce(0f, Float::sum);
    }

    // ── Alle Items holen (für Checkout) ──────────────────────────────────────
    public List<Item> getItems(String userId) {
        return new ArrayList<>(hashCommands.hgetall(basketKey(userId)).values());
    }
}