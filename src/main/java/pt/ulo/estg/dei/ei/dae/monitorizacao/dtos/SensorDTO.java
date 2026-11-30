
package pt.ulo.estg.dei.ei.dae.monitorizacao.dtos;

import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Sensor;

import java.util.ArrayList;
import java.util.List;

public class SensorDTO {

    private String id;
    private String type;
    private boolean active;

    public SensorDTO() {
    }

    public SensorDTO(String id, String type, boolean active) {
        this.id = id;
        this.type = type;
        this.active = active;
    }

    public static SensorDTO from(Sensor sensor) {
        return new SensorDTO(
                sensor.getCode(),
                sensor.getType().toLowerCase(java.util.Locale.ROOT),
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

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
