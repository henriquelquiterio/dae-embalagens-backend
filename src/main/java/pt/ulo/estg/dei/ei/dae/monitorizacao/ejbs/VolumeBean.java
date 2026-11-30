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
        Order managedOrder = entityManager.contains(order) ? order : entityManager.merge(order);
        String volCode = dto.getVolumeId() != null ? String.valueOf(dto.getVolumeId()) : null;

        if (volCode != null && findInOrder(managedOrder, volCode) != null) {
            throw new IllegalStateException("O volume " + volCode + " já existe na encomenda " + managedOrder.getCode());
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
        Volume volume = new Volume(volCode, description, status, null, null, managedOrder);

        entityManager.persist(volume);
        if (managedOrder.getVolumes() != null) {
            managedOrder.getVolumes().add(volume);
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
        Order managedOrder = entityManager.createQuery(
                        "SELECT DISTINCT o FROM Order o " +
                                "LEFT JOIN FETCH o.volumes " +
                                "WHERE o.id = :id", Order.class)
                .setParameter("id", order.getId())
                .getSingleResult();

        if (managedOrder.getVolumes() != null && !managedOrder.getVolumes().isEmpty()) {
            entityManager.createQuery(
                            "SELECT DISTINCT v FROM Volume v " +
                                    "LEFT JOIN FETCH v.sensors " +
                                    "WHERE v.order = :order", Volume.class)
                    .setParameter("order", managedOrder)
                    .getResultList();
        }

        List<Long> addedIds = new ArrayList<>();
        for (VolumeDTO dto : volumeDTOs) {
            Volume created = createVolumeForOrder(managedOrder, dto);
            addedIds.add(dto.getVolumeId() != null ? dto.getVolumeId() : created.getId());
        }
        entityManager.flush();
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
        Order managedOrder = entityManager.createQuery(
                        "SELECT DISTINCT o FROM Order o " +
                                "LEFT JOIN FETCH o.volumes " +
                                "WHERE o.id = :id", Order.class)
                .setParameter("id", order.getId())
                .getSingleResult();

        if (managedOrder.getVolumes() != null && !managedOrder.getVolumes().isEmpty()) {
            entityManager.createQuery(
                            "SELECT DISTINCT v FROM Volume v " +
                                    "LEFT JOIN FETCH v.sensors " +
                                    "WHERE v.order = :order", Volume.class)
                    .setParameter("order", managedOrder)
                    .getResultList();
        }

        Volume managedVolume = findInOrder(managedOrder, volume.getCode() != null ? volume.getCode() : String.valueOf(volume.getId()));
        if (managedVolume == null) {
            managedVolume = entityManager.merge(volume);
        }

        List<String> deactivatedSensors = new ArrayList<>();

        if ("delivered".equalsIgnoreCase(managedVolume.getStatus())) {
            return deactivatedSensors;
        }

        managedVolume.setStatus(newStatus);

        if ("delivered".equalsIgnoreCase(newStatus) && managedVolume.getSensors() != null) {
            for (Sensor sensor : managedVolume.getSensors()) {
                if (sensor.isActive()) {
                    sensor.setActive(false);
                    deactivatedSensors.add(sensor.getCode());
                }
            }
        }

        if ("delivered".equalsIgnoreCase(newStatus) && managedOrder.getVolumes() != null && !managedOrder.getVolumes().isEmpty()) {
            boolean allDelivered = true;
            for (Volume v : managedOrder.getVolumes()) {
                if (!"delivered".equalsIgnoreCase(v.getStatus())) {
                    allDelivered = false;
                    break;
                }
            }
            if (allDelivered) {
                managedOrder.setStatus("delivered");
            }
        }

        entityManager.flush();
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