package com.example.eventplatform.security;

import com.example.eventplatform.errors.ApiException;
import com.example.eventplatform.errors.ErrorCode;
import com.example.eventplatform.model.entity.BaseUser;
import com.example.eventplatform.model.entity.RegisteredUser;
import com.example.eventplatform.services.UserService;
import io.jsonwebtoken.JwtException;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.core.Cookie;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;

/** Finds out who sent a request, and gives new visitors their cookie. */
@Provider
@Priority(Priorities.AUTHENTICATION)
public class AuthenticationFilter implements ContainerRequestFilter, ContainerResponseFilter {
    private static final String BEARER = "Bearer ";

    @Inject
    UserService userService;
    @Inject
    CurrentUser currentUser;
    @Inject
    Cookies cookies;

    @Override
    public void filter(ContainerRequestContext request) {
        String header = request.getHeaderString(HttpHeaders.AUTHORIZATION);
        String loginToken = header != null && header.startsWith(BEARER)
                ? header.substring(BEARER.length())
                : cookieValue(request, Cookies.LOGIN);
        String visitorToken = cookieValue(request, Cookies.VISITOR);

        if (loginToken != null) {
            RegisteredUser user = findUser(loginToken);
            if (user == null) {
                reject(request);
                return;
            }
            currentUser.set(user);
        } else if (visitorToken != null) {
            BaseUser visitor = findVisitor(visitorToken);
            if (visitor != null && !visitor.isActive()) {
                reject(request);
                return;
            }
            // An unknown visitor simply becomes a new one when they first do something that is counted.
            currentUser.set(visitor);
        }
    }

    @Override
    public void filter(ContainerRequestContext request, ContainerResponseContext response) {
        if (currentUser.getNewVisitor() != null) {
            response.getHeaders().add(HttpHeaders.SET_COOKIE, cookies.visitor(currentUser.getNewVisitor()));
        }
    }

    /** Status and version come from the database, so deactivating a user takes effect on their next request. */
    private RegisteredUser findUser(String token) {
        try {
            JwtUtils.Token login = JwtUtils.parseToken(token, JwtUtils.Kind.LOGIN);
            return userService.findRegistered(login.userId())
                    .filter(user -> user.isActive() && user.getTokenVersion() == login.version())
                    .orElse(null);
        } catch (JwtException e) {
            return null;
        }
    }

    private BaseUser findVisitor(String token) {
        try {
            return userService.findVisitor(JwtUtils.parseToken(token, JwtUtils.Kind.VISITOR).userId()).orElse(null);
        } catch (JwtException e) {
            return null;
        }
    }

    /** Also removes the login cookie, so the next request comes from an ordinary visitor. */
    private void reject(ContainerRequestContext request) {
        request.abortWith(Response.fromResponse(new ApiException(ErrorCode.UNAUTHENTICATED).toResponse())
                .cookie(cookies.removed(Cookies.LOGIN))
                .build());
    }

    private static String cookieValue(ContainerRequestContext request, String name) {
        Cookie cookie = request.getCookies().get(name);
        return cookie == null ? null : cookie.getValue();
    }
}
