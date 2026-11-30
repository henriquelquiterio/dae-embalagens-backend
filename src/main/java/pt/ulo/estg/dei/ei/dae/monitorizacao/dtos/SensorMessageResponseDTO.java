
package pt.ulo.estg.dei.ei.dae.monitorizacao.dtos;

import java.time.Instant;

public class SensorMessageResponseDTO {

    private String sensorId;
    private Instant timestamp;
    private String status;
    private Boolean alertGenerated;

    public SensorMessageResponseDTO() {
    }

    public SensorMessageResponseDTO(String sensorId,
                                    Instant timestamp,
                                    String status,
                                    Boolean alertGenerated) {

        this.sensorId = sensorId;
        this.timestamp = timestamp;
        this.status = status;
        this.alertGenerated = alertGenerated;
    }

    public String getSensorId() {
        return sensorId;
    }

    public void setSensorId(String sensorId) {
        this.sensorId = sensorId;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Boolean getAlertGenerated() {
        return alertGenerated;
    }

    public void setAlertGenerated(Boolean alertGenerated) {
        this.alertGenerated = alertGenerated;
    }
}
