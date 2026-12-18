package pt.ulo.estg.dei.ei.dae.monitorizacao.exceptions.mappers;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import pt.ulo.estg.dei.ei.dae.monitorizacao.exceptions.MyForbiddenException;

import java.util.Map;

@Provider
public class MyForbiddenExceptionMapper implements ExceptionMapper<MyForbiddenException> {
    @Override
    public Response toResponse(MyForbiddenException e) {
        String message = e.getMessage() != null ? e.getMessage() : "Acesso negado.";
        return Response.status(Response.Status.FORBIDDEN)
                .type(MediaType.APPLICATION_JSON)
                .entity(Map.of("error", message))
                .build();
    }
}