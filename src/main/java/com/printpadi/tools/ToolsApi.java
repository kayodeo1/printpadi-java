package com.printpadi.tools;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.StreamingOutput;

import java.io.IOException;
import java.nio.file.Files;

/**
 * JAX-RS endpoints for tool draft download and in-browser preview (pdf.js).
 * Paths: {@code /api/tools/download/{index}}, {@code /api/tools/draft/{index}}.
 */
@Path("/tools")
@RequestScoped
public class ToolsApi {

    @Inject
    private DraftStore draftStore;

    @GET
    @Path("/download/{index}")
    public Response download(@PathParam("index") int index) {
        return serve(index, true);
    }

    @GET
    @Path("/draft/{index}")
    public Response draft(@PathParam("index") int index) {
        return serve(index, false);
    }

    private Response serve(int index, boolean asAttachment) {
        com.printpadi.web.Draft draft = draftStore.get(index);
        if (draft == null) {
            return Response.status(Response.Status.NOT_FOUND).entity("Draft not found").build();
        }
        byte[] data;
        try {
            data = draftStore.readBytes(index);
        } catch (IOException e) {
            return Response.status(Response.Status.NOT_FOUND).entity("Draft file missing").build();
        }
        if (data == null) {
            return Response.status(Response.Status.NOT_FOUND).entity("Draft file missing").build();
        }
        String filename = draft.getName() == null ? "download.bin" : draft.getName();
        String contentType = guessContentType(filename);
        Response.ResponseBuilder rb = Response.ok((StreamingOutput) out -> out.write(data))
                .type(contentType);
        String disposition = (asAttachment ? "attachment" : "inline")
                + "; filename=\"" + filename.replace("\"", "") + "\"";
        rb.header("Content-Disposition", disposition);
        return rb.build();
    }

    static String guessContentType(String filename) {
        String lower = filename == null ? "" : filename.toLowerCase();
        if (lower.endsWith(".pdf")) {
            return "application/pdf";
        }
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        return MediaType.APPLICATION_OCTET_STREAM;
    }
}
