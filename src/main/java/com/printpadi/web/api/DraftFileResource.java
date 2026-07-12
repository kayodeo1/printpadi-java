package com.printpadi.web.api;

import com.printpadi.storage.FileStorage;
import com.printpadi.web.Draft;
import com.printpadi.web.DraftStore;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.Response;

import java.util.List;
import java.util.Locale;

/**
 * Streams the customer's own uploaded draft for the pdf.js preview thumbnails —
 * port of {@code printing.views.draft_file}. Session-bound: only this visitor's
 * drafts are reachable, and only by index.
 */
@Path("/print/draft")
@RequestScoped
public class DraftFileResource {

    @Inject
    private DraftStore draftStore;

    @Inject
    private FileStorage storage;

    @GET
    @Path("/{index}/file")
    public Response draftFile(@PathParam("index") int index) {
        List<Draft> drafts = draftStore.getDrafts();
        if (index < 0 || index >= drafts.size()) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        Draft draft = drafts.get(index);
        byte[] bytes;
        try {
            bytes = storage.read(draft.getKey());
        } catch (RuntimeException e) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        return Response.ok(bytes, contentType(draft.getExt())).build();
    }

    /** mimetypes.guess_type equivalent for the extensions we store. */
    static String contentType(String ext) {
        String e = ext == null ? "" : ext.toLowerCase(Locale.ROOT);
        return switch (e) {
            case ".pdf" -> "application/pdf";
            case ".jpg", ".jpeg" -> "image/jpeg";
            case ".png" -> "image/png";
            default -> "application/octet-stream";
        };
    }
}
