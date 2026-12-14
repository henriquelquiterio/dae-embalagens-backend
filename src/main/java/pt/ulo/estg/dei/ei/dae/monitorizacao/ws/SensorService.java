
package pt.ulo.estg.dei.ei.dae.monitorizacao.ws;

import jakarta.ejb.EJB;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import pt.ulo.estg.dei.ei.dae.monitorizacao.dtos.SensorDTO;
import pt.ulo.estg.dei.ei.dae.monitorizacao.dtos.SensorMessageDTO;
import pt.ulo.estg.dei.ei.dae.monitorizacao.dtos.SensorMessageResponseDTO;
import pt.ulo.estg.dei.ei.dae.monitorizacao.dtos.SensorReadingDTO;
import pt.ulo.estg.dei.ei.dae.monitorizacao.dtos.ActiveSensorReadingDTO;

import pt.ulo.estg.dei.ei.dae.monitorizacao.ejbs.SensorBean;
import pt.ulo.estg.dei.ei.dae.monitorizacao.ejbs.SensorReadingBean;

import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Sensor;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.SensorReading;

import pt.ulo.estg.dei.ei.dae.monitorizacao.exceptions.MyEntityNotFoundException;
import pt.ulo.estg.dei.ei.dae.monitorizacao.exceptions.MyConstraintViolationException;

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

    // Listar todos os sensores
    @GET
    @Path("/")
    public Response getAllSensors() {

        return Response.ok(
                SensorDTO.from(sensorBean.findAll())
        ).build();
    }

    // Listar sensores associados a um volume
    @GET
    @Path("volume/{volumeCode}")
    public Response getSensorsByVolume(
            @PathParam("volumeCode") String volumeCode)
            throws MyEntityNotFoundException {

        return Response.ok(
                SensorDTO.from(
                        sensorBean.findByVolumeCode(volumeCode)
                )
        ).build();
    }

    // Receber mensagens dos sensores
    @POST
    @Path("{code}/messages")
    public Response receiveMessage(
            @PathParam("code") String code,
            SensorMessageDTO message)
            throws MyEntityNotFoundException,
            MyConstraintViolationException {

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
            throw new MyConstraintViolationException(
                    "Message is required");
        }

        if (!sensor.getType().equalsIgnoreCase("GPS")) {

            if (message.getUnit() == null ||
                    !sensor.getUnit().equalsIgnoreCase(
                            message.getUnit())) {

                throw new MyConstraintViolationException(
                        "Invalid unit");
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
                        reading.getTimestamp()
                                .toInstant(ZoneOffset.UTC),
                        "recorded",
                        sensorReadingBean.isAccelerationSensor(sensor)
                );

        return Response.ok(response).build();
    }

    // Consultar o histórico de um sensor
    @GET
    @Path("{code}/readings")
    public Response getReadings(
            @PathParam("code") String code)
            throws MyEntityNotFoundException {

        sensorBean.findByCode(code);

        return Response.ok(
                SensorReadingDTO.from(
                        sensorReadingBean.findBySensor(code)
                )
        ).build();
    }

    // EP03 - Endpoint com QueryParam
    @GET
    @Path("active/readings")
    public Response getActiveReadingsByQuery(
            @DefaultValue("temperature")
            @QueryParam("type") String type) {

        return getActiveReadings(type);
    }

    // Consultar as últimas leituras dos sensores ativos
    // Endpoint mantido para compatibilidade com o frontend
    @GET
    @Path("active/readings/{type}")
    public Response getActiveReadings(
            @PathParam("type") String type) {

        List<Sensor> sensors =
                sensorBean.findActiveByType(type);

        List<ActiveSensorReadingDTO> result =
                new ArrayList<>();

        for (Sensor sensor : sensors) {

            SensorReading reading =
                    sensorReadingBean.findLastReading(
                            sensor.getCode());

            if (reading == null) {
                continue;
            }

            ActiveSensorReadingDTO dto =
                    new ActiveSensorReadingDTO(
                            sensor.getCode(),
                            Long.parseLong(sensor.getVolume()
                                    .getOrder().getCode()),
                            Long.parseLong(sensor.getVolume().getCode()),
                            reading.getReadingValue(),
                            sensor.getUnit(),
                            reading.getTimestamp()
                                    .toInstant(ZoneOffset.UTC),
                            reading.getLatitude(),
                            reading.getLongitude()
                    );

            result.add(dto);
        }

        return Response.ok(result).build();
    }
}
