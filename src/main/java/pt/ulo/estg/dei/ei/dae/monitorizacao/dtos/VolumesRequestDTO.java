package pt.ulo.estg.dei.ei.dae.monitorizacao.dtos;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class VolumesRequestDTO implements Serializable {
    private List<VolumeDTO> volumes = new ArrayList<>();

    public VolumesRequestDTO() {
    }

    public List<VolumeDTO> getVolumes() {
        return volumes;
    }

    public void setVolumes(List<VolumeDTO> volumes) {
        this.volumes = volumes;
    }
}
