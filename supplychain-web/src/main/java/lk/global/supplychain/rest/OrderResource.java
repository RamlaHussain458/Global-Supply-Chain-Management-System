package lk.global.supplychain.rest;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.EJB;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import lk.global.supplychain.ejb.OrderService;
import lk.global.supplychain.ejb.UserService;
import lk.global.supplychain.entity.Order;
import lk.global.supplychain.entity.User;
import lk.global.supplychain.exception.InsufficientInventoryException;
import lk.global.supplychain.exception.ShipmentNotFoundException;

@Path("/orders")
public class OrderResource {

    @EJB
    private OrderService orderService;

    @EJB
    private UserService userService;

    private boolean isPrivileged(SecurityContext ctx) {
        return ctx.isUserInRole("COORDINATOR")
                || ctx.isUserInRole("WAREHOUSE_MANAGER")
                || ctx.isUserInRole("CUSTOMS_AGENT");
    }

    @GET
    @RolesAllowed({"COORDINATOR", "WAREHOUSE_MANAGER", "CUSTOMS_AGENT", "CUSTOMER"})
    @Produces(MediaType.APPLICATION_JSON)
    public Response list(@Context SecurityContext securityContext) {
        if (isPrivileged(securityContext)) {
            return Response.ok(orderService.listAll()).build();
        }
        User actor = userService.findByEmail(securityContext.getUserPrincipal().getName());
        return Response.ok(actor == null ? java.util.List.of() : orderService.listForCustomer(actor.getId())).build();
    }

    public static class PlaceOrderRequest {
        public Order order;
        public String sku;
        public int quantity;
    }

    @POST
    @RolesAllowed({"COORDINATOR", "WAREHOUSE_MANAGER", "CUSTOMER"})
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response placeOrder(PlaceOrderRequest req, @Context SecurityContext securityContext) {
        String error = validate(req);
        if (error != null) {
            return Response.status(Response.Status.BAD_REQUEST).entity(error).build();
        }
        User actor = userService.findByEmail(securityContext.getUserPrincipal().getName());
        if (actor == null) {
            return Response.status(Response.Status.UNAUTHORIZED).build();
        }
        // was required as free text from the client — asking a customer to
        // invent a globally-unique order ref (orderRef has a unique
        // constraint) is bad UX and a collision waiting to happen. Generate
        // one server-side unless the caller explicitly supplied their own
        // (e.g. a coordinator matching an external PO number).
        if (req.order.getOrderRef() == null || req.order.getOrderRef().isBlank()) {
            req.order.setOrderRef("ORD-" + System.currentTimeMillis());
        }
        try {
            Order placed = orderService.placeOrder(req.order, req.sku, req.quantity, actor);
            return Response.status(Response.Status.CREATED).entity(placed).build();
        } catch (InsufficientInventoryException e) {
            return Response.status(Response.Status.BAD_REQUEST).entity(e.getMessage()).build();
        } catch (ShipmentNotFoundException e) {
            return Response.status(Response.Status.NOT_FOUND).entity(e.getMessage()).build();
        }
    }

    private String validate(PlaceOrderRequest req) {
        if (req == null || req.order == null) return "Order details are required";
        if (req.order.getShipment() == null || req.order.getShipment().getId() == null) return "A valid Shipment ID is required";
        if (req.sku == null || req.sku.isBlank()) return "SKU is required";
        if (req.quantity <= 0) return "Quantity must be greater than zero";
        return null;
    }
}