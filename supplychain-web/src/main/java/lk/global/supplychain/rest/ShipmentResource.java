package lk.global.supplychain.rest;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.EJB;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import lk.global.supplychain.ejb.ShipmentService;
import lk.global.supplychain.ejb.UserService;
import lk.global.supplychain.entity.Shipment;
import lk.global.supplychain.entity.ShipmentStatus;
import lk.global.supplychain.entity.User;
import lk.global.supplychain.exception.CustomsComplianceException;
import lk.global.supplychain.exception.ShipmentNotFoundException;

import java.util.List;

@Path("/shipments")
public class ShipmentResource {

    @EJB
    private ShipmentService shipmentService;

    @EJB
    private UserService userService;

    // Row-level authorization vs. @RolesAllowed's role-level check: these
    // roles see every shipment; anyone else (currently just CUSTOMER) only
    // sees what listVisibleToCustomer() returns for their own account.
    private boolean isPrivileged(SecurityContext ctx) {
        return ctx.isUserInRole("COORDINATOR")
                || ctx.isUserInRole("WAREHOUSE_MANAGER")
                || ctx.isUserInRole("CUSTOMS_AGENT");
    }

    @POST
    @RolesAllowed({"COORDINATOR"})
    @Consumes(MediaType.APPLICATION_JSON)
    public Response create(Shipment shipment, @Context SecurityContext securityContext) {
        String error = validate(shipment);
        if (error != null) {
            return Response.status(Response.Status.BAD_REQUEST).entity(error).build();
        }
        // ref is optional from the client now — same reasoning as
        // OrderResource's orderRef: asking a coordinator to invent a
        // globally-unique ref by hand (shipmentRef has a unique constraint)
        // is unnecessary friction; generate one unless they supplied their
        // own (e.g. to match an external carrier booking reference).
        if (isBlank(shipment.getShipmentRef())) {
            shipment.setShipmentRef("SHIP-" + System.currentTimeMillis());
        }
        // was never set — every shipment's coordinator was silently null,
        // which meant the "assigned coordinator" half of canModify() could
        // never actually match anything.
        User actor = userService.findByEmail(securityContext.getUserPrincipal().getName());
        shipment.setCoordinator(actor);
        shipmentService.createShipment(shipment);
        return Response.status(Response.Status.CREATED).build();
    }

    private String validate(Shipment s) {
        if (s == null) return "Shipment body is required";
        if (isBlank(s.getOrigin())) return "Origin is required";
        if (isBlank(s.getDestination())) return "Destination is required";
        if (s.getOrigin() != null && s.getOrigin().equalsIgnoreCase(s.getDestination())) {
            return "Origin and destination cannot be the same";
        }
        if (isBlank(s.getHsCode())) return "HS code is required";
        if (s.getDeclaredValue() <= 0) return "Declared value must be greater than zero";
        return null;
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    @GET
    @Path("/{id}")
    @RolesAllowed({"COORDINATOR", "CUSTOMS_AGENT", "WAREHOUSE_MANAGER", "VENDOR_REP", "CUSTOMER"})
    @Produces(MediaType.APPLICATION_JSON)
    public Response get(@PathParam("id") Long id, @Context SecurityContext securityContext) {
        try {
            Shipment shipment = shipmentService.getShipment(id);
            if (!isPrivileged(securityContext) && !isVisibleToCaller(shipment, securityContext)) {
                return Response.status(Response.Status.FORBIDDEN)
                        .entity("You don't have access to this shipment").build();
            }
            return Response.ok(shipment).build();
        } catch (ShipmentNotFoundException e) {
            return Response.status(Response.Status.NOT_FOUND).entity(e.getMessage()).build();
        }
    }

    private boolean isVisibleToCaller(Shipment shipment, SecurityContext securityContext) {
        User actor = userService.findByEmail(securityContext.getUserPrincipal().getName());
        if (actor == null) return false;
        if (shipment.getStatus() == ShipmentStatus.PENDING) return true; // open to book onto
        if (securityContext.isUserInRole("VENDOR_REP")) {
            return actor.getVendor() != null && actor.getVendor().getId().equals(shipment.getVendor() == null ? null : shipment.getVendor().getId());
        }
        return shipmentService.listVisibleToCustomer(actor.getId()).stream()
                .anyMatch(s -> s.getId().equals(shipment.getId()));
    }

    @GET
    @RolesAllowed({"COORDINATOR", "CUSTOMS_AGENT", "WAREHOUSE_MANAGER", "VENDOR_REP", "CUSTOMER"})
    @Produces(MediaType.APPLICATION_JSON)
    public Response listAll(@Context SecurityContext securityContext) {
        if (isPrivileged(securityContext)) {
            return Response.ok(shipmentService.listAll()).build();
        }
        User actor = userService.findByEmail(securityContext.getUserPrincipal().getName());
        if (actor == null) {
            return Response.ok(List.of()).build();
        }
        // VENDOR_REP is not a customer relationship — was previously routed
        // through listVisibleToCustomer(), which shows PENDING shipments
        // company-wide plus "own" orders (a vendor rep has none), so a rep
        // ended up seeing every other customer's open pending shipments
        // instead of the ones their own company is actually carrying.
        if (securityContext.isUserInRole("VENDOR_REP")) {
            if (actor.getVendor() == null) {
                return Response.ok(List.of()).build();
            }
            return Response.ok(shipmentService.listVisibleToVendor(actor.getVendor().getId())).build();
        }
        List<Shipment> visible = shipmentService.listVisibleToCustomer(actor.getId());
        return Response.ok(visible).build();
    }

    @PUT
    @Path("/{id}/status")
    @RolesAllowed({"COORDINATOR", "CUSTOMS_AGENT"})
    public Response updateStatus(@PathParam("id") Long id, @QueryParam("status") ShipmentStatus status,
                                 @QueryParam("reason") String reason,
                                 @Context SecurityContext securityContext) {
        if (status == null) {
            return Response.status(Response.Status.BAD_REQUEST).entity("status query param is required").build();
        }
        try {
            String email = securityContext.getUserPrincipal().getName();
            User actor = userService.findByEmail(email);

            Shipment shipment = shipmentService.getShipment(id);
            // programmatic authorization — the check @RolesAllowed alone can't express
            if (!shipmentService.canModify(shipment, actor)) {
                return Response.status(Response.Status.FORBIDDEN)
                        .entity("Only the assigned coordinator, a customs agent, or an admin may modify this shipment").build();
            }

            shipmentService.updateStatus(id, status, actor, reason);
            return Response.ok().build();
        } catch (ShipmentNotFoundException e) {
            return Response.status(Response.Status.NOT_FOUND).entity(e.getMessage()).build();
        } catch (CustomsComplianceException e) {
            return Response.status(Response.Status.BAD_REQUEST).entity(e.getMessage()).build();
        }
    }
}