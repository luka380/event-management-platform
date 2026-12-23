package com.example.eventplatform.services;

import com.example.eventplatform.dao.RSVPDAO;
import com.example.eventplatform.errors.ApiException;
import com.example.eventplatform.errors.ErrorCode;
import com.example.eventplatform.model.dto.PageDTO;
import com.example.eventplatform.model.dto.RsvpDTO;
import com.example.eventplatform.model.dto.RsvpStatusDTO;
import com.example.eventplatform.model.entity.Event;
import com.example.eventplatform.model.entity.RSVP;
import com.example.eventplatform.model.entity.RegisteredUser;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.Instant;

@ApplicationScoped
@Transactional
public class RsvpService {
    @Inject
    RSVPDAO rsvpDAO;
    @Inject
    EventAccess access;
    @Inject
    EventService eventService;

    /** The event stays locked until the end, so two people cannot take the last place. */
    public RsvpStatusDTO signUp(Long eventId, String email) {
        Event event = access.findAndLock(eventId);
        if (event.getMaxOccupants() == null) {
            throw new ApiException(ErrorCode.SIGN_UP_NOT_OFFERED);
        }
        if (eventService.hasStarted(event)) {
            throw new ApiException(ErrorCode.EVENT_STARTED);
        }
        String address = RegisteredUser.normalizeEmail(email);
        if (rsvpDAO.findById(new RSVP.CombinedKey(address, eventId)).isPresent()) {
            throw new ApiException(ErrorCode.ALREADY_SIGNED_UP);
        }
        long signUps = rsvpDAO.countByEvent(eventId);
        if (signUps >= event.getMaxOccupants()) {
            throw new ApiException(ErrorCode.EVENT_FULL);
        }
        rsvpDAO.insert(new RSVP(event, address, Instant.now()));
        return new RsvpStatusDTO(signUps + 1, event.getMaxOccupants());
    }

    /** Email addresses are personal data, so only whoever manages the event sees them. */
    public PageDTO<RsvpDTO> getSignUps(Long eventId, int page, int size) {
        access.requireManager(access.find(eventId));
        return new PageDTO<>(rsvpDAO.findByEvent(eventId, page, size).stream().map(RsvpDTO::fromEntity).toList(),
                rsvpDAO.countByEvent(eventId), page, size);
    }
}
