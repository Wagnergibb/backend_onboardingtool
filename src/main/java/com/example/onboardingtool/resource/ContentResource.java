package com.example.onboardingtool.resource;

import com.example.onboardingtool.model.ContentItem;
import com.example.onboardingtool.dto.CreateContentRequest;
import com.example.onboardingtool.dto.ContentItemDTO;
import com.example.onboardingtool.dto.UploadPdfResponse;
import com.example.onboardingtool.service.ContentService;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.jboss.resteasy.plugins.providers.multipart.InputPart;
import org.jboss.resteasy.plugins.providers.multipart.MultipartFormDataInput;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Path("/api/content")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class ContentResource {

    @Inject
    ContentService contentService;

    @ConfigProperty(name = "onboarding.pdf-storage-path")
    String pdfStoragePath;

    @GET
    public Response listContent() {
        List<ContentItemDTO> items = contentService.listContent();
        return Response.ok(items).build();
    }

    @POST
    public Response createContent(CreateContentRequest req) {
        try {
            ContentItemDTO dto = contentService.createContent(req);
            return Response.status(Response.Status.CREATED).entity(dto).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST).entity(e.getMessage()).build();
        }
    }

    @POST
    @Path("/upload-pdf")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    public Response uploadPdf(MultipartFormDataInput input) {
        try {
            Map<String, List<InputPart>> parts = input.getFormDataMap();
            List<InputPart> fileParts = parts.get("file");
            if (fileParts == null || fileParts.isEmpty()) {
                return Response.status(Response.Status.BAD_REQUEST).entity("file is required").build();
            }
            InputPart part = fileParts.get(0);

            // try to obtain filename from headers
            String originalFileName = null;
            if (part.getHeaders() != null && part.getHeaders().getFirst("Content-Disposition") != null) {
                String cd = part.getHeaders().getFirst("Content-Disposition");
                for (String cdPart : cd.split(";")) {
                    cdPart = cdPart.trim();
                    if (cdPart.startsWith("filename=")) {
                        originalFileName = cdPart.substring(cdPart.indexOf('=') + 1).trim().replaceAll("\"", "");
                        break;
                    }
                }
            }

            if (originalFileName == null || originalFileName.isBlank()) {
                return Response.status(Response.Status.BAD_REQUEST).entity("filename is required").build();
            }

            String sanitized = java.nio.file.Paths.get(originalFileName).getFileName().toString();
            if (!sanitized.toLowerCase().endsWith(".pdf")) {
                return Response.status(Response.Status.BAD_REQUEST).entity("only PDF files allowed").build();
            }

            // check mime type if provided
            if (part.getMediaType() != null) {
                String mt = part.getMediaType().toString();
                if (!mt.equalsIgnoreCase("application/pdf") && !mt.toLowerCase().contains("pdf")) {
                    return Response.status(Response.Status.BAD_REQUEST).entity("only PDF files allowed").build();
                }
            }

            InputStream is = part.getBody(InputStream.class, null);

            java.nio.file.Path storage = java.nio.file.Paths.get(pdfStoragePath).toAbsolutePath().normalize();
                        java.nio.file.Files.createDirectories(storage);

            String serverFileName = UUID.randomUUID().toString() + "-" + sanitized.replaceAll("[^a-zA-Z0-9._-]", "-");
                        java.nio.file.Path target = storage.resolve(serverFileName).normalize();
            if (!target.startsWith(storage)) {
                return Response.status(Response.Status.BAD_REQUEST).entity("invalid filename").build();
            }

                        java.nio.file.Files.copy(is, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);

            UploadPdfResponse resp = new UploadPdfResponse(serverFileName);
            return Response.status(Response.Status.CREATED).entity(resp).build();
        } catch (Exception e) {
            return Response.status(Response.Status.BAD_REQUEST).entity("upload failed").build();
        }
    }

    @PUT
    @Path("/{id}")
    public Response updateContent(@PathParam("id") Long id, com.example.onboardingtool.dto.UpdateContentRequest req) {
        try {
            ContentItemDTO dto = contentService.updateContent(id, req);
            if (dto == null) return Response.status(Response.Status.NOT_FOUND).build();
            return Response.ok(dto).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST).entity(e.getMessage()).build();
        }
    }

    @DELETE
    @Path("/{id}")
    public Response deleteContent(@PathParam("id") Long id) {
        boolean ok = contentService.deactivateContent(id);
        if (!ok) return Response.status(Response.Status.NOT_FOUND).build();
        return Response.status(Response.Status.NO_CONTENT).build();
    }

    @GET
    @Path("/{id}/resource")
    public Response getResource(@PathParam("id") Long id, @QueryParam("download") @DefaultValue("false") boolean download) {
        ContentItem c = ContentItem.findById(id);
        if (c == null) return Response.status(Response.Status.NOT_FOUND).build();

        if (c.type == null) return Response.status(Response.Status.BAD_REQUEST).entity("Content type unknown").build();

        if (c.type.name().equals("LINK")) {
            // redirect to external URL
            return Response.seeOther(java.net.URI.create(c.resource)).build();
        }

        if (c.type.name().equals("PDF")) {
            try {
                java.nio.file.Path storage = java.nio.file.Paths.get(pdfStoragePath).toAbsolutePath().normalize();
                java.nio.file.Path file = storage.resolve(c.resource).normalize();
                InputStream is = null;
                if (file.startsWith(storage) && java.nio.file.Files.exists(file)) {
                    // hochgeladene PDFs liegen im Speicherordner
                    is = java.nio.file.Files.newInputStream(file);
                } else if (c.resource.startsWith("pdfs/") && !c.resource.contains("..")) {
                    // Beispiel-PDFs aus dem DataLoader liegen in src/main/resources/pdfs
                    is = Thread.currentThread().getContextClassLoader().getResourceAsStream(c.resource);
                }
                if (is == null) {
                    return Response.status(Response.Status.NOT_FOUND).build();
                }
                Response.ResponseBuilder rb = Response.ok(is, "application/pdf");
                String fname = java.nio.file.Paths.get(c.resource).getFileName().toString();
                if (download) {
                    rb.header("Content-Disposition", "attachment; filename=\"" + fname + "\"");
                } else {
                    rb.header("Content-Disposition", "inline; filename=\"" + fname + "\"");
                }
                return rb.build();
            } catch (Exception e) {
                return Response.status(Response.Status.NOT_FOUND).build();
            }
        }

        return Response.status(Response.Status.BAD_REQUEST).entity("Unsupported content type").build();
    }
}
