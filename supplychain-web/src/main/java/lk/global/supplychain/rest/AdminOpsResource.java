package lk.global.supplychain.rest;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.EJB;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.Response;
import lk.global.supplychain.timer.InventoryLowStockTimerBean;
import lk.global.supplychain.timer.ShipmentDelayScanTimerBean;
import lk.global.supplychain.timer.VendorPerformanceTimerBean;

@Path("/admin/timers")
public class AdminOpsResource {

    @EJB
    private InventoryLowStockTimerBean inventoryLowStockTimerBean;

    @EJB
    private ShipmentDelayScanTimerBean shipmentDelayScanTimerBean;

    @EJB
    private VendorPerformanceTimerBean vendorPerformanceTimerBean;

    @POST
    @Path("/inventory-scan")
    @RolesAllowed({"COORDINATOR"})
    public Response runInventoryScan() {
        inventoryLowStockTimerBean.scanLowStock();
        return Response.ok().build();
    }

    @POST
    @Path("/shipment-delay-scan")
    @RolesAllowed({"COORDINATOR"})
    public Response runShipmentDelayScan() {
        shipmentDelayScanTimerBean.scanForDelays();
        return Response.ok().build();
    }

    @POST
    @Path("/vendor-performance")
    @RolesAllowed({"COORDINATOR"})
    public Response runVendorPerformance() {
        vendorPerformanceTimerBean.recalculateRatings();
        return Response.ok().build();
    }
}