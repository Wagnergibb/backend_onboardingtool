package com.example.onboardingtool.resource;

import com.example.onboardingtool.dto.LoginRequest;
import com.example.onboardingtool.dto.LoginResponse;
import com.example.onboardingtool.model.UserAccount;
import com.example.onboardingtool.model.Role;
import com.example.onboardingtool.service.UserService;
import com.example.onboardingtool.service.OnboardingService;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/api/auth")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class AuthResource {

    @Inject
    UserService userService;

    @Inject
    OnboardingService onboardingService;

    @POST
    @Path("/login")
    public Response login(LoginRequest req) {
        if (req == null || req.username == null || req.password == null) return Response.status(Response.Status.BAD_REQUEST).build();
        var opt = userService.authenticate(req.username, req.password);
        if (opt.isEmpty()) return Response.status(Response.Status.UNAUTHORIZED).build();
        UserAccount u = opt.get();
        LoginResponse resp = new LoginResponse();
        resp.id = u.id;
        resp.username = u.username;
        resp.firstName = u.firstName;
        resp.lastName = u.lastName;
        resp.role = u.role;

        if (u.role == Role.USER) {
            var ocOpt = onboardingService.findByUserId(u.id);
            if (ocOpt.isEmpty()) {
                return Response.status(Response.Status.INTERNAL_SERVER_ERROR).entity("No onboarding case for user").build();
            }
            resp.onboardingId = ocOpt.get().id;
        } else {
            resp.onboardingId = null;
        }

        return Response.ok(resp).build();
    }
}
