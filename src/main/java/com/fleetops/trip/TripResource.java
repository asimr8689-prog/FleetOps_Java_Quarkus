package com.fleetops.trip;

import com.fleetops.common.PageResponse;
import com.fleetops.security.RequireRole;
import com.fleetops.security.Role;
import com.fleetops.trip.dto.TripRequest;
import com.fleetops.trip.dto.TripResponse;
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

import java.math.BigDecimal;

@Path("/api/v1/trips")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Trips", description = "Trip scheduling and lifecycle management")
public class TripResource {

    @Inject
    TripService tripService;

    @POST
    @RequireRole({Role.ADMINISTRATOR, Role.FLEET_MANAGER, Role.DISPATCHER})
    @Operation(summary = "Schedule a trip, assigning a vehicle and driver")
    public Response create(@Valid TripRequest request) {
        return Response.status(Response.Status.CREATED).entity(tripService.create(request)).build();
    }

    @GET
    @Path("/{id}")
    @Operation(summary = "Get a trip by id")
    public TripResponse get(@PathParam("id") Long id) {
        return tripService.get(id);
    }

    @GET
    @Operation(summary = "List/filter trips")
    public PageResponse<TripResponse> list(@QueryParam("status") String status,
                                            @QueryParam("vehicleId") Long vehicleId,
                                            @QueryParam("driverId") Long driverId,
                                            @QueryParam("page") Integer page,
                                            @QueryParam("size") Integer size) {
        return tripService.list(status, vehicleId, driverId, page, size);
    }

    @POST
    @Path("/{id}/start")
    @RequireRole({Role.ADMINISTRATOR, Role.FLEET_MANAGER, Role.DISPATCHER})
    @Operation(summary = "Transition a SCHEDULED trip to ACTIVE")
    public TripResponse start(@PathParam("id") Long id) {
        return tripService.start(id);
    }

    @POST
    @Path("/{id}/complete")
    @RequireRole({Role.ADMINISTRATOR, Role.FLEET_MANAGER, Role.DISPATCHER})
    @Operation(summary = "Transition an ACTIVE trip to COMPLETED, recording actual distance")
    public TripResponse complete(@PathParam("id") Long id, @QueryParam("actualDistanceKm") BigDecimal actualDistanceKm) {
        return tripService.complete(id, actualDistanceKm);
    }

    @POST
    @Path("/{id}/cancel")
    @RequireRole({Role.ADMINISTRATOR, Role.FLEET_MANAGER, Role.DISPATCHER})
    @Operation(summary = "Cancel a trip that has not yet completed")
    public TripResponse cancel(@PathParam("id") Long id, @QueryParam("reason") String reason) {
        return tripService.cancel(id, reason);
    }
}
