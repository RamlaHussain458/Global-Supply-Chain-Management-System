package lk.global.supplychain.rest;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.EJB;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lk.global.supplychain.ejb.AlertService;

@Path("/monitoring/alerts")
public class MonitoringResource {

    @EJB
    private AlertService alertService;

    @GET
    @RolesAllowed({"COORDINATOR", "WAREHOUSE_MANAGER"})
    @Produces(MediaType.APPLICATION_JSON)
    public Response getUnresolvedAlerts() {
        return Response.ok(alertService.findAllUnresolved()).build();
    }

    @POST
    @Path("/{id}/resolve")
    @RolesAllowed({"COORDINATOR", "WAREHOUSE_MANAGER"})
    public Response resolve(@PathParam("id") Long id) {
        return alertService.resolve(id)
                ? Response.ok().build()
                : Response.status(Response.Status.NOT_FOUND).build();
    }
}