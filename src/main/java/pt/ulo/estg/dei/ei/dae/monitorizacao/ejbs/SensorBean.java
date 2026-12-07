
package pt.ulo.estg.dei.ei.dae.monitorizacao.ejbs;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Sensor;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Volume;
import pt.ulo.estg.dei.ei.dae.monitorizacao.exceptions.MyEntityNotFoundException;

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

    public Sensor find(Long id)
            throws MyEntityNotFoundException {

        Sensor sensor = entityManager.find(Sensor.class, id);

        if (sensor == null) {
            throw new MyEntityNotFoundException(
                    "Sensor with id " + id + " not found");
        }

        return sensor;
    }

    public Sensor findByCode(String code)
            throws MyEntityNotFoundException {

        List<Sensor> sensors = entityManager.createQuery(
                        "SELECT s FROM Sensor s WHERE s.code = :code",
                        Sensor.class)
                .setParameter("code", code)
                .getResultList();

        if (sensors.isEmpty()) {
            throw new MyEntityNotFoundException(
                    "Sensor " + code + " not found");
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

    // Procurar sensores pelo ID interno do volume
    public List<Sensor> findByVolume(Long volumeId) {

        return entityManager.createQuery(
                        "SELECT s FROM Sensor s WHERE s.volume.id = :volumeId",
                        Sensor.class)
                .setParameter("volumeId", volumeId)
                .getResultList();
    }

    // Procurar sensores pelo código público do volume
    public List<Sensor> findByVolumeCode(String volumeCode)
            throws MyEntityNotFoundException {

        List<Volume> volumes = entityManager.createQuery(
                        "SELECT v FROM Volume v WHERE v.code = :code",
                        Volume.class)
                .setParameter("code", volumeCode)
                .getResultList();

        if (volumes.isEmpty()) {
            throw new MyEntityNotFoundException(
                    "Volume " + volumeCode + " not found");
        }

        return entityManager.createQuery(
                        "SELECT s FROM Sensor s " +
                                "WHERE s.volume.code = :code " +
                                "ORDER BY s.code",
                        Sensor.class)
                .setParameter("code", volumeCode)
                .getResultList();
    }
}
