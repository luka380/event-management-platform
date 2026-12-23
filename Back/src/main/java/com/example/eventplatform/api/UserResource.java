package com.example.eventplatform.api;

import com.example.eventplatform.model.dto.PageDTO;
import com.example.eventplatform.model.dto.UserDTO;
import com.example.eventplatform.model.dto.UserRequestDTO;
import com.example.eventplatform.services.UserService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/users")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class UserResource {
    @Inject
    UserService userService;

    @GET
    @RolesAllowed("ADMIN")
    public PageDTO<UserDTO> listUsers(
            @QueryParam("page") @DefaultValue("0") @Min(0) @Max(100_000) int page,
            @QueryParam("size") @DefaultValue("20") @Min(1) @Max(100) int size) {
        return userService.getUsers(page, size);
    }

    @POST
    @RolesAllowed("ADMIN")
    public Response createUser(@Valid @NotNull UserRequestDTO user) {
        return Response.status(Response.Status.CREATED).entity(userService.createUser(user)).build();
    }

    @PUT
    @RolesAllowed("ADMIN")
    @Path("/{id}")
    public UserDTO updateUser(@PathParam("id") Long id, @Valid @NotNull UserRequestDTO user) {
        return userService.updateUser(id, user);
    }

    @DELETE
    @RolesAllowed("ADMIN")
    @Path("/{id}")
    public void deleteUser(@PathParam("id") Long id) {
        userService.deleteUser(id);
    }

    @POST
    @RolesAllowed("ADMIN")
    @Path("/{id}/activate")
    public UserDTO activateUser(@PathParam("id") Long id) {
        return userService.activateUser(id);
    }

    @POST
    @RolesAllowed("ADMIN")
    @Path("/{id}/deactivate")
    public UserDTO deactivateUser(@PathParam("id") Long id) {
        return userService.deactivateUser(id);
    }
}
