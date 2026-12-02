package com.fleetops.reporting;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.List;
import java.util.Map;

@Path("/api/v1/reports")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Reporting", description = "Fleet utilization, cost, efficiency and driver activity reports")
public class ReportResource {

    @Inject
    ReportService reportService;

    @GET
    @Path("/fleet-utilization")
    @Operation(summary = "Share of the fleet currently assigned vs. available/down")
    public Map<String, Object> fleetUtilization() {
        return reportService.fleetUtilization();
    }

    @GET
    @Path("/vehicle-operating-costs")
    @Operation(summary = "Maintenance + fuel cost per vehicle")
    public List<Map<String, Object>> vehicleOperatingCosts() {
        return reportService.vehicleOperatingCosts();
    }

    @GET
    @Path("/vehicle-operating-costs/csv")
    @Produces("text/csv")
    @Operation(summary = "Vehicle operating cost report as CSV")
    public Response vehicleOperatingCostsCsv() {
        return Response.ok(reportService.vehicleOperatingCostsToCsv())
                .header("Content-Disposition", "attachment; filename=\"vehicle_operating_costs.csv\"")
                .build();
    }

    @GET
    @Path("/fuel-efficiency")
    @Operation(summary = "Fuel efficiency (km/L) per vehicle")
    public List<Map<String, Object>> fuelEfficiency() {
        return reportService.fuelEfficiencyReport();
    }

    @GET
    @Path("/driver-activity")
    @Operation(summary = "Trip counts and distance per driver")
    public List<Map<String, Object>> driverActivity() {
        return reportService.driverActivitySummary();
    }

    @GET
    @Path("/vehicles/csv")
    @Produces("text/csv")
    @Operation(summary = "Vehicle registry export as CSV")
    public Response vehiclesCsv() {
        return Response.ok(reportService.vehiclesToCsv())
                .header("Content-Disposition", "attachment; filename=\"vehicles.csv\"")
                .build();
    }
}
