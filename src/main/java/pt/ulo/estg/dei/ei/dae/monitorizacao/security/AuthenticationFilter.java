package pt.ulo.estg.dei.ei.dae.monitorizacao.security;

import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ResourceInfo;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.ext.Provider;
import pt.ulo.estg.dei.ei.dae.monitorizacao.exceptions.MyUnauthorizedException;

import java.lang.reflect.Method;
import java.security.Principal;
import java.util.Map;

@Provider
@Priority(Priorities.AUTHENTICATION)
public class AuthenticationFilter implements ContainerRequestFilter {

    @Inject
    private JwtService jwtService;

    @Context
    private ResourceInfo resourceInfo;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        String method = requestContext.getMethod();
        if ("OPTIONS".equalsIgnoreCase(method)) {
            return;
        }

        if (isPublicEndpoint(requestContext, method)) {
            return;
        }

        String authHeader = requestContext.getHeaderString(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || authHeader.length() < 7 || !authHeader.regionMatches(true, 0, "Bearer ", 0, 7)) {
            abortUnauthorized(requestContext, "Token de autenticação em falta ou inválido.");
            return;
        }

        String token = authHeader.substring(7).trim();
        if (token.isEmpty()) {
            abortUnauthorized(requestContext, "Token de autenticação vazio.");
            return;
        }

        AuthenticatedUser authenticatedUser;
        try {
            authenticatedUser = jwtService.validateToken(token);
        } catch (MyUnauthorizedException e) {
            abortUnauthorized(requestContext, e.getMessage());
            return;
        }

        SecurityContext currentContext = requestContext.getSecurityContext();
        requestContext.setSecurityContext(new SecurityContext() {
            @Override
            public Principal getUserPrincipal() {
                return authenticatedUser;
            }

            @Override
            public boolean isUserInRole(String role) {
                return authenticatedUser.role().equals(role);
            }

            @Override
            public boolean isSecure() {
                return currentContext != null && currentContext.isSecure();
            }

            @Override
            public String getAuthenticationScheme() {
                return "Bearer";
            }
        });
    }

    private boolean isPublicEndpoint(ContainerRequestContext requestContext, String method) {
        if (resourceInfo != null) {
            Method resourceMethod = resourceInfo.getResourceMethod();
            if (resourceMethod != null && resourceMethod.isAnnotationPresent(Public.class)) {
                return true;
            }
            Class<?> resourceClass = resourceInfo.getResourceClass();
            if (resourceClass != null && resourceClass.isAnnotationPresent(Public.class)) {
                return true;
            }
        }

        String path = normalizePath(requestContext.getUriInfo().getPath());
        if ("POST".equalsIgnoreCase(method) && "auth/login".equals(path)) {
            return true;
        }
        // EP07: envio de leituras pelos sensores (sem autenticação)
        return "POST".equalsIgnoreCase(method) && path.matches("^sensors/[^/]+/readings$");
    }

    private String normalizePath(String path) {
        if (path == null) {
            return "";
        }
        String normalized = path;
        if (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        if (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    private void abortUnauthorized(ContainerRequestContext requestContext, String message) {
        requestContext.abortWith(
                Response.status(Response.Status.UNAUTHORIZED)
                        .type(MediaType.APPLICATION_JSON)
                        .entity(Map.of("error", message))
                        .build()
        );
    }
}