package pt.ulo.estg.dei.ei.dae.monitorizacao.security;

import java.security.Principal;

public record AuthenticatedUser(String username, String role, Long clientId) implements Principal {
    @Override
    public String getName() {
        return username;
    }
}