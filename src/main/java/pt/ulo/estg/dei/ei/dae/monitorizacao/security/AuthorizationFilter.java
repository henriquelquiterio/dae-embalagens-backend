package pt.ulo.estg.dei.ei.dae.monitorizacao.security;

import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ResourceInfo;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.ext.Provider;

import java.lang.reflect.Method;
import java.util.Map;

@Provider
@Priority(Priorities.AUTHORIZATION)
public class AuthorizationFilter implements ContainerRequestFilter {

    @Context
    private ResourceInfo resourceInfo;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        if ("OPTIONS".equalsIgnoreCase(requestContext.getMethod())) {
            return;
        }

        if (resourceInfo == null) {
            return;
        }

        Method resourceMethod = resourceInfo.getResourceMethod();
        Class<?> resourceClass = resourceInfo.getResourceClass();

        if ((resourceMethod != null && resourceMethod.isAnnotationPresent(Public.class))
                || (resourceClass != null && resourceClass.isAnnotationPresent(Public.class))) {
            return;
        }

        AllowedRoles allowedRoles = null;
        if (resourceMethod != null && resourceMethod.isAnnotationPresent(AllowedRoles.class)) {
            allowedRoles = resourceMethod.getAnnotation(AllowedRoles.class);
        } else if (resourceClass != null && resourceClass.isAnnotationPresent(AllowedRoles.class)) {
            allowedRoles = resourceClass.getAnnotation(AllowedRoles.class);
        }

        if (allowedRoles == null) {
            return;
        }

        SecurityContext securityContext = requestContext.getSecurityContext();
        if (securityContext == null || securityContext.getUserPrincipal() == null) {
            requestContext.abortWith(
                    Response.status(Response.Status.UNAUTHORIZED)
                            .type(MediaType.APPLICATION_JSON)
                            .entity(Map.of("error", "Autenticação obrigatória."))
                            .build()
            );
            return;
        }

        for (String role : allowedRoles.value()) {
            if (securityContext.isUserInRole(role)) {
                return;
            }
        }

        requestContext.abortWith(
                Response.status(Response.Status.FORBIDDEN)
                        .type(MediaType.APPLICATION_JSON)
                        .entity(Map.of("error", "Acesso negado: perfil sem permissão para este recurso."))
                        .build()
        );
    }
}