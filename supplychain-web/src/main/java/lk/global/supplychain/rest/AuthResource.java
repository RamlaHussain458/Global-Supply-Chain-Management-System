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

    // Plain request bodies, deliberately NOT the User entity. Binding a REST
    // request straight onto a JPA entity is what caused the NPE here in the
    // first place: User.password is @JsonbTransient (so it never leaks out
    // in responses), and JsonbTransient excludes a field from JSON-B binding
    // in BOTH directions — so it silently dropped the incoming password too.
    // Separate DTOs avoid that class of bug for good.
    public static class RegisterRequest {
        public String name;
        public String email;
        public String password;
    }

    public static class LoginRequest {
        public String email;
        public String password;
    }

    @Inject
    private PasswordUtil passwordUtil;

    @EJB
    private UserService userService;

    @POST
    @Path("/register")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response register(RegisterRequest req) {
        if (req == null || req.email == null || req.password == null || req.password.isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST).entity("Name, email and password are required").build();
        }
        try {
            User user = new User();
            user.setName(req.name);
            user.setEmail(req.email);
            user.setPassword(passwordUtil.hash(req.password));

            // Self-registration is always CUSTOMER. Elevated roles are
            // granted afterwards by a coordinator via the Team panel
            // (UserResource.assignRoles) — see class comment above.
            Set<String> roles = new HashSet<>();
            roles.add("CUSTOMER");
            user.setRoles(roles);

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
    public Response login(LoginRequest req) {
        if (req == null || req.email == null || req.password == null) {
            return Response.status(Response.Status.BAD_REQUEST).build();
        }
        User user = userService.findByEmail(req.email);
        if (user == null || !passwordUtil.verify(req.password, user.getPassword())) {
            return Response.status(Response.Status.UNAUTHORIZED).build();
        }
        String token = JwtAuthMechanism.generateAccessToken(user.getEmail(), user.getRoles());
        return Response.ok("{\"accessToken\":\"" + token + "\"}").build();
    }
}