package com.example.eventplatform.api;

import com.example.eventplatform.dao.EventDAO;
import com.example.eventplatform.model.dto.*;
import com.example.eventplatform.services.CommentService;
import com.example.eventplatform.services.EventService;
import com.example.eventplatform.services.ReactionService;
import com.example.eventplatform.services.RsvpService;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;

@Path("/events")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class EventResource {
    @Inject
    EventService eventService;
    @Inject
    ReactionService reactionService;
    @Inject
    CommentService commentService;
    @Inject
    RsvpService rsvpService;

    @GET
    @PermitAll
    public PageDTO<EventDTO> listEvents(
            @QueryParam("page") @DefaultValue("0") @Min(0) @Max(100_000) int page,
            @QueryParam("size") @DefaultValue("20") @Min(1) @Max(100) int size,
            @QueryParam("search") @Size(max = 200) String search,
            @QueryParam("category") Long categoryId,
            @QueryParam("tag") @Size(max = 128) String tag) {
        return eventService.getEvents(new EventDAO.Filter(search, categoryId, tag), page, size);
    }

    @GET
    @PermitAll
    @Path("/top")
    public List<RankedEventDTO> listMostViewed(@QueryParam("days") @DefaultValue("30") @Min(1) @Max(60) int days) {
        return eventService.getMostViewed(days);
    }

    @GET
    @PermitAll
    @Path("/most-reacted")
    public List<RankedEventDTO> listMostReacted() {
        return eventService.getMostReacted();
    }

    @GET
    @PermitAll
    @Path("/{id}")
    public EventDetailsDTO getEvent(@PathParam("id") Long id) {
        return eventService.getEvent(id);
    }

    @GET
    @PermitAll
    @Path("/{id}/similar")
    public List<EventDTO> getSimilarEvents(@PathParam("id") Long id) {
        return eventService.getSimilar(id);
    }

    @POST
    @RolesAllowed({"ADMIN", "EVENT_CREATOR"})
    public Response createEvent(@Valid @NotNull EventRequestDTO event) {
        return Response.status(Response.Status.CREATED).entity(eventService.createEvent(event)).build();
    }

    @PUT
    @RolesAllowed({"ADMIN", "EVENT_CREATOR"})
    @Path("/{id}")
    public EventDTO updateEvent(@PathParam("id") Long id, @Valid @NotNull EventRequestDTO event) {
        return eventService.updateEvent(id, event);
    }

    @DELETE
    @RolesAllowed({"ADMIN", "EVENT_CREATOR"})
    @Path("/{id}")
    public void deleteEvent(@PathParam("id") Long id) {
        eventService.deleteEvent(id);
    }

    @POST
    @PermitAll
    @Path("/{id}/view")
    public void viewEvent(@PathParam("id") Long id) {
        reactionService.viewEvent(id);
    }

    @PUT
    @PermitAll
    @Path("/{id}/reaction")
    public EventStatsDTO reactToEvent(@PathParam("id") Long id, @Valid @NotNull ReactionDTO reaction) {
        return reactionService.reactToEvent(id, reaction.reaction());
    }

    @POST
    @PermitAll
    @Path("/{id}/rsvps")
    public Response signUp(@PathParam("id") Long id, @Valid @NotNull RsvpRequestDTO rsvp) {
        return Response.status(Response.Status.CREATED).entity(rsvpService.signUp(id, rsvp.email())).build();
    }

    @GET
    @RolesAllowed({"ADMIN", "EVENT_CREATOR"})
    @Path("/{id}/rsvps")
    public PageDTO<RsvpDTO> listSignUps(
            @PathParam("id") Long id,
            @QueryParam("page") @DefaultValue("0") @Min(0) @Max(100_000) int page,
            @QueryParam("size") @DefaultValue("20") @Min(1) @Max(100) int size) {
        return rsvpService.getSignUps(id, page, size);
    }

    @GET
    @PermitAll
    @Path("/{id}/comments")
    public PageDTO<CommentDTO> listComments(
            @PathParam("id") Long id,
            @QueryParam("page") @DefaultValue("0") @Min(0) @Max(100_000) int page,
            @QueryParam("size") @DefaultValue("20") @Min(1) @Max(100) int size) {
        return commentService.getComments(id, page, size);
    }

    @POST
    @PermitAll
    @Path("/{id}/comments")
    public Response addComment(@PathParam("id") Long id, @Valid @NotNull CommentRequestDTO comment) {
        return Response.status(Response.Status.CREATED).entity(commentService.addComment(id, comment)).build();
    }
}
