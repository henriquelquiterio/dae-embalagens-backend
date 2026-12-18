package pt.ulo.estg.dei.ei.dae.monitorizacao.security;

import jakarta.ws.rs.core.SecurityContext;
import pt.ulo.estg.dei.ei.dae.monitorizacao.exceptions.MyForbiddenException;
import pt.ulo.estg.dei.ei.dae.monitorizacao.exceptions.MyUnauthorizedException;

public final class SecurityHelper {
    public static final String ROLE_CLIENT = "Client";
    public static final String ROLE_MANAGER = "Manager";
    public static final String ROLE_LOGISTICS = "LogisticsOperator";

    private SecurityHelper() {
    }

    public static AuthenticatedUser getAuthenticatedUser(SecurityContext securityContext)
            throws MyUnauthorizedException {
        if (securityContext == null || !(securityContext.getUserPrincipal() instanceof AuthenticatedUser user)) {
            throw new MyUnauthorizedException("Utilizador não autenticado.");
        }
        return user;
    }

    public static boolean isClient(SecurityContext securityContext) {
        return securityContext != null && securityContext.isUserInRole(ROLE_CLIENT);
    }

    public static boolean isManager(SecurityContext securityContext) {
        return securityContext != null && securityContext.isUserInRole(ROLE_MANAGER);
    }

    public static boolean isLogisticsOperator(SecurityContext securityContext) {
        return securityContext != null && securityContext.isUserInRole(ROLE_LOGISTICS);
    }

    public static Long getCurrentClientId(SecurityContext securityContext) throws MyUnauthorizedException {
        return getAuthenticatedUser(securityContext).clientId();
    }

    public static void ensureClientAccess(SecurityContext securityContext, Long resourceClientId)
            throws MyUnauthorizedException, MyForbiddenException {
        AuthenticatedUser user = getAuthenticatedUser(securityContext);
        if (ROLE_CLIENT.equals(user.role())) {
            if (resourceClientId == null || !resourceClientId.equals(user.clientId())) {
                throw new MyForbiddenException("Não tens permissão para aceder a recursos de outro cliente.");
            }
        }
    }
}