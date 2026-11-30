package pt.ulo.estg.dei.ei.dae.monitorizacao.dtos;

import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Sensor;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SensorDTO implements Serializable {
    private String id;
    private String type;
    private Boolean active;

    public SensorDTO() {
    }

    public SensorDTO(String id, String type, Boolean active) {
        this.id = id;
        this.type = type;
        this.active = active;
    }

    public static SensorDTO from(Sensor sensor) {
        return new SensorDTO(
                sensor.getCode(),
                sensor.getType() != null ? sensor.getType().toLowerCase(Locale.ROOT) : null,
                sensor.isActive()
        );
    }

    public static List<SensorDTO> from(List<Sensor> sensors) {
        List<SensorDTO> dtos = new ArrayList<>();
        for (Sensor sensor : sensors) {
            dtos.add(from(sensor));
        }
        return dtos;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Boolean getActive() {
        return active;
    }

    public boolean isActive() {
        return Boolean.TRUE.equals(active);
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}