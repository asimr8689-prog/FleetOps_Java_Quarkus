package com.fleetops.security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Method-level role gate: lists which roles may call the annotated resource
 * method or every method of the annotated resource class. Enforced globally
 * by {@link RoleAuthorizationFilter}, which inspects this annotation via
 * {@code ResourceInfo} rather than relying on JAX-RS name binding.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
public @interface RequireRole {
    Role[] value();
}
