package pt.ulo.estg.dei.ei.dae.monitorizacao.ws;

import jakarta.ejb.EJB;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;

import pt.ulo.estg.dei.ei.dae.monitorizacao.dtos.ActiveSensorReadingDTO;
import pt.ulo.estg.dei.ei.dae.monitorizacao.dtos.SensorDTO;
import pt.ulo.estg.dei.ei.dae.monitorizacao.dtos.SensorMessageDTO;
import pt.ulo.estg.dei.ei.dae.monitorizacao.dtos.SensorMessageResponseDTO;
import pt.ulo.estg.dei.ei.dae.monitorizacao.dtos.SensorReadingDTO;

import pt.ulo.estg.dei.ei.dae.monitorizacao.ejbs.SensorBean;
import pt.ulo.estg.dei.ei.dae.monitorizacao.ejbs.SensorReadingBean;

import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Sensor;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.SensorReading;

import pt.ulo.estg.dei.ei.dae.monitorizacao.exceptions.MyConstraintViolationException;
import pt.ulo.estg.dei.ei.dae.monitorizacao.exceptions.MyEntityNotFoundException;
import pt.ulo.estg.dei.ei.dae.monitorizacao.exceptions.MyForbiddenException;
import pt.ulo.estg.dei.ei.dae.monitorizacao.exceptions.MyUnauthorizedException;

import pt.ulo.estg.dei.ei.dae.monitorizacao.security.AllowedRoles;
import pt.ulo.estg.dei.ei.dae.monitorizacao.security.AuthenticatedUser;
import pt.ulo.estg.dei.ei.dae.monitorizacao.security.Public;
import pt.ulo.estg.dei.ei.dae.monitorizacao.security.SecurityHelper;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

@Path("sensors")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class SensorService {

    @EJB
    private SensorBean sensorBean;

    @EJB
    private SensorReadingBean sensorReadingBean;

    // EP13 - Listar todos os sensores (apenas Manager)
    @GET
    @Path("/")
    @AllowedRoles({SecurityHelper.ROLE_MANAGER})
    public Response getAllSensors() {
        return Response.ok(
                SensorDTO.from(sensorBean.findAll())
        ).build();
    }

    // Listar sensores associados a um volume (Manager ou Client dono)
    @GET
    @Path("volume/{volumeCode}")
    @AllowedRoles({SecurityHelper.ROLE_MANAGER, SecurityHelper.ROLE_CLIENT})
    public Response getSensorsByVolume(
            @PathParam("volumeCode") String volumeCode,
            @Context SecurityContext securityContext)
            throws MyEntityNotFoundException, MyUnauthorizedException, MyForbiddenException {

        List<Sensor> sensors = sensorBean.findByVolumeCode(volumeCode);

        if (SecurityHelper.isClient(securityContext)) {
            AuthenticatedUser authUser = SecurityHelper.getAuthenticatedUser(securityContext);
            List<Sensor> ownSensors = new ArrayList<>();
            for (Sensor sensor : sensors) {
                Long ownerClientId = getOwnerClientId(sensor);
                if (ownerClientId != null && ownerClientId.equals(authUser.clientId())) {
                    ownSensors.add(sensor);
                }
            }
            if (!sensors.isEmpty() && ownSensors.isEmpty()) {
                throw new MyForbiddenException("Não tens permissão para aceder aos sensores deste volume.");
            }
            sensors = ownSensors;
        }

        return Response.ok(SensorDTO.from(sensors)).build();
    }

    // EP07 - Receber mensagens dos sensores (público: sensores não se autenticam)
    // Temporário: manter @Public quando renomearem para POST /api/sensors/{sensorId}/readings
    @POST
    @Path("{code}/messages")
    @Public
    public Response receiveMessage(
            @PathParam("code") String code,
            SensorMessageDTO message)
            throws MyEntityNotFoundException, MyConstraintViolationException {

        Sensor sensor = sensorBean.findByCode(code);

        if (!sensor.isActive()) {
            SensorMessageResponseDTO response =
                    new SensorMessageResponseDTO(
                            code,
                            Instant.now(),
                            "ignored",
                            null
                    );
            return Response.ok(response).build();
        }

        if (message == null) {
            throw new MyConstraintViolationException("Message is required");
        }

        if (!sensor.getType().equalsIgnoreCase("GPS")) {
            if (message.getUnit() == null ||
                    !sensor.getUnit().equalsIgnoreCase(message.getUnit())) {
                throw new MyConstraintViolationException("Invalid unit");
            }
        }

        SensorReading reading = sensorReadingBean.create(
                code,
                message.getValue(),
                message.getLatitude(),
                message.getLongitude()
        );

        if (reading == null) {
            return Response.ok(
                    new SensorMessageResponseDTO(
                            code,
                            Instant.now(),
                            "ignored",
                            null
                    )
            ).build();
        }

        SensorMessageResponseDTO response =
                new SensorMessageResponseDTO(
                        code,
                        reading.getTimestamp().toInstant(ZoneOffset.UTC),
                        "recorded",
                        sensorReadingBean.isAccelerationSensor(sensor)
                );

        return Response.ok(response).build();
    }

    // EP14 - Consultar o histórico de um sensor (Manager ou Client dono)
    @GET
    @Path("{code}/readings")
    @AllowedRoles({SecurityHelper.ROLE_MANAGER, SecurityHelper.ROLE_CLIENT})
    public Response getReadings(
            @PathParam("code") String code,
            @Context SecurityContext securityContext)
            throws MyEntityNotFoundException, MyUnauthorizedException, MyForbiddenException {

        Sensor sensor = sensorBean.findByCode(code);
        SecurityHelper.ensureClientAccess(securityContext, getOwnerClientId(sensor));

        return Response.ok(
                SensorReadingDTO.from(sensorReadingBean.findBySensor(code))
        ).build();
    }

    // EP15 - Últimas leituras dos sensores ativos com QueryParam (Manager ou Client)
    @GET
    @Path("active/readings")
    @AllowedRoles({SecurityHelper.ROLE_MANAGER, SecurityHelper.ROLE_CLIENT})
    public Response getActiveReadingsByQuery(
            @DefaultValue("temperature")
            @QueryParam("type") String type,
            @Context SecurityContext securityContext)
            throws MyUnauthorizedException {

        return buildActiveReadings(type, securityContext);
    }

    // EP15 - Últimas leituras dos sensores ativos por tipo (Manager ou Client)
    @GET
    @Path("active/readings/{type}")
    @AllowedRoles({SecurityHelper.ROLE_MANAGER, SecurityHelper.ROLE_CLIENT})
    public Response getActiveReadings(
            @PathParam("type") String type,
            @Context SecurityContext securityContext)
            throws MyUnauthorizedException {

        return buildActiveReadings(type, securityContext);
    }

    private Response buildActiveReadings(String type, SecurityContext securityContext)
            throws MyUnauthorizedException {

        AuthenticatedUser authUser = SecurityHelper.getAuthenticatedUser(securityContext);
        boolean isClient = SecurityHelper.ROLE_CLIENT.equals(authUser.role());

        List<Sensor> sensors = sensorBean.findActiveByType(type);
        List<ActiveSensorReadingDTO> result = new ArrayList<>();

        for (Sensor sensor : sensors) {
            if (isClient) {
                Long ownerClientId = getOwnerClientId(sensor);
                if (ownerClientId == null || !ownerClientId.equals(authUser.clientId())) {
                    continue;
                }
            }

            SensorReading reading = sensorReadingBean.findLastReading(sensor.getCode());
            if (reading == null) {
                continue;
            }

            ActiveSensorReadingDTO dto =
                    new ActiveSensorReadingDTO(
                            sensor.getCode(),
                            Long.parseLong(sensor.getVolume().getOrder().getCode()),
                            Long.parseLong(sensor.getVolume().getCode()),
                            reading.getReadingValue(),
                            sensor.getUnit(),
                            reading.getTimestamp().toInstant(ZoneOffset.UTC),
                            reading.getLatitude(),
                            reading.getLongitude()
                    );

            result.add(dto);
        }

        return Response.ok(result).build();
    }

    private Long getOwnerClientId(Sensor sensor) {
        if (sensor == null
                || sensor.getVolume() == null
                || sensor.getVolume().getOrder() == null
                || sensor.getVolume().getOrder().getClient() == null) {
            return null;
        }
        return sensor.getVolume().getOrder().getClient().getClientId();
    }
}