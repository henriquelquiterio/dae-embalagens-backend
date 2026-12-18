package pt.ulo.estg.dei.ei.dae.monitorizacao.exceptions.mappers;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import pt.ulo.estg.dei.ei.dae.monitorizacao.exceptions.MyUnauthorizedException;

import java.util.Map;

@Provider
public class MyUnauthorizedExceptionMapper implements ExceptionMapper<MyUnauthorizedException> {
    @Override
    public Response toResponse(MyUnauthorizedException e) {
        String message = e.getMessage() != null ? e.getMessage() : "Não autenticado.";
        return Response.status(Response.Status.UNAUTHORIZED)
                .type(MediaType.APPLICATION_JSON)
                .entity(Map.of("error", message))
                .build();
    }
}
