package de.berlin.htw.boundary;

import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.headers.Header;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.jboss.logging.Logger;

import de.berlin.htw.boundary.dto.Basket;
import de.berlin.htw.boundary.dto.Item;
import de.berlin.htw.boundary.dto.Order;
import de.berlin.htw.control.BasketController;
import de.berlin.htw.control.OrderController;
import de.berlin.htw.entity.dto.UserEntity;

//Die HTTP-Anfrage entgegennehmen (URL, Header, Body lesen)
//An die richtige Methode im Controller weiterleiten
//Das Ergebnis als HTTP-Response zurückgeben (Statuscode, JSON-Body, Header)
@Path("/basket")
public class BasketResource {

    @Context
    UriInfo uri;

    @Context
    SecurityContext context;

    @Inject
    BasketController basket;

    @Inject
    OrderController orderController;

    @Inject
    Logger logger;

    // ── Hilfsmethode: aktuellen User holen ───────────────────────────────────
    private UserEntity currentUser() {
        return (UserEntity) context.getUserPrincipal(); //sek kontext wird befüllt
    }

    // ── GET /basket ───────────────────────────────────────────────────────────
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(summary = "Retrieve the basket with all items.")
    @APIResponse(responseCode = "200", description = "Retrieve all items in basket successfully")
    @APIResponse(responseCode = "401", description = "No or wrong User Id provided as header")
    public Basket getBasket() {
        logger.info(context.getUserPrincipal().getName()
                + " is calling " + uri.getAbsolutePath());
        UserEntity user = currentUser();
        return basket.getBasket(String.valueOf(user.getId()), user.getBalance()); //übergebe echte userid
    }

    // ── DELETE /basket ────────────────────────────────────────────────────────
    @DELETE
    @Operation(summary = "Remove all items from basket.")
    @APIResponse(responseCode = "204", description = "Items removed successfully")
    @APIResponse(responseCode = "401", description = "No or wrong User Id provided as header")
    public void clearBasket() {
        logger.info(context.getUserPrincipal().getName()
                + " is calling " + uri.getAbsolutePath());
        UserEntity user = currentUser();
        basket.clearBasket(String.valueOf(user.getId()));
    }

    // ── POST /basket (Checkout) ───────────────────────────────────────────────
    @POST
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(summary = "Checkout the basket and complete the order.")
    @APIResponse(responseCode = "201", description = "Checkout successfully",
            headers = @Header(name = "Location", description = "URL to retrieve all orders"),
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = Order.class)))
    @APIResponse(responseCode = "401", description = "No or wrong User Id provided as header")
    @APIResponse(responseCode = "404", description = "Basket is empty")
    public Response checkout() {
        logger.info(context.getUserPrincipal().getName()
                + " is calling " + uri.getAbsolutePath());
        UserEntity user = currentUser();
        Order order = orderController.checkout(user, basket);
        return Response
                .created(uri.getBaseUriBuilder().path("orders").build()) //echte chekout logik zeigt auf orders
                .entity(order)
                .build();
    }

    // ── POST /basket/{productId} ──────────────────────────────────────────────
    @POST
    @Path("{productId}")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(summary = "Add an item to basket.")
    @APIResponse(responseCode = "201", description = "Item added successfully",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = Basket.class)))
    @APIResponse(responseCode = "400", description = "Invalid request message")
    @APIResponse(responseCode = "401", description = "No or wrong User Id provided as header")
    @APIResponse(responseCode = "409", description = "Another product with this ID already exists")
    public Response addItem(
            @Parameter(description = "ID of the product", required = true)
            @Pattern(regexp = "\\d-\\d-\\d-\\d-\\d-\\d",
                    message = "Artikelnummer muss aus 6 Zahlen bestehen, getrennt durch Bindestriche")
            @PathParam("productId") final String productId,
            @Parameter(description = "The item to add", required = true)
            @Valid final Item item) {
        logger.info(context.getUserPrincipal().getName()
                + " is calling " + uri.getAbsolutePath());
        UserEntity user = currentUser();
        Basket result = basket.addItem(
                String.valueOf(user.getId()), productId, item, user.getBalance());
        return Response.status(Response.Status.CREATED).entity(result).build();
    }

    // ── DELETE /basket/{productId} ────────────────────────────────────────────
    @DELETE
    @Path("{productId}")
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(summary = "Remove an item from basket.")
    @APIResponse(responseCode = "200", description = "Item removed successfully",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = Basket.class)))
    @APIResponse(responseCode = "401", description = "No or wrong User Id provided as header")
    @APIResponse(responseCode = "404", description = "No product with this ID in the basket")
    public Response removeItem(
            @Parameter(description = "ID of the product", required = true)
            @Pattern(regexp = "\\d-\\d-\\d-\\d-\\d-\\d",
                    message = "Artikelnummer muss aus 6 Zahlen bestehen, getrennt durch Bindestriche")
            @PathParam("productId") final String productId) {
        logger.info(context.getUserPrincipal().getName()
                + " is calling " + uri.getAbsolutePath());
        UserEntity user = currentUser();
        Basket result = basket.removeItem(
                String.valueOf(user.getId()), productId, user.getBalance());
        return Response.ok(result).build();
    }

    // ── PATCH /basket/{productId} ─────────────────────────────────────────────
    @PATCH
    @Path("{productId}")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(summary = "Change the number of an item in the basket.")
    @APIResponse(responseCode = "200", description = "Number changed successfully",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = Basket.class)))
    @APIResponse(responseCode = "400", description = "Invalid request message")
    @APIResponse(responseCode = "401", description = "No or wrong User Id provided as header")
    @APIResponse(responseCode = "404", description = "No product with this ID in the basket")
    public Response changeCount(
            @Parameter(description = "ID of the product", required = true)
            @Pattern(regexp = "\\d-\\d-\\d-\\d-\\d-\\d",
                    message = "Artikelnummer muss aus 6 Zahlen bestehen, getrennt durch Bindestriche")
            @PathParam("productId") final String productId,
            @Parameter(description = "The new count", required = true)
            @Valid final Item item) {
        logger.info(context.getUserPrincipal().getName()
                + " is calling " + uri.getAbsolutePath());
        UserEntity user = currentUser();
        Basket result = basket.changeCount(
                String.valueOf(user.getId()), productId, item, user.getBalance());
        return Response.ok(result).build();
    }
}