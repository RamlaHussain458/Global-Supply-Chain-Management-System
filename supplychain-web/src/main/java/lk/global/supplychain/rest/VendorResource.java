package lk.global.supplychain.rest;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.EJB;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lk.global.supplychain.ejb.VendorService;
import lk.global.supplychain.entity.Vendor;
import lk.global.supplychain.exception.DuplicateVendorException;

import java.util.regex.Pattern;

@Path("/vendors")
public class VendorResource {

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    @EJB
    private VendorService vendorService;

    @POST
    @RolesAllowed({"COORDINATOR"})
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response register(Vendor vendor) {
        if (vendor == null || vendor.getName() == null || vendor.getName().isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST).entity("Vendor name is required").build();
        }
        String email = vendor.getContactEmail();
        if (email == null || email.isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST).entity("Contact email is required").build();
        }
        if (!EMAIL.matcher(email).matches()) {
            return Response.status(Response.Status.BAD_REQUEST).entity("Contact email is not valid").build();
        }
        try {
            Vendor created = vendorService.registerVendor(vendor);
            return Response.status(Response.Status.CREATED).entity(created).build();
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