package com.example.ispitni_projekat_f.security;

import com.example.ispitni_projekat_f.model.dto.UserDTO;
import com.example.ispitni_projekat_f.model.entity.UserStatus;
import com.example.ispitni_projekat_f.model.entity.UserType;
import com.example.ispitni_projekat_f.services.UserService;
import com.example.ispitni_projekat_f.utils.CurrentUser;
import com.example.ispitni_projekat_f.utils.JwtUtils;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthentificationFilterTest {
    private static final long USER_ID = 7;

    private final HttpServletRequest request = mock(HttpServletRequest.class);
    private final HttpServletResponse response = mock(HttpServletResponse.class);
    private final UserService userService = mock(UserService.class);
    private final ContainerRequestContext context = mock(ContainerRequestContext.class);
    private final CurrentUser currentUser = new CurrentUser();
    private final AuthentificationFilter filter = new AuthentificationFilter();

    @BeforeEach
    void injectDependencies() throws ReflectiveOperationException {
        inject("httpRequest", request);
        inject("httpResponse", response);
        inject("userService", userService);
        inject("currentUser", currentUser);
        when(request.getMethod()).thenReturn("GET");
    }

    @Test
    void acceptsAnActiveUserWithAToken() {
        UserDTO user = storedUser(UserType.ADMIN, UserStatus.ACTIVE);
        sendCookies(tokenCookie(), sessionCookie());

        filter.filter(context);

        verify(context, never()).abortWith(any());
        assertEquals(user, currentUser.get());
    }

    @Test
    void rejectsAUserDeactivatedAfterLogin() {
        String token = "Bearer " + JwtUtils.generateToken(user(UserType.ADMIN, UserStatus.ACTIVE));
        storedUser(UserType.ADMIN, UserStatus.INACTIVE);
        sendCookies(new Cookie("Authorization", token), sessionCookie());

        filter.filter(context);

        assertRejected();
        verify(response).addHeader(eq("Set-Cookie"), startsWith("Authorization=; "));
    }

    @Test
    void rejectsAnInactiveUserWithATokenInTheHeader() {
        storedUser(UserType.EVENT_CREATOR, UserStatus.INACTIVE);
        sendCookies(sessionCookie());
        when(request.getHeader("Authorization")).thenReturn(tokenCookie().getValue());

        filter.filter(context);

        assertRejected();
    }

    @Test
    void rejectsAnInactiveAnonymousVisitor() {
        storedUser(UserType.ANONYMOUS, UserStatus.INACTIVE);
        sendCookies(sessionCookie());

        filter.filter(context);

        assertRejected();
    }

    @Test
    void acceptsAnActiveAnonymousVisitor() {
        UserDTO visitor = storedUser(UserType.ANONYMOUS, UserStatus.ACTIVE);
        sendCookies(sessionCookie());

        filter.filter(context);

        verify(context, never()).abortWith(any());
        assertEquals(visitor, currentUser.get());
    }

    private void assertRejected() {
        ArgumentCaptor<Response> answer = ArgumentCaptor.forClass(Response.class);
        verify(context).abortWith(answer.capture());
        assertEquals(401, answer.getValue().getStatus());
        verify(context, never()).setSecurityContext(any());
        assertNull(currentUser.get());
    }

    private UserDTO storedUser(UserType type, UserStatus status) {
        UserDTO user = user(type, status);
        when(userService.getUserById(USER_ID)).thenReturn(user);
        return user;
    }

    private static UserDTO user(UserType type, UserStatus status) {
        return new UserDTO(USER_ID, "ana@example.com", null, "Ana", "Petrovic", type, status, 0L);
    }

    private static Cookie tokenCookie() {
        return new Cookie("Authorization",
                "Bearer " + JwtUtils.generateToken(user(UserType.ADMIN, UserStatus.ACTIVE)));
    }

    private static Cookie sessionCookie() {
        return new Cookie("JSESSIONID", Long.toString(USER_ID));
    }

    private void sendCookies(Cookie... cookies) {
        when(request.getCookies()).thenReturn(cookies);
    }

    private void inject(String field, Object value) throws ReflectiveOperationException {
        var declared = AuthentificationFilter.class.getDeclaredField(field);
        declared.setAccessible(true);
        declared.set(filter, value);
    }
}
