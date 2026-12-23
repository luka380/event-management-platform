package com.example.eventplatform.api;

import com.example.eventplatform.dao.CategoryDAO;
import jakarta.annotation.security.PermitAll;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;

/** Answers 204 when the application is deployed and reaches its database. Docker checks it. */
@Path("/health")
public class HealthResource {
    @Inject
    CategoryDAO categoryDAO;

    @GET
    @PermitAll
    public void check() {
        categoryDAO.count();
    }
}
