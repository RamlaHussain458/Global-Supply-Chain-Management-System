package lk.global.supplychain.rest;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.EJB;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lk.global.supplychain.ejb.UserService;

import java.util.Set;

@Path("/users")
public class UserResource {

    @EJB
    private UserService userService;

    public static class AssignRolesRequest {
        public Set<String> roles;
        // Only meaningful when roles includes VENDOR_REP — which vendor
        // company this account represents.
        public Long vendorId;
    }

    @GET
    @RolesAllowed({"COORDINATOR"})
    @Produces(MediaType.APPLICATION_JSON)
    public Response list() {
        return Response.ok(userService.listAll()).build();
    }

    @PUT
    @Path("/{id}/roles")
    @RolesAllowed({"COORDINATOR"})
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response assignRoles(@PathParam("id") Long id, AssignRolesRequest req) {
        var updated = userService.assignRoles(id, req.roles, req.vendorId);
        if (updated == null) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        return Response.ok(updated).build();
    }
}