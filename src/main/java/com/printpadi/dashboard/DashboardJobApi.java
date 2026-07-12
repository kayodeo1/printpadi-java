package com.printpadi.dashboard;

import com.printpadi.domain.Order;
import com.printpadi.domain.PrintJob;
import com.printpadi.storage.FileStorage;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.StreamingOutput;

/**
 * Owner download of a print-job file (Django {@code job.file.url}).
 * Requires a logged-in dashboard session.
 */
@Path("/dashboard")
@RequestScoped
public class DashboardJobApi {

    @Inject
    private DashboardAuth auth;

    @Inject
    private OrderRepository orderRepository;

    @Inject
    private FileStorage fileStorage;

    @GET
    @Path("/orders/{reference}/jobs/{jobId}/file")
    public Response download(
            @PathParam("reference") String reference,
            @PathParam("jobId") long jobId) {
        if (auth == null || !auth.isLoggedIn()) {
            return Response.status(Response.Status.UNAUTHORIZED).entity("Login required").build();
        }
        Order order = orderRepository.findByReference(reference);
        if (order == null) {
            return Response.status(Response.Status.NOT_FOUND).entity("Order not found").build();
        }
        PrintJob job = null;
        for (PrintJob j : order.getJobs()) {
            if (j.getId() != null && j.getId() == jobId) {
                job = j;
                break;
            }
        }
        if (job == null || job.getFile() == null || job.getFile().isBlank()) {
            return Response.status(Response.Status.NOT_FOUND).entity("File not found").build();
        }
        if (!fileStorage.exists(job.getFile())) {
            return Response.status(Response.Status.NOT_FOUND).entity("File missing from storage").build();
        }
        byte[] data = fileStorage.read(job.getFile());
        String name = job.getOriginalFilename() == null ? "job.pdf" : job.getOriginalFilename();
        String contentType = name.toLowerCase().endsWith(".pdf")
                ? "application/pdf"
                : "application/octet-stream";
        return Response.ok((StreamingOutput) out -> out.write(data))
                .type(contentType)
                .header("Content-Disposition", "attachment; filename=\"" + name.replace("\"", "") + "\"")
                .build();
    }
}
