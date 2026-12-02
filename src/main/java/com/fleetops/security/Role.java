package com.fleetops.security;

/** The four roles recognised across FleetOps. Order is least-to-most restrictive for readability only. */
public enum Role {
    ADMINISTRATOR,
    FLEET_MANAGER,
    DISPATCHER,
    VIEWER
}
