package com.fleetops.vehicle;

import com.fleetops.common.PageResponse;
import com.fleetops.security.RequireRole;
import com.fleetops.security.Role;
import com.fleetops.vehicle.dto.VehicleDocumentRequest;
import com.fleetops.vehicle.dto.VehicleRequest;
import com.fleetops.vehicle.dto.VehicleResponse;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/api/v1/vehicles")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Vehicles", description = "Fleet vehicle registry and status management")
public class VehicleResource {

    @Inject
    VehicleService vehicleService;

    @POST
    @RequireRole({Role.ADMINISTRATOR, Role.FLEET_MANAGER})
    @Operation(summary = "Register a new vehicle")
    public Response create(@Valid VehicleRequest request) {
        return Response.status(Response.Status.CREATED).entity(vehicleService.create(request)).build();
    }

    @GET
    @Path("/{id}")
    @Operation(summary = "Get a vehicle by id")
    public VehicleResponse get(@PathParam("id") Long id) {
        return vehicleService.get(id);
    }

    @GET
    @Operation(summary = "Search/list vehicles with filtering and pagination")
    public PageResponse<VehicleResponse> list(@QueryParam("status") String status,
                                               @QueryParam("q") String query,
                                               @QueryParam("page") Integer page,
                                               @QueryParam("size") Integer size) {
        return vehicleService.list(status, query, page, size);
    }

    @PATCH
    @Path("/{id}/status")
    @RequireRole({Role.ADMINISTRATOR, Role.FLEET_MANAGER, Role.DISPATCHER})
    @Operation(summary = "Transition a vehicle's status")
    public VehicleResponse updateStatus(@PathParam("id") Long id, @QueryParam("status") VehicleStatus status) {
        return vehicleService.updateStatus(id, status);
    }

    @POST
    @Path("/{id}/documents")
    @RequireRole({Role.ADMINISTRATOR, Role.FLEET_MANAGER})
    @Operation(summary = "Attach an insurance/registration document with its expiry date")
    public Response addDocument(@PathParam("id") Long id, @Valid VehicleDocumentRequest request) {
        vehicleService.addDocument(id, request);
        return Response.status(Response.Status.CREATED).build();
    }
}
