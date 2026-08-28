package lk.global.supplychain.rest;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.EJB;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lk.global.supplychain.ejb.InventoryService;
import lk.global.supplychain.ejb.VendorService;
import lk.global.supplychain.entity.InventoryItem;
import lk.global.supplychain.entity.Vendor;
import lk.global.supplychain.exception.InsufficientInventoryException;

import java.util.List;

@Path("/inventory")
public class InventoryResource {

    @EJB
    private InventoryService inventoryService;

    @EJB
    private VendorService vendorService;

    // Full operational view — internal roles only (exact stock counts,
    // reorder thresholds, etc. shouldn't be customer-visible).
    @GET
    @RolesAllowed({"COORDINATOR", "WAREHOUSE_MANAGER"})
    @Produces(MediaType.APPLICATION_JSON)
    public Response list() {
        return Response.ok(inventoryService.listAll()).build();
    }

    public static class CatalogItem {
        public String sku;
        public String name;
        public boolean inStock;
        public double unitPrice; // customer needs this to decide before ordering

        public CatalogItem(InventoryItem item) {
            this.sku = item.getSku();
            this.name = item.getName();
            this.inStock = item.getQuantityOnHand() > 0;
            this.unitPrice = item.getUnitPrice();
        }
    }

    // Minimal, customer-safe catalog — just enough to pick a product when
    // placing an order. No quantities, no reorder levels, no vendor info.
    @GET
    @Path("/catalog")
    @RolesAllowed({"COORDINATOR", "WAREHOUSE_MANAGER", "CUSTOMER"})
    @Produces(MediaType.APPLICATION_JSON)
    public Response catalog() {
        List<CatalogItem> items = inventoryService.listAll().stream()
                .map(CatalogItem::new)
                .toList();
        return Response.ok(items).build();
    }

    @POST
    @RolesAllowed({"COORDINATOR", "WAREHOUSE_MANAGER"})
    @Consumes(MediaType.APPLICATION_JSON)
    public Response addItem(InventoryItem item) {
        if (item == null || item.getSku() == null || item.getSku().isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST).entity("SKU is required").build();
        }
        if (item.getName() == null || item.getName().isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST).entity("Item name is required").build();
        }
        if (item.getQuantityOnHand() < 0) {
            return Response.status(Response.Status.BAD_REQUEST).entity("Starting quantity cannot be negative").build();
        }
        if (item.getReorderLevel() < 0) {
            return Response.status(Response.Status.BAD_REQUEST).entity("Reorder level cannot be negative").build();
        }
        if (item.getUnitPrice() < 0) {
            return Response.status(Response.Status.BAD_REQUEST).entity("Unit price cannot be negative").build();
        }
        // incoming item.vendor (if any) is a detached JSON stub with only an
        // id — re-fetch the managed entity, same reasoning as
        // ShipmentServiceBean.createShipment for shipment.vendor.
        if (item.getVendor() != null && item.getVendor().getId() != null) {
            Vendor vendor = vendorService.getVendor(item.getVendor().getId());
            item.setVendor(vendor);
        } else {
            item.setVendor(null);
        }
        inventoryService.addItem(item);
        return Response.status(Response.Status.CREATED).build();
    }

    @PUT
    @Path("/{sku}/adjust")
    @RolesAllowed({"COORDINATOR", "WAREHOUSE_MANAGER"})
    public Response adjustStock(@PathParam("sku") String sku, @QueryParam("delta") int delta) {
        if (delta == 0) {
            return Response.status(Response.Status.BAD_REQUEST).entity("delta must not be zero").build();
        }
        try {
            inventoryService.adjustStock(sku, delta);
            return Response.ok().build();
        } catch (InsufficientInventoryException e) {
            return Response.status(Response.Status.BAD_REQUEST).entity(e.getMessage()).build();
        }
    }

    @PUT
    @Path("/{sku}/price")
    @RolesAllowed({"COORDINATOR", "WAREHOUSE_MANAGER"})
    public Response updatePrice(@PathParam("sku") String sku, @QueryParam("unitPrice") double unitPrice) {
        if (unitPrice < 0) {
            return Response.status(Response.Status.BAD_REQUEST).entity("Unit price cannot be negative").build();
        }
        inventoryService.updatePrice(sku, unitPrice);
        return Response.ok().build();
    }
}