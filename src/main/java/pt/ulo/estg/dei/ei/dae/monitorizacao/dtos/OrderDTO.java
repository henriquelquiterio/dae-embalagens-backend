package pt.ulo.estg.dei.ei.dae.monitorizacao.dtos;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class OrderDTO implements Serializable {
    private Long orderId;
    private Long clientId;
    private String clientName;
    private String status;
    private List<VolumeDTO> volumes = new ArrayList<>();

    public OrderDTO() {
    }

    public OrderDTO(Long orderId, Long clientId, String clientName,
                    String status, List<VolumeDTO> volumes) {
        this.orderId = orderId;
        this.clientId = clientId;
        this.clientName = clientName;
        this.status = status;
        this.volumes = volumes != null ? volumes : new ArrayList<>();
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public Long getClientId() {
        return clientId;
    }

    public void setClientId(Long clientId) {
        this.clientId = clientId;
    }

    public String getClientName() {
        return clientName;
    }

    public void setClientName(String clientName) {
        this.clientName = clientName;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public List<VolumeDTO> getVolumes() {
        return volumes;
    }

    public void setVolumes(List<VolumeDTO> volumes) {
        this.volumes = volumes;
    }
}
