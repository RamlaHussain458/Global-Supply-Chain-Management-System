package lk.global.supplychain.rest;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.EJB;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lk.global.supplychain.ejb.VendorService;
import lk.global.supplychain.entity.Vendor;
import lk.global.supplychain.exception.DuplicateVendorException;

@Path("/vendors")
public class VendorResource {

    @EJB
    private VendorService vendorService;

    @POST
    @RolesAllowed({"COORDINATOR"})
    @Consumes(MediaType.APPLICATION_JSON)
    public Response register(Vendor vendor) {
        try {
            vendorService.registerVendor(vendor);
            return Response.status(Response.Status.CREATED).build();
        } catch (DuplicateVendorException e) {
            return Response.status(Response.Status.CONFLICT).entity(e.getMessage()).build();
        }
    }

    @GET
    @RolesAllowed({"COORDINATOR", "WAREHOUSE_MANAGER"})
    @Produces(MediaType.APPLICATION_JSON)
    public Response list() {
        return Response.ok(vendorService.listVendors()).build();
    }
}