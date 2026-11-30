package pt.ulo.estg.dei.ei.dae.monitorizacao.ejbs;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import pt.ulo.estg.dei.ei.dae.monitorizacao.dtos.SensorDTO;
import pt.ulo.estg.dei.ei.dae.monitorizacao.dtos.VolumeDTO;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Order;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Sensor;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Volume;

import java.util.ArrayList;
import java.util.List;

@Stateless
public class VolumeBean {
    @PersistenceContext
    private EntityManager entityManager;

    public Volume create(String code, String description, String status,
                         Double minTemperature, Double maxTemperature, String orderCode) {
        List<Order> orders = entityManager.createQuery(
                        "SELECT o FROM Order o WHERE o.code = :code", Order.class)
                .setParameter("code", orderCode)
                .getResultList();

        if (orders.isEmpty()) {
            throw new IllegalArgumentException("Encomenda não encontrada: " + orderCode);
        }

        Order order = orders.get(0);
        Volume volume = new Volume(code, description, status, minTemperature, maxTemperature, order);
        entityManager.persist(volume);
        order.getVolumes().add(volume);
        return volume;
    }

    public Volume createVolumeForOrder(Order order, VolumeDTO dto) {
        String volCode = dto.getVolumeId() != null ? String.valueOf(dto.getVolumeId()) : null;

        if (volCode != null && findInOrder(order, volCode) != null) {
            throw new IllegalStateException("O volume " + volCode + " já existe na encomenda " + order.getCode());
        }

        if (dto.getSensors() != null) {
            for (SensorDTO sDto : dto.getSensors()) {
                if (sDto.getId() != null && findSensorByCode(sDto.getId()) != null) {
                    throw new IllegalStateException("O sensor " + sDto.getId() + " já existe noutro volume.");
                }
            }
        }

        String description = buildDescription(dto);
        String status = dto.getStatus() != null ? dto.getStatus() : "in_transit";
        Volume volume = new Volume(volCode, description, status, null, null, order);

        entityManager.persist(volume);
        if (order.getVolumes() != null) {
            order.getVolumes().add(volume);
        }

        if (dto.getSensors() != null) {
            for (SensorDTO sDto : dto.getSensors()) {
                String unit = inferUnit(sDto.getType());
                Sensor sensor = new Sensor(sDto.getId(), sDto.getType(), unit, volume);
                boolean active = sDto.getActive() != null ? sDto.getActive() : true;
                sensor.setActive(active);
                entityManager.persist(sensor);
                if (volume.getSensors() != null) {
                    volume.getSensors().add(sensor);
                }
            }
        }

        return volume;
    }

    public List<Long> addVolumesToOrder(Order order, List<VolumeDTO> volumeDTOs) {
        List<Long> addedIds = new ArrayList<>();
        for (VolumeDTO dto : volumeDTOs) {
            Volume created = createVolumeForOrder(order, dto);
            addedIds.add(dto.getVolumeId() != null ? dto.getVolumeId() : created.getId());
        }
        return addedIds;
    }

    public Volume find(String code) {
        List<Volume> results = entityManager.createQuery(
                        "SELECT v FROM Volume v WHERE v.code = :code", Volume.class)
                .setParameter("code", code)
                .getResultList();
        return results.isEmpty() ? null : results.get(0);
    }

    public Volume findInOrder(Order order, String volumeId) {
        if (order.getVolumes() == null) {
            return null;
        }
        for (Volume v : order.getVolumes()) {
            if (volumeId.equals(v.getCode()) || ("VOL-" + volumeId).equals(v.getCode()) || volumeId.equals(String.valueOf(v.getId()))) {
                return v;
            }
        }
        return null;
    }

    public List<Volume> getAll() {
        return entityManager.createNamedQuery("getAllVolumes", Volume.class).getResultList();
    }

    public List<Volume> getByOrder(String orderCode) {
        return entityManager.createQuery(
                        "SELECT v FROM Volume v WHERE v.order.code = :code ORDER BY v.code",
                        Volume.class)
                .setParameter("code", orderCode)
                .getResultList();
    }

    public Volume updateStatus(String code, String status) {
        Volume volume = find(code);
        if (volume == null) {
            throw new IllegalArgumentException("Volume não encontrado: " + code);
        }
        volume.setStatus(status);
        return entityManager.merge(volume);
    }

    public List<String> updateStatusAndDeactivateSensors(Order order, Volume volume, String newStatus) {
        List<String> deactivatedSensors = new ArrayList<>();

        if ("delivered".equalsIgnoreCase(volume.getStatus())) {
            return deactivatedSensors;
        }

        volume.setStatus(newStatus);

        if ("delivered".equalsIgnoreCase(newStatus) && volume.getSensors() != null) {
            for (Sensor sensor : volume.getSensors()) {
                if (sensor.isActive()) {
                    sensor.setActive(false);
                    deactivatedSensors.add(sensor.getCode());
                }
            }
        }

        if ("delivered".equalsIgnoreCase(newStatus) && order.getVolumes() != null && !order.getVolumes().isEmpty()) {
            boolean allDelivered = true;
            for (Volume v : order.getVolumes()) {
                if (!"delivered".equalsIgnoreCase(v.getStatus())) {
                    allDelivered = false;
                    break;
                }
            }
            if (allDelivered) {
                order.setStatus("delivered");
            }
        }

        entityManager.merge(volume);
        entityManager.merge(order);
        return deactivatedSensors;
    }

    private Sensor findSensorByCode(String code) {
        List<Sensor> results = entityManager.createQuery(
                        "SELECT s FROM Sensor s WHERE s.code = :code", Sensor.class)
                .setParameter("code", code)
                .getResultList();
        return results.isEmpty() ? null : results.get(0);
    }

    private String buildDescription(VolumeDTO dto) {
        String pkg = (dto.getPackageType() != null && !dto.getPackageType().isBlank())
                ? dto.getPackageType().trim()
                : "Volume";
        if (dto.getProducts() != null && !dto.getProducts().isEmpty()) {
            return pkg + " - " + String.join(", ", dto.getProducts());
        }
        return pkg;
    }

    private String inferUnit(String type) {
        if (type == null) return "unit";
        return switch (type.toLowerCase()) {
            case "temperature" -> "Celsius";
            case "acceleration", "shock" -> "g";
            case "humidity" -> "%";
            case "gps" -> "lat/lon";
            default -> "unit";
        };
    }
}