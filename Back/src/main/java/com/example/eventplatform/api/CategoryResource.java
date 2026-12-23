package com.example.eventplatform.api;

import com.example.eventplatform.model.dto.CategoryDTO;
import com.example.eventplatform.model.dto.EventDTO;
import com.example.eventplatform.model.dto.PageDTO;
import com.example.eventplatform.services.CategoryService;
import com.example.eventplatform.services.EventService;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/categories")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CategoryResource {
    @Inject
    CategoryService categoryService;
    @Inject
    EventService eventService;

    @GET
    @PermitAll
    public PageDTO<CategoryDTO> listCategories(
            @QueryParam("page") @DefaultValue("0") @Min(0) @Max(100_000) int page,
            @QueryParam("size") @DefaultValue("20") @Min(1) @Max(100) int size) {
        return categoryService.getCategories(page, size);
    }

    @GET
    @PermitAll
    @Path("/{id}")
    public CategoryDTO getCategory(@PathParam("id") Long id) {
        return categoryService.getCategory(id);
    }

    @GET
    @PermitAll
    @Path("/{id}/events")
    public PageDTO<EventDTO> listCategoryEvents(
            @PathParam("id") Long id,
            @QueryParam("page") @DefaultValue("0") @Min(0) @Max(100_000) int page,
            @QueryParam("size") @DefaultValue("20") @Min(1) @Max(100) int size) {
        return eventService.getCategoryEvents(id, page, size);
    }

    @POST
    @RolesAllowed({"ADMIN", "EVENT_CREATOR"})
    public Response createCategory(@Valid @NotNull CategoryDTO category) {
        return Response.status(Response.Status.CREATED).entity(categoryService.createCategory(category)).build();
    }

    @PUT
    @RolesAllowed({"ADMIN", "EVENT_CREATOR"})
    @Path("/{id}")
    public CategoryDTO updateCategory(@PathParam("id") Long id, @Valid @NotNull CategoryDTO category) {
        return categoryService.updateCategory(id, category);
    }

    @DELETE
    @RolesAllowed({"ADMIN", "EVENT_CREATOR"})
    @Path("/{id}")
    public void deleteCategory(@PathParam("id") Long id) {
        categoryService.deleteCategory(id);
    }
}
