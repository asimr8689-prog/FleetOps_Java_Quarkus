package com.fleetops.fuel;

import com.fleetops.common.PageResponse;
import com.fleetops.fuel.dto.ExpenseRequest;
import com.fleetops.fuel.dto.FuelEntryRequest;
import com.fleetops.fuel.dto.FuelEntryResponse;
import com.fleetops.fuel.dto.VehicleExpenseReport;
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

@Path("/api/v1/fuel")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Fuel & Expenses", description = "Fuel purchases, operational expenses and efficiency/cost reporting")
public class FuelResource {

    @Inject
    FuelService fuelService;

    @POST
    @Path("/entries")
    @RequireRole({Role.ADMINISTRATOR, Role.FLEET_MANAGER, Role.DISPATCHER})
    @Operation(summary = "Record a fuel purchase; flags likely duplicate submissions without blocking them")
    public Response recordFuelEntry(@Valid FuelEntryRequest request) {
        return Response.status(Response.Status.CREATED).entity(fuelService.recordFuelEntry(request)).build();
    }

    @GET
    @Path("/entries")
    @Operation(summary = "List fuel entries")
    public PageResponse<FuelEntryResponse> list(@QueryParam("vehicleId") Long vehicleId,
                                                 @QueryParam("page") Integer page,
                                                 @QueryParam("size") Integer size) {
        return fuelService.list(vehicleId, page, size);
    }

    @POST
    @Path("/expenses")
    @RequireRole({Role.ADMINISTRATOR, Role.FLEET_MANAGER, Role.DISPATCHER})
    @Operation(summary = "Record a toll, parking, fine, wash or other operational expense")
    public Response recordExpense(@Valid ExpenseRequest request) {
        fuelService.recordExpense(request);
        return Response.status(Response.Status.CREATED).build();
    }

    @GET
    @Path("/vehicles/{vehicleId}/report")
    @Operation(summary = "Vehicle-level cost and fuel-efficiency report")
    public VehicleExpenseReport expenseReport(@PathParam("vehicleId") Long vehicleId) {
        return fuelService.expenseReport(vehicleId);
    }
}
