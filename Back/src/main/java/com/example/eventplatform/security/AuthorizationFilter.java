package com.example.eventplatform.security;

import com.example.eventplatform.errors.ApiException;
import com.example.eventplatform.errors.ErrorCode;
import com.example.eventplatform.model.entity.RegisteredUser;
import jakarta.annotation.Priority;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ResourceInfo;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.ext.Provider;

import java.util.Arrays;

/** Enforces the role annotations. A method without one is closed, so forgetting it cannot open an endpoint. */
@Provider
@Priority(Priorities.AUTHORIZATION)
public class AuthorizationFilter implements ContainerRequestFilter {
    @Context
    ResourceInfo resourceInfo;
    @Inject
    CurrentUser currentUser;

    @Override
    public void filter(ContainerRequestContext request) {
        var method = resourceInfo.getResourceMethod();
        if (method.isAnnotationPresent(PermitAll.class)) {
            return;
        }
        RolesAllowed allowed = method.getAnnotation(RolesAllowed.class);
        if (allowed == null) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
        RegisteredUser user = currentUser.requireRegistered();
        if (!Arrays.asList(allowed.value()).contains(user.getUserType().name())) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
    }
}
