package lk.global.supplychain.rest;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.EJB;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lk.global.supplychain.ejb.AuditLogLocal;

@Path("/audit-log")
public class AuditLogResource {

    @EJB
    private AuditLogLocal auditLogService;

    @GET
    @RolesAllowed({"COORDINATOR"})
    @Produces(MediaType.APPLICATION_JSON)
    public Response listRecent(@QueryParam("limit") @DefaultValue("50") int limit) {
        return Response.ok(auditLogService.findRecent(limit)).build();
    }
}