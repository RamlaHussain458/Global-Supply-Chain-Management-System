package lk.global.supplychain.rest;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.EJB;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lk.global.supplychain.ejb.InventoryService;
import lk.global.supplychain.entity.InventoryItem;
import lk.global.supplychain.exception.InsufficientInventoryException;

@Path("/inventory")
public class InventoryResource {

    @EJB
    private InventoryService inventoryService;

    @GET
    @RolesAllowed({"COORDINATOR", "WAREHOUSE_MANAGER"})
    @Produces(MediaType.APPLICATION_JSON)
    public Response list() {
        return Response.ok(inventoryService.listAll()).build();
    }

    @POST
    @RolesAllowed({"COORDINATOR", "WAREHOUSE_MANAGER"})
    @Consumes(MediaType.APPLICATION_JSON)
    public Response addItem(InventoryItem item) {
        inventoryService.addItem(item);
        return Response.status(Response.Status.CREATED).build();
    }

    @PUT
    @Path("/{sku}/adjust")
    @RolesAllowed({"COORDINATOR", "WAREHOUSE_MANAGER"})
    public Response adjustStock(@PathParam("sku") String sku, @QueryParam("delta") int delta) {
        try {
            inventoryService.adjustStock(sku, delta);
            return Response.ok().build();
        } catch (InsufficientInventoryException e) {
            return Response.status(Response.Status.BAD_REQUEST).entity(e.getMessage()).build();
        }
    }
}