package de.berlin.htw;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;

@QuarkusTest
public class ValidationTest {

    // ── Test 1: Preis unter 10 Euro → 400 ────────────────────────────────────
    @Test
    void testPriceTooLow() {
        given() //baut request
                .header("X-User-Id", "1") //setzt authheader
                .contentType(ContentType.JSON)
                .body("{\"productName\":\"TestArtikel\",\"count\":1,\"price\":5.0}") //schicke ich
                .when()
                .post("/basket/1-2-3-4-5-6")//add item endpoint
                .then()
                .statusCode(400); //erwartet bad request
    }

    // ── Test 2: Preis über 100 Euro → 400 ────────────────────────────────────
    @Test
    void testPriceTooHigh() {
        given()
                .header("X-User-Id", "1")
                .contentType(ContentType.JSON)
                .body("{\"productName\":\"TestArtikel\",\"count\":1,\"price\":150.0}")
                .when()
                .post("/basket/1-2-3-4-5-6")
                .then()
                .statusCode(400);
    }

    // ── Test 3: Artikelname zu lang → 400 ────────────────────────────────────
    @Test
    void testProductNameTooLong() {
        String longName = "A".repeat(256); // 256 Zeichen → zu lang
        given()
                .header("X-User-Id", "1")
                .contentType(ContentType.JSON)
                .body("{\"productName\":\"" + longName + "\",\"count\":1,\"price\":20.0}")
                .when()
                .post("/basket/1-2-3-4-5-6")
                .then()
                .statusCode(400);
    }

    // ── Test 4: Falsche Artikelnummer Format → 400 ───────────────────────────
    @Test
    void testInvalidProductId() {
        given()
                .header("X-User-Id", "1")
                .contentType(ContentType.JSON)
                .body("{\"productName\":\"TestArtikel\",\"count\":1,\"price\":20.0}")
                .when()
                .post("/basket/FALSCH")  // ← falsches Format
                .then()
                .statusCode(400);
    }

    // ── Test 5: Kein Preis → 400 ─────────────────────────────────────────────
    @Test
    void testNullPrice() {
        given()
                .header("X-User-Id", "1")
                .contentType(ContentType.JSON)
                .body("{\"productName\":\"TestArtikel\",\"count\":1}")  // kein price
                .when()
                .post("/basket/1-2-3-4-5-6")
                .then()
                .statusCode(400);
    }
}