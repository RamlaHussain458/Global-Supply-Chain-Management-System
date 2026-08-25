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
import java.util.regex.Pattern;

@Path("/auth")
public class AuthResource {

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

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
        String error = validate(req);
        if (error != null) {
            return Response.status(Response.Status.BAD_REQUEST).entity(error).build();
        }
        try {
            User user = new User();
            user.setName(req.name.trim());
            user.setEmail(req.email.trim().toLowerCase());
            user.setPassword(passwordUtil.hash(req.password));

            Set<String> roles = new HashSet<>();
            roles.add("CUSTOMER");
            user.setRoles(roles);

            userService.register(user);
            return Response.status(Response.Status.CREATED).build();
        } catch (DuplicateVendorException e) {
            return Response.status(Response.Status.CONFLICT).entity(e.getMessage()).build();
        }
    }

    private String validate(RegisterRequest req) {
        if (req == null) return "Request body is required";
        if (req.name == null || req.name.isBlank()) return "Full name is required";
        if (req.name.trim().length() < 2) return "Full name is too short";
        if (req.email == null || req.email.isBlank()) return "Email is required";
        if (!EMAIL.matcher(req.email.trim()).matches()) return "Email is not valid";
        if (req.password == null || req.password.length() < 8) return "Password must be at least 8 characters";
        return null;
    }

    @POST
    @Path("/login")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response login(LoginRequest req) {
        if (req == null || req.email == null || req.email.isBlank() || req.password == null || req.password.isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST).entity("Email and password are required").build();
        }
        User user = userService.findByEmail(req.email.trim().toLowerCase());
        if (user == null || !passwordUtil.verify(req.password, user.getPassword())) {
            return Response.status(Response.Status.UNAUTHORIZED).build();
        }
        String token = JwtAuthMechanism.generateAccessToken(user.getEmail(), user.getRoles());
        return Response.ok("{\"accessToken\":\"" + token + "\"}").build();
    }
}