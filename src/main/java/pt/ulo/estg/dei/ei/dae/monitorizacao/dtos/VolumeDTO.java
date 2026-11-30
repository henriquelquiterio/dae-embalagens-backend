package pt.ulo.estg.dei.ei.dae.monitorizacao.dtos;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class VolumeDTO implements Serializable {
    private Long volumeId;
    private String packageType;
    private String status;
    private List<String> products = new ArrayList<>();
    private List<SensorDTO> sensors = new ArrayList<>();

    public VolumeDTO() {
    }

    public VolumeDTO(Long volumeId, String packageType, String status,
                     List<String> products, List<SensorDTO> sensors) {
        this.volumeId = volumeId;
        this.packageType = packageType;
        this.status = status;
        this.products = products != null ? products : new ArrayList<>();
        this.sensors = sensors != null ? sensors : new ArrayList<>();
    }

    public Long getVolumeId() {
        return volumeId;
    }

    public void setVolumeId(Long volumeId) {
        this.volumeId = volumeId;
    }

    public String getPackageType() {
        return packageType;
    }

    public void setPackageType(String packageType) {
        this.packageType = packageType;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public List<String> getProducts() {
        return products;
    }

    public void setProducts(List<String> products) {
        this.products = products;
    }

    public List<SensorDTO> getSensors() {
        return sensors;
    }

    public void setSensors(List<SensorDTO> sensors) {
        this.sensors = sensors;
    }
}