package com.example.onboardingtool.resource;

import com.example.onboardingtool.dto.CreateUserRequest;
import com.example.onboardingtool.dto.CreateUserResponse;
import com.example.onboardingtool.model.UserAccount;
import com.example.onboardingtool.service.UserService;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Path("/api/users")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class UsersResource {

    @Inject
    UserService userService;

    @Inject
    com.example.onboardingtool.service.OnboardingService onboardingService;

    @POST
    public Response createUser(CreateUserRequest req) {
        if (req == null || req.username == null || req.password == null) return Response.status(Response.Status.BAD_REQUEST).build();
        // functionName is required for normal USER accounts
        if (req.functionName == null || req.functionName.isBlank()) return Response.status(Response.Status.BAD_REQUEST).entity("functionName required").build();
        try {
            CreateUserResponse resp = userService.createUserWithOnboarding(req);
            return Response.status(Response.Status.CREATED).entity(resp).build();
        } catch (IllegalArgumentException e) {
            if ("username exists".equals(e.getMessage())) {
                return Response.status(Response.Status.CONFLICT).entity("username exists").build();
            }
            return Response.status(Response.Status.BAD_REQUEST).entity(e.getMessage()).build();
        }
    }

    @GET
    public Response listUsers() {
        List<UserAccount> users = userService.listUsers();
        // hide passwordHash
        List<Object> out = users.stream().map(u -> {
            return new Object() {
                public Long id = u.id;
                public String username = u.username;
                public String firstName = u.firstName;
                public String lastName = u.lastName;
                public String role = u.role == null ? null : u.role.name();
                public boolean active = u.active;
            };
        }).collect(Collectors.toList());
        return Response.ok(out).build();
    }

    @GET
    @Path("/{userId}/onboarding")
    public Response getOnboardingForUser(@PathParam("userId") Long userId) {
        Optional<com.example.onboardingtool.model.OnboardingCase> oc = onboardingService.findByUserId(userId);
        if (oc.isEmpty()) return Response.status(Response.Status.NOT_FOUND).build();
        com.example.onboardingtool.dto.OnboardingDashboardDTO dto = onboardingService.buildDashboard(oc.get());
        return Response.ok(dto).build();
    }
}
