package de.berlin.htw.boundary;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.jboss.logging.Logger;

import de.berlin.htw.boundary.dto.Orders;
import de.berlin.htw.control.OrderController;
import de.berlin.htw.entity.dto.UserEntity;

/**
 * @author Alexander Stanik [alexander.stanik@htw-berlin.de]
 */
@Path("/orders")
public class OrderResource {

    @Context UriInfo uri;
    @Context SecurityContext context;

    @Inject OrderController order;
    @Inject Logger logger;

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(summary = "Retrieve all completed orders of a user.")
    @APIResponse(responseCode = "200", description = "Retrieve all completed orders successfully")
    @APIResponse(responseCode = "401", description = "No or wrong User Id provided as header")
    public Orders getCompletedOrders() {
        logger.info(context.getUserPrincipal().getName()
                + " is calling " + uri.getAbsolutePath());
        UserEntity user = (UserEntity) context.getUserPrincipal();
        return order.getOrders(user); //rufen auf, MySQL nachschaut welche Bestellungen dieser User hat
    }
}