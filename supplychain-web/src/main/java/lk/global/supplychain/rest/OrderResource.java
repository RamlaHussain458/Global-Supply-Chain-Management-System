package lk.global.supplychain.rest;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.EJB;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lk.global.supplychain.ejb.OrderService;
import lk.global.supplychain.entity.Order;
import lk.global.supplychain.exception.InsufficientInventoryException;
import lk.global.supplychain.exception.ShipmentNotFoundException;

@Path("/orders")
public class OrderResource {

    @EJB
    private OrderService orderService;

    @GET
    @RolesAllowed({"COORDINATOR", "WAREHOUSE_MANAGER", "CUSTOMS_AGENT"})
    @Produces(MediaType.APPLICATION_JSON)
    public Response list() {
        return Response.ok(orderService.listAll()).build();
    }

    public static class PlaceOrderRequest {
        public Order order;
        public String sku;
        public int quantity;
    }

    @POST
    @RolesAllowed({"COORDINATOR", "WAREHOUSE_MANAGER"})
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response placeOrder(PlaceOrderRequest req) {
        try {
            Order placed = orderService.placeOrder(req.order, req.sku, req.quantity);
            return Response.status(Response.Status.CREATED).entity(placed).build();
        } catch (InsufficientInventoryException e) {
            return Response.status(Response.Status.BAD_REQUEST).entity(e.getMessage()).build();
        } catch (ShipmentNotFoundException e) {
            return Response.status(Response.Status.NOT_FOUND).entity(e.getMessage()).build();
        }
    }
}