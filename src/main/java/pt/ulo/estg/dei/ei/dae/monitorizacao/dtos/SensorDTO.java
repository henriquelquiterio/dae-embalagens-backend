package pt.ulo.estg.dei.ei.dae.monitorizacao.dtos;

import java.io.Serializable;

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

    public void setActive(Boolean active) {
        this.active = active;
    }
}