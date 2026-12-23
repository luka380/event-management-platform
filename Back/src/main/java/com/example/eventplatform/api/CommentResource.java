package com.example.eventplatform.api;

import com.example.eventplatform.model.dto.ReactionCountDTO;
import com.example.eventplatform.model.dto.ReactionDTO;
import com.example.eventplatform.services.CommentService;
import com.example.eventplatform.services.ReactionService;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;

@Path("/comments/{id}")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CommentResource {
    @Inject
    CommentService commentService;
    @Inject
    ReactionService reactionService;

    @PUT
    @PermitAll
    @Path("/reaction")
    public ReactionCountDTO reactToComment(@PathParam("id") Long id, @Valid @NotNull ReactionDTO reaction) {
        return reactionService.reactToComment(id, reaction.reaction());
    }

    @DELETE
    @RolesAllowed({"ADMIN", "EVENT_CREATOR"})
    public void deleteComment(@PathParam("id") Long id) {
        commentService.deleteComment(id);
    }
}
