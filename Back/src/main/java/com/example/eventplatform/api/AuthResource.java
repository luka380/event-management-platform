package com.example.eventplatform.api;

import com.example.eventplatform.model.dto.UserDTO;
import com.example.eventplatform.model.dto.UserLoginDTO;
import com.example.eventplatform.model.entity.RegisteredUser;
import com.example.eventplatform.security.Cookies;
import com.example.eventplatform.security.CurrentUser;
import com.example.eventplatform.services.AuthService;
import jakarta.annotation.security.PermitAll;
import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthResource {
    @Inject
    AuthService authService;
    @Inject
    CurrentUser currentUser;
    @Inject
    Cookies cookies;

    @GET
    @PermitAll
    public UserDTO getInfo() {
        RegisteredUser user = currentUser.getRegistered();
        return user == null ? UserDTO.ANONYMOUS : UserDTO.fromEntity(user);
    }

    @POST
    @PermitAll
    @Path("/login")
    public Response login(@Valid @NotNull UserLoginDTO login, @Context HttpServletRequest request) {
        RegisteredUser user = authService.login(login, request.getRemoteAddr());
        return Response.ok(UserDTO.fromEntity(user)).cookie(cookies.login(user)).build();
    }

    @POST
    @PermitAll
    @Path("/logout")
    public Response logout() {
        return Response.noContent().cookie(cookies.removed(Cookies.LOGIN)).build();
    }
}
