
package pt.ulo.estg.dei.ei.dae.monitorizacao.ejbs;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Client;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Order;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Volume;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Sensor;

@Singleton
@Startup
public class ConfigBean {

    @EJB
    private UserBean userBean;

    @EJB
    private SensorReadingBean sensorReadingBean;

    @PersistenceContext
    private EntityManager entityManager;

    @PostConstruct
    public void populateDB() {

        try {

            System.out.println(
                    "A inicializar base de dados de Monitorização...");

            // Utilizadores
            userBean.createManager(
                    "gestor1", "1234",
                    "Carlos Gestor", "gestor@embalagens.pt");

            userBean.createLogisticsOperator(
                    "logistica1", "1234",
                    "Sistema Logística", "logistica@embalagens.pt");

            userBean.createClient(
                    "maria", "1234",
                    "Maria Silva", "maria@cliente.pt", 10001L);

            entityManager.flush();

            // Cliente
            Client client = entityManager.find(
                    Client.class, "maria");

            // Encomenda
            Order order = new Order(
                    "23456",
                    "IN_TRANSIT",
                    client
            );

            entityManager.persist(order);

            // Volume 1 - Gelados
            Volume volume1 = new Volume(
                    "1",
                    "Gelados de morango XPTO",
                    "IN_TRANSIT",
                    -25.0,
                    -15.0,
                    order
            );

            entityManager.persist(volume1);
            order.getVolumes().add(volume1);

            // Volume 2 - Televisão ABC
            Volume volume2 = new Volume(
                    "2",
                    "Aparelho de televisão modelo ABC",
                    "IN_TRANSIT",
                    null,
                    null,
                    order
            );

            entityManager.persist(volume2);
            order.getVolumes().add(volume2);

            // Volume 3 - Televisão BCE
            Volume volume3 = new Volume(
                    "3",
                    "Aparelho de televisão modelo BCE",
                    "IN_TRANSIT",
                    null,
                    null,
                    order
            );

            entityManager.persist(volume3);
            order.getVolumes().add(volume3);

            // Sensores do volume 1
            createSensor(
                    "TEMP-001", "TEMPERATURE",
                    "Celsius", volume1);

            createSensor(
                    "PRES-001", "PRESSURE",
                    "hPa", volume1);

            // Sensores do volume 2
            createSensor(
                    "GPS-002", "GPS",
                    "lat/lon", volume2);

            createSensor(
                    "ACC-002", "ACCELERATION",
                    "g", volume2);

            // Sensores do volume 3
            createSensor(
                    "GPS-003", "GPS",
                    "lat/lon", volume3);

            createSensor(
                    "ACC-003", "ACCELERATION",
                    "g", volume3);

            entityManager.flush();

            // Leituras iniciais
            sensorReadingBean.create(
                    "TEMP-001", -18.5, null, null);

            sensorReadingBean.create(
                    "PRES-001", 1013.25, null, null);

            sensorReadingBean.create(
                    "GPS-002", null, 39.7436, -8.8071);

            sensorReadingBean.create(
                    "ACC-002", 5.0, null, null);

            sensorReadingBean.create(
                    "GPS-003", null, 39.7500, -8.8100);

            System.out.println(
                    "Dados de teste dos sensores criados!");

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Erro ao inicializar a base de dados", e);
        }
    }

    private void createSensor(String code,
                              String type,
                              String unit,
                              Volume volume) {

        Sensor sensor = new Sensor(
                code, type, unit, volume);

        entityManager.persist(sensor);
        volume.getSensors().add(sensor);
    }
}
