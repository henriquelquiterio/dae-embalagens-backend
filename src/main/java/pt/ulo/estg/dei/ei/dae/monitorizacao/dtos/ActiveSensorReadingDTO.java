
package pt.ulo.estg.dei.ei.dae.monitorizacao.dtos;

import java.time.Instant;

public class ActiveSensorReadingDTO {

    private String sensorId;
    private Long orderId;
    private Long volumeId;
    private Double lastReading;
    private String unit;
    private Instant timestamp;

    public ActiveSensorReadingDTO() {
    }

    public ActiveSensorReadingDTO(String sensorId,
                                  Long orderId,
                                  Long volumeId,
                                  Double lastReading,
                                  String unit,
                                  Instant timestamp) {

        this.sensorId = sensorId;
        this.orderId = orderId;
        this.volumeId = volumeId;
        this.lastReading = lastReading;
        this.unit = unit;
        this.timestamp = timestamp;
    }

    public String getSensorId() {
        return sensorId;
    }

    public void setSensorId(String sensorId) {
        this.sensorId = sensorId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public Long getVolumeId() {
        return volumeId;
    }

    public void setVolumeId(Long volumeId) {
        this.volumeId = volumeId;
    }

    public Double getLastReading() {
        return lastReading;
    }

    public void setLastReading(Double lastReading) {
        this.lastReading = lastReading;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }
}
