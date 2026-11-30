
package pt.ulo.estg.dei.ei.dae.monitorizacao.ws;

import jakarta.ejb.EJB;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import pt.ulo.estg.dei.ei.dae.monitorizacao.dtos.SensorMessageDTO;
import pt.ulo.estg.dei.ei.dae.monitorizacao.dtos.SensorMessageResponseDTO;
import pt.ulo.estg.dei.ei.dae.monitorizacao.dtos.SensorReadingDTO;
import pt.ulo.estg.dei.ei.dae.monitorizacao.dtos.ActiveSensorReadingDTO;
import pt.ulo.estg.dei.ei.dae.monitorizacao.ejbs.SensorBean;
import pt.ulo.estg.dei.ei.dae.monitorizacao.ejbs.SensorReadingBean;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Sensor;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.SensorReading;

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

    @POST
    @Path("{code}/messages")
    public Response receiveMessage(
            @PathParam("code") String code,
            SensorMessageDTO message) {

        Sensor sensor = sensorBean.findByCode(code);

        if (sensor == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("Sensor not found")
                    .build();
        }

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
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("Message is required")
                    .build();
        }

        if (!sensor.getType().equalsIgnoreCase("GPS")) {

            if (message.getUnit() == null ||
                    !sensor.getUnit().equalsIgnoreCase(
                            message.getUnit())) {

                return Response.status(Response.Status.BAD_REQUEST)
                        .entity("Invalid unit")
                        .build();
            }
        }

        boolean gps = sensor.getType().equalsIgnoreCase("GPS");

        if (gps) {

            if (message.getLatitude() == null ||
                    message.getLongitude() == null ||
                    message.getValue() != null ||
                    !Double.isFinite(message.getLatitude()) ||
                    !Double.isFinite(message.getLongitude()) ||
                    message.getLatitude() < -90 ||
                    message.getLatitude() > 90 ||
                    message.getLongitude() < -180 ||
                    message.getLongitude() > 180) {

                return Response.status(Response.Status.BAD_REQUEST)
                        .entity("Invalid GPS reading")
                        .build();
            }

        } else {

            if (message.getValue() == null ||
                    !Double.isFinite(message.getValue()) ||
                    message.getLatitude() != null ||
                    message.getLongitude() != null) {

                return Response.status(Response.Status.BAD_REQUEST)
                        .entity("Invalid reading value")
                        .build();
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

    @GET
    @Path("{code}/readings")
    public Response getReadings(
            @PathParam("code") String code) {

        Sensor sensor = sensorBean.findByCode(code);

        if (sensor == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("Sensor not found")
                    .build();
        }

        return Response.ok(
                SensorReadingDTO.from(
                        sensorReadingBean.findBySensor(code)
                )
        ).build();
    }

    @GET
    @Path("active/readings/{type}")
    public Response getActiveReadings(
            @PathParam("type") String type) {

        List<Sensor> sensors = sensorBean.findActiveByType(type);

        List<ActiveSensorReadingDTO> result = new ArrayList<>();

        for (Sensor sensor : sensors) {

            SensorReading reading =
                    sensorReadingBean.findLastReading(sensor.getCode());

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
                            reading.getTimestamp().toInstant(ZoneOffset.UTC)
                    );

            result.add(dto);
        }

        return Response.ok(result).build();
    }
}
