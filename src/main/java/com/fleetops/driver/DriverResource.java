package com.fleetops.driver;

import com.fleetops.common.PageResponse;
import com.fleetops.security.RequireRole;
import com.fleetops.security.Role;
import com.fleetops.trip.dto.TripResponse;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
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

import java.util.List;
import java.util.Map;

@Path("/api/v1/drivers")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Drivers", description = "Driver profiles, availability and performance")
public class DriverResource {

    @Inject
    DriverService driverService;

    @POST
    @RequireRole({Role.ADMINISTRATOR, Role.FLEET_MANAGER})
    @Operation(summary = "Register a new driver")
    public Response create(@Valid DriverRequest request) {
        return Response.status(Response.Status.CREATED).entity(driverService.create(request)).build();
    }

    @GET
    @Path("/{id}")
    @Operation(summary = "Get a driver by id")
    public Object get(@PathParam("id") Long id) {
        return driverService.get(id);
    }

    @GET
    @Operation(summary = "Search/list drivers")
    public PageResponse<?> list(@QueryParam("availability") String availability,
                                 @QueryParam("q") String query,
                                 @QueryParam("page") Integer page,
                                 @QueryParam("size") Integer size) {
        return driverService.list(availability, query, page, size);
    }

    @PATCH
    @Path("/{id}/availability")
    @RequireRole({Role.ADMINISTRATOR, Role.FLEET_MANAGER, Role.DISPATCHER})
    @Operation(summary = "Change a driver's availability")
    public Object updateAvailability(@PathParam("id") Long id, @QueryParam("availability") DriverAvailability availability) {
        return driverService.updateAvailability(id, availability);
    }

    @GET
    @Path("/{id}/trips")
    @Operation(summary = "Driver's trip history")
    public List<TripResponse> history(@PathParam("id") Long id) {
        return driverService.history(id).stream().map(TripResponse::from).toList();
    }

    @GET
    @Path("/{id}/performance")
    @Operation(summary = "Driver performance summary (trip counts, distance, cancellation rate)")
    public Map<String, Object> performance(@PathParam("id") Long id) {
        return driverService.performanceSummary(id);
    }
}
