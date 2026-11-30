
package pt.ulo.estg.dei.ei.dae.monitorizacao.dtos;

import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.SensorReading;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SensorReadingDTO {

    private Long id;
    private String sensorId;
    private Double value;
    private String unit;
    private Double latitude;
    private Double longitude;
    private LocalDateTime timestamp;

    public SensorReadingDTO() {
    }

    public SensorReadingDTO(Long id, String sensorId,
                            Double value, String unit,
                            Double latitude, Double longitude,
                            LocalDateTime timestamp) {

        this.id = id;
        this.sensorId = sensorId;
        this.value = value;
        this.unit = unit;
        this.latitude = latitude;
        this.longitude = longitude;
        this.timestamp = timestamp;
    }

    public static SensorReadingDTO from(SensorReading reading) {
        return new SensorReadingDTO(
                reading.getId(),
                reading.getSensor().getCode(),
                reading.getReadingValue(),
                reading.getSensor().getUnit(),
                reading.getLatitude(),
                reading.getLongitude(),
                reading.getTimestamp()
        );
    }

    public static List<SensorReadingDTO> from(
            List<SensorReading> readings) {

        List<SensorReadingDTO> dtos = new ArrayList<>();

        for (SensorReading reading : readings) {
            dtos.add(from(reading));
        }

        return dtos;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSensorId() {
        return sensorId;
    }

    public void setSensorId(String sensorId) {
        this.sensorId = sensorId;
    }

    public Double getValue() {
        return value;
    }

    public void setValue(Double value) {
        this.value = value;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
}
