package lk.global.supplychain.rest;

import jakarta.ejb.EJB;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lk.global.supplychain.ejb.UserService;
import lk.global.supplychain.entity.User;
import lk.global.supplychain.exception.DuplicateVendorException;
import lk.global.supplychain.security.JwtAuthMechanism;
import lk.global.supplychain.util.PasswordUtil;

import java.util.HashSet;
import java.util.Set;

@Path("/auth")
public class AuthResource {

    @Inject
    private lk.global.supplychain.util.PasswordUtil passwordUtil;

    @EJB
    private UserService userService;

    @POST
    @Path("/register")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response register(User user) {
        try {
            user.setPassword(passwordUtil.hash(user.getPassword()));
            if (user.getRoles() == null || user.getRoles().isEmpty()) {
                Set<String> defaultRoles = new HashSet<>();
                defaultRoles.add("CUSTOMER");
                user.setRoles(defaultRoles);
            }
            userService.register(user);
            return Response.status(Response.Status.CREATED).build();
        } catch (DuplicateVendorException e) {
            return Response.status(Response.Status.CONFLICT).entity(e.getMessage()).build();
        }
    }

    @POST
    @Path("/login")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response login(User credentials) {
        User user = userService.findByEmail(credentials.getEmail());
        if (user == null || !passwordUtil.verify(credentials.getPassword(), user.getPassword())) {
            return Response.status(Response.Status.UNAUTHORIZED).build();
        }
        String token = JwtAuthMechanism.generateAccessToken(user.getEmail(), user.getRoles());
        return Response.ok("{\"accessToken\":\"" + token + "\"}").build();
    }
}