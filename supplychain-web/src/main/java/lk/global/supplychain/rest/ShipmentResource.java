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

@Path("/shipments")
public class ShipmentResource {

    @EJB
    private ShipmentService shipmentService;

    @EJB
    private UserService userService;

    @POST
    @RolesAllowed({"COORDINATOR"})
    @Consumes(MediaType.APPLICATION_JSON)
    public Response create(Shipment shipment) {
        shipmentService.createShipment(shipment);
        return Response.status(Response.Status.CREATED).build();
    }

    @GET
    @Path("/{id}")
    @RolesAllowed({"COORDINATOR", "CUSTOMS_AGENT", "WAREHOUSE_MANAGER", "VENDOR_REP", "CUSTOMER"})
    @Produces(MediaType.APPLICATION_JSON)
    public Response get(@PathParam("id") Long id) {
        try {
            return Response.ok(shipmentService.getShipment(id)).build();
        } catch (ShipmentNotFoundException e) {
            return Response.status(Response.Status.NOT_FOUND).entity(e.getMessage()).build();
        }
    }
    @GET
    @RolesAllowed({"COORDINATOR", "CUSTOMS_AGENT", "WAREHOUSE_MANAGER", "VENDOR_REP", "CUSTOMER"})
    @Produces(MediaType.APPLICATION_JSON)
    public Response listAll() {
        return Response.ok(shipmentService.listAll()).build();
    }

    @PUT
    @Path("/{id}/status")
    @RolesAllowed({"COORDINATOR", "CUSTOMS_AGENT"})
    public Response updateStatus(@PathParam("id") Long id, @QueryParam("status") ShipmentStatus status,
                                 @Context SecurityContext securityContext) {
        try {
            String email = securityContext.getUserPrincipal().getName();
            User actor = userService.findByEmail(email);

            Shipment shipment = shipmentService.getShipment(id);
            // programmatic authorization — the check @RolesAllowed alone can't express
            if (!shipmentService.canModify(shipment, actor)) {
                return Response.status(Response.Status.FORBIDDEN)
                        .entity("Only the assigned coordinator or an admin may modify this shipment").build();
            }

            shipmentService.updateStatus(id, status, actor);
            return Response.ok().build();
        } catch (ShipmentNotFoundException e) {
            return Response.status(Response.Status.NOT_FOUND).entity(e.getMessage()).build();
        } catch (CustomsComplianceException e) {
            return Response.status(Response.Status.BAD_REQUEST).entity(e.getMessage()).build();
        }
    }
}