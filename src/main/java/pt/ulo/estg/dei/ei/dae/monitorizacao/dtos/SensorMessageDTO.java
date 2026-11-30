
package pt.ulo.estg.dei.ei.dae.monitorizacao.dtos;

public class SensorMessageDTO {

    private Double value;
    private String unit;
    private Double latitude;
    private Double longitude;

    public SensorMessageDTO() {
    }

    public SensorMessageDTO(Double value, String unit,
                            Double latitude, Double longitude) {
        this.value = value;
        this.unit = unit;
        this.latitude = latitude;
        this.longitude = longitude;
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
}
