package pt.ulo.estg.dei.ei.dae.monitorizacao.ws;

import jakarta.ejb.EJB;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import pt.ulo.estg.dei.ei.dae.monitorizacao.dtos.LoginDTO;
import pt.ulo.estg.dei.ei.dae.monitorizacao.dtos.UserDTO;
import pt.ulo.estg.dei.ei.dae.monitorizacao.ejbs.UserBean;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Client;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.User;
import pt.ulo.estg.dei.ei.dae.monitorizacao.exceptions.MyUnauthorizedException;
import pt.ulo.estg.dei.ei.dae.monitorizacao.security.AuthenticatedUser;
import pt.ulo.estg.dei.ei.dae.monitorizacao.security.JwtService;
import pt.ulo.estg.dei.ei.dae.monitorizacao.security.Public;
import pt.ulo.estg.dei.ei.dae.monitorizacao.security.SecurityHelper;

import java.util.Map;

@Path("/auth")
public class AuthService {

    @EJB
    private UserBean userBean;

    @Inject
    private JwtService jwtService;

    // EP01 - Autenticação e obtenção de JWT em texto simples
    @POST
    @Path("/login")
    @Public
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.TEXT_PLAIN)
    public Response login(LoginDTO loginDTO) {
        if (loginDTO == null
                || loginDTO.getUsername() == null || loginDTO.getUsername().isBlank()
                || loginDTO.getPassword() == null || loginDTO.getPassword().isBlank()) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .type(MediaType.APPLICATION_JSON)
                    .entity(Map.of("error", "Credenciais inválidas."))
                    .build();
        }

        User user = userBean.authenticate(loginDTO.getUsername().trim(), loginDTO.getPassword());
        if (user == null) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .type(MediaType.APPLICATION_JSON)
                    .entity(Map.of("error", "Credenciais inválidas."))
                    .build();
        }

        String role = userBean.getRole(user);
        Long clientId = (user instanceof Client client) ? client.getClientId() : null;
        String token = jwtService.generateToken(user.getUsername(), role, clientId);

        return Response.ok(token, MediaType.TEXT_PLAIN).build();
    }

    // EP02 - Consultar dados do utilizador autenticado
    @GET
    @Path("/user")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getAuthenticatedUser(@Context SecurityContext securityContext)
            throws MyUnauthorizedException {
        AuthenticatedUser authUser = SecurityHelper.getAuthenticatedUser(securityContext);
        User user = userBean.find(authUser.username());
        if (user == null) {
            throw new MyUnauthorizedException("Utilizador autenticado já não existe.");
        }
        return Response.ok(UserDTO.from(user)).build();
    }
}