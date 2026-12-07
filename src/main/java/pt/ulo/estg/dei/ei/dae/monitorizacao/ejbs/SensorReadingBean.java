
package pt.ulo.estg.dei.ei.dae.monitorizacao.ejbs;

import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Alert;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Sensor;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.SensorReading;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Volume;

import pt.ulo.estg.dei.ei.dae.monitorizacao.exceptions.MyEntityNotFoundException;
import pt.ulo.estg.dei.ei.dae.monitorizacao.exceptions.MyConstraintViolationException;

import java.util.List;

@Stateless
public class SensorReadingBean {

    @PersistenceContext
    private EntityManager entityManager;

    @EJB
    private SensorBean sensorBean;

    public List<SensorReading> findAll() {
        return entityManager
                .createNamedQuery("getAllReadings", SensorReading.class)
                .getResultList();
    }

    public SensorReading find(Long id)
            throws MyEntityNotFoundException {

        SensorReading reading =
                entityManager.find(SensorReading.class, id);

        if (reading == null) {
            throw new MyEntityNotFoundException(
                    "Reading with id " + id + " not found");
        }

        return reading;
    }

    public List<SensorReading> findBySensor(String code) {
        return entityManager
                .createNamedQuery("getReadingsBySensor", SensorReading.class)
                .setParameter("code", code)
                .getResultList();
    }

    public SensorReading findLastReading(String code) {

        List<SensorReading> readings = entityManager
                .createNamedQuery("getReadingsBySensor", SensorReading.class)
                .setParameter("code", code)
                .setMaxResults(1)
                .getResultList();

        if (readings.isEmpty()) {
            return null;
        }

        return readings.get(0);
    }

    public SensorReading create(String code, Double value,
                                Double latitude, Double longitude)
            throws MyEntityNotFoundException,
            MyConstraintViolationException {

        Sensor sensor = sensorBean.findByCode(code);

        if (!sensor.isActive()) {
            return null;
        }

        SensorReading reading;

        if (sensor.getType().equalsIgnoreCase("GPS")) {

            if (latitude == null || longitude == null ||
                    value != null) {

                throw new MyConstraintViolationException(
                        "Invalid GPS reading");
            }

            if (!Double.isFinite(latitude) ||
                    !Double.isFinite(longitude) ||
                    latitude < -90 || latitude > 90 ||
                    longitude < -180 || longitude > 180) {

                throw new MyConstraintViolationException(
                        "Invalid GPS coordinates");
            }

            reading = new SensorReading(latitude, longitude, sensor);

        } else {

            if (value == null || !Double.isFinite(value) ||
                    latitude != null || longitude != null) {

                throw new MyConstraintViolationException(
                        "Invalid reading value");
            }

            reading = new SensorReading(value, sensor);
        }

        entityManager.persist(reading);
        sensor.getReadings().add(reading);

        if (isAccelerationSensor(sensor)) {
            createAlert(sensor, reading);
        }

        return reading;
    }

    public boolean isAccelerationSensor(Sensor sensor) {
        return sensor.getType().equalsIgnoreCase("ACCELERATION")
                || sensor.getType().equalsIgnoreCase("SHOCK");
    }

    private void createAlert(Sensor sensor, SensorReading reading) {

        Volume volume = sensor.getVolume();

        String message = "O Volume #" + volume.getCode()
                + " da encomenda " + volume.getOrder().getCode()
                + " sofreu um impacto de "
                + reading.getReadingValue() + "g.";

        Alert alert = new Alert(
                "HIGH",
                message,
                volume,
                sensor
        );

        alert.setCreatedAt(reading.getTimestamp());

        entityManager.persist(alert);
        volume.getAlerts().add(alert);
    }
}
