package pt.ulo.estg.dei.ei.dae.monitorizacao.ejbs;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Sensor;

import java.util.List;

@Stateless
public class SensorBean {

    @PersistenceContext
    private EntityManager entityManager;

    public List<Sensor> findAll() {
        return entityManager
                .createNamedQuery("getAllSensors", Sensor.class)
                .getResultList();
    }

    public Sensor find(Long id) {
        return entityManager.find(Sensor.class, id);
    }

    public Sensor findByCode(String code) {
        List<Sensor> sensors = entityManager.createQuery(
                        "SELECT s FROM Sensor s WHERE s.code = :code",
                        Sensor.class)
                .setParameter("code", code)
                .getResultList();

        if (sensors.isEmpty()) {
            return null;
        }

        return sensors.get(0);
    }

    public List<Sensor> findActiveByType(String type) {
        return entityManager.createQuery(
                        "SELECT s FROM Sensor s WHERE s.active = true " +
                                "AND LOWER(s.type) = LOWER(:type) ORDER BY s.code",
                        Sensor.class)
                .setParameter("type", type)
                .getResultList();
    }

    public List<Sensor> findByVolume(Long volumeId) {
        return entityManager.createQuery(
                        "SELECT s FROM Sensor s WHERE s.volume.id = :volumeId",
                        Sensor.class)
                .setParameter("volumeId", volumeId)
                .getResultList();
    }
}
