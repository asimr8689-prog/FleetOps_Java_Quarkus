package com.fleetops.maintenance;

import com.fleetops.common.PageResponse;
import com.fleetops.maintenance.dto.MaintenanceCompletionRequest;
import com.fleetops.maintenance.dto.MaintenanceRequest;
import com.fleetops.maintenance.dto.MaintenanceResponse;
import com.fleetops.security.RequireRole;
import com.fleetops.security.Role;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/api/v1/maintenance")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Maintenance", description = "Preventive maintenance scheduling and service history")
public class MaintenanceResource {

    @Inject
    MaintenanceService maintenanceService;

    @POST
    @RequireRole({Role.ADMINISTRATOR, Role.FLEET_MANAGER})
    @Operation(summary = "Schedule preventive maintenance for a vehicle")
    public Response schedule(@Valid MaintenanceRequest request) {
        return Response.status(Response.Status.CREATED).entity(maintenanceService.schedule(request)).build();
    }

    @GET
    @Path("/{id}")
    @Operation(summary = "Get a maintenance record by id")
    public MaintenanceResponse get(@PathParam("id") Long id) {
        return maintenanceService.get(id);
    }

    @GET
    @Operation(summary = "List maintenance records, optionally filtered by vehicle/status")
    public PageResponse<MaintenanceResponse> list(@QueryParam("vehicleId") Long vehicleId,
                                                   @QueryParam("status") String status,
                                                   @QueryParam("page") Integer page,
                                                   @QueryParam("size") Integer size) {
        return maintenanceService.list(vehicleId, status, page, size);
    }

    @POST
    @Path("/{id}/complete")
    @RequireRole({Role.ADMINISTRATOR, Role.FLEET_MANAGER})
    @Operation(summary = "Record completion of a maintenance job, cost and next-due schedule")
    public MaintenanceResponse complete(@PathParam("id") Long id, @Valid MaintenanceCompletionRequest request) {
        return maintenanceService.complete(id, request);
    }
}
