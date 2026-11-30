package pt.ulo.estg.dei.ei.dae.monitorizacao.dtos;

import java.io.Serializable;

public class StatusUpdateDTO implements Serializable {
    private String status;

    public StatusUpdateDTO() {
    }

    public StatusUpdateDTO(String status) {
        this.status = status;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
