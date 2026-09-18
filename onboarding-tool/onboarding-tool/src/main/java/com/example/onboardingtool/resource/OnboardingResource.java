package com.example.onboardingtool.resource;

import com.example.onboardingtool.dto.ContentItemDTO;
import com.example.onboardingtool.dto.MarkCompletionRequest;
import com.example.onboardingtool.dto.OnboardingDashboardDTO;
import com.example.onboardingtool.model.ContentItem;
import com.example.onboardingtool.model.OnboardingCase;
import com.example.onboardingtool.service.OnboardingService;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Path("/api/onboarding")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class OnboardingResource {

    @Inject
    OnboardingService service;

    @GET
    @Path("/{id}/dashboard")
    public Response dashboard(@PathParam("id") Long id) {
        OnboardingCase oc = OnboardingCase.findById(id);
        if (oc == null) return Response.status(Response.Status.NOT_FOUND).build();
        OnboardingDashboardDTO dto = service.buildDashboard(oc);
        return Response.ok(dto).build();
    }

    @GET
    @Path("/{id}/content")
    public Response listContent(@PathParam("id") Long id, @QueryParam("category") String category, @QueryParam("search") String search) {
        OnboardingCase oc = OnboardingCase.findById(id);
        if (oc == null) return Response.status(Response.Status.NOT_FOUND).build();
        List<ContentItem> items = service.findRelevantContent(oc, Optional.ofNullable(category), Optional.ofNullable(search));
        List<ContentItemDTO> dto = items.stream().map(c -> service.toDTOForCase(c, oc)).collect(Collectors.toList());
        return Response.ok(dto).build();
    }

    @POST
    @Path("/{id}/content/{contentId}/complete")
    @Transactional
    public Response markComplete(@PathParam("id") Long id, @PathParam("contentId") Long contentId, MarkCompletionRequest req) {
        OnboardingCase oc = OnboardingCase.findById(id);
        if (oc == null) return Response.status(Response.Status.NOT_FOUND).build();
        ContentItem c = ContentItem.findById(contentId);
        if (c == null) return Response.status(Response.Status.NOT_FOUND).build();
        service.markCompletion(oc, c, req.completed);
        return Response.ok().build();
    }

}
