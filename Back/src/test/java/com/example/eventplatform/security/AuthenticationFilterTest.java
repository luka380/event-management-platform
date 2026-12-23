package com.example.eventplatform.security;

import com.example.eventplatform.config.AppConfig;
import com.example.eventplatform.model.entity.AnonymousUser;
import com.example.eventplatform.model.entity.RegisteredUser;
import com.example.eventplatform.model.entity.UserStatus;
import com.example.eventplatform.services.UserService;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.core.Cookie;
import jakarta.ws.rs.core.MultivaluedHashMap;
import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.NewCookie;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Arrays;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthenticationFilterTest {
    private static final long USER_ID = 7;
    private static final long VISITOR_ID = 8;

    private final UserService userService = mock(UserService.class);
    private final ContainerRequestContext context = mock(ContainerRequestContext.class);
    private final CurrentUser currentUser = new CurrentUser();
    private final AuthenticationFilter filter = new AuthenticationFilter();

    @BeforeEach
    void injectDependencies() {
        filter.userService = userService;
        filter.currentUser = currentUser;
        filter.cookies = new Cookies();
        filter.cookies.config = new AppConfig();
        when(userService.findRegistered(any())).thenReturn(Optional.empty());
        when(userService.findVisitor(any())).thenReturn(Optional.empty());
    }

    @Test
    void acceptsAnActiveUserWithATokenCookie() {
        RegisteredUser user = storedUser(UserStatus.ACTIVE);
        sendCookies(loginCookie(user), visitorCookie(storedVisitor(UserStatus.ACTIVE)));

        filter.filter(context);

        verify(context, never()).abortWith(any());
        assertEquals(user, currentUser.getRegistered());
    }

    @Test
    void acceptsAnActiveUserWithATokenInTheHeader() {
        RegisteredUser user = storedUser(UserStatus.ACTIVE);
        sendCookies();
        when(context.getHeaderString("Authorization")).thenReturn("Bearer " + JwtUtils.generateToken(user));

        filter.filter(context);

        verify(context, never()).abortWith(any());
        assertEquals(user, currentUser.getRegistered());
    }

    @Test
    void rejectsAUserDeactivatedAfterLogin() {
        RegisteredUser user = storedUser(UserStatus.ACTIVE);
        sendCookies(loginCookie(user), visitorCookie(storedVisitor(UserStatus.ACTIVE)));
        user.setUserStatus(UserStatus.INACTIVE);

        filter.filter(context);

        assertRejected();
    }

    @Test
    void rejectsAnInactiveUserWithATokenInTheHeader() {
        RegisteredUser user = storedUser(UserStatus.INACTIVE);
        sendCookies(visitorCookie(storedVisitor(UserStatus.ACTIVE)));
        when(context.getHeaderString("Authorization")).thenReturn("Bearer " + JwtUtils.generateToken(user));

        filter.filter(context);

        assertRejected();
    }

    @Test
    void rejectsATokenFromBeforeThePasswordChanged() {
        RegisteredUser user = storedUser(UserStatus.ACTIVE);
        sendCookies(loginCookie(user));
        user.setTokenVersion(user.getTokenVersion() + 1);

        filter.filter(context);

        assertRejected();
    }

    @Test
    void rejectsADeletedUserAndAnUnreadableToken() {
        RegisteredUser deleted = new RegisteredUser();
        deleted.setId(99L);
        sendCookies(loginCookie(deleted));
        filter.filter(context);
        assertRejected();

        sendCookies(new Cookie.Builder(Cookies.LOGIN).value("7").build());
        filter.filter(context);
        assertNull(currentUser.getId());
    }

    @Test
    void aVisitorTokenDoesNotLogAnybodyIn() {
        AnonymousUser visitor = storedVisitor(UserStatus.ACTIVE);
        sendCookies(new Cookie.Builder(Cookies.LOGIN).value(JwtUtils.generateToken(visitor)).build());

        filter.filter(context);

        assertRejected();
    }

    @Test
    void rejectsAnInactiveAnonymousVisitor() {
        sendCookies(visitorCookie(storedVisitor(UserStatus.INACTIVE)));

        filter.filter(context);

        assertRejected();
    }

    @Test
    void acceptsAnActiveAnonymousVisitor() {
        sendCookies(visitorCookie(storedVisitor(UserStatus.ACTIVE)));

        filter.filter(context);

        verify(context, never()).abortWith(any());
        assertEquals(VISITOR_ID, currentUser.getId());
        assertNull(currentUser.getRegistered());
    }

    @Test
    void aPlainIdDoesNotIdentifyAVisitor() {
        storedVisitor(UserStatus.ACTIVE);
        sendCookies(new Cookie.Builder(Cookies.VISITOR).value(Long.toString(VISITOR_ID)).build());

        filter.filter(context);

        verify(context, never()).abortWith(any());
        assertNull(currentUser.getId());
    }

    @Test
    void onlyANewVisitorGetsACookie() {
        MultivaluedMap<String, Object> headers = new MultivaluedHashMap<>();
        ContainerResponseContext response = mock(ContainerResponseContext.class);
        when(response.getHeaders()).thenReturn(headers);

        filter.filter(context, response);
        assertTrue(headers.isEmpty());

        currentUser.setNewVisitor(storedVisitor(UserStatus.ACTIVE));
        filter.filter(context, response);
        NewCookie cookie = (NewCookie) headers.getFirst("Set-Cookie");
        assertEquals(VISITOR_ID, JwtUtils.parseToken(cookie.getValue(), JwtUtils.Kind.VISITOR).userId());
        assertTrue(cookie.isHttpOnly() && cookie.isSecure());
    }

    private void assertRejected() {
        ArgumentCaptor<Response> answer = ArgumentCaptor.forClass(Response.class);
        verify(context).abortWith(answer.capture());
        assertEquals(401, answer.getValue().getStatus());
        NewCookie removed = answer.getValue().getCookies().get(Cookies.LOGIN);
        assertEquals("", removed.getValue());
        assertEquals(0, removed.getMaxAge());
        assertNull(currentUser.getId());
    }

    private RegisteredUser storedUser(UserStatus status) {
        RegisteredUser user = new RegisteredUser();
        user.setId(USER_ID);
        user.setUserStatus(status);
        when(userService.findRegistered(USER_ID)).thenReturn(Optional.of(user));
        return user;
    }

    private AnonymousUser storedVisitor(UserStatus status) {
        AnonymousUser visitor = new AnonymousUser();
        visitor.setId(VISITOR_ID);
        visitor.setUserStatus(status);
        when(userService.findVisitor(VISITOR_ID)).thenReturn(Optional.of(visitor));
        return visitor;
    }

    private static Cookie loginCookie(RegisteredUser user) {
        return new Cookie.Builder(Cookies.LOGIN).value(JwtUtils.generateToken(user)).build();
    }

    private static Cookie visitorCookie(AnonymousUser visitor) {
        return new Cookie.Builder(Cookies.VISITOR).value(JwtUtils.generateToken(visitor)).build();
    }

    private void sendCookies(Cookie... cookies) {
        when(context.getCookies()).thenReturn(Arrays.stream(cookies)
                .collect(Collectors.toMap(Cookie::getName, Function.identity())));
    }
}
