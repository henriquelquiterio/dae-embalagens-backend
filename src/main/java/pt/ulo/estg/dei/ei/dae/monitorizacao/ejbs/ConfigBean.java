package pt.ulo.estg.dei.ei.dae.monitorizacao.ejbs;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Client;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Order;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Sensor;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Volume;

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
            if (!userBean.getAll().isEmpty()) {
                return;
            }

            System.out.println("A inicializar base de dados de Monitorização...");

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

            userBean.createClient(
                    "joao", "1234",
                    "João Pereira", "joao@cliente.pt", 10002L);

            entityManager.flush();

            // Cliente 1 - Maria Silva
            Client maria = entityManager.find(Client.class, "maria");

            Order orderMaria = new Order("23456", "in_transit", maria);
            entityManager.persist(orderMaria);

            Volume volume1 = new Volume(
                    "1",
                    "Gelados de morango XPTO",
                    "in_transit",
                    -25.0,
                    -15.0,
                    orderMaria
            );
            entityManager.persist(volume1);
            orderMaria.getVolumes().add(volume1);

            Volume volume2 = new Volume(
                    "2",
                    "Aparelho de televisão modelo ABC",
                    "in_transit",
                    null,
                    null,
                    orderMaria
            );
            entityManager.persist(volume2);
            orderMaria.getVolumes().add(volume2);

            Volume volume3 = new Volume(
                    "3",
                    "Aparelho de televisão modelo BCE",
                    "in_transit",
                    null,
                    null,
                    orderMaria
            );
            entityManager.persist(volume3);
            orderMaria.getVolumes().add(volume3);

            createSensor("TEMP-001", "temperature", "Celsius", volume1);
            createSensor("PRES-001", "pressure", "hPa", volume1);
            createSensor("GPS-002", "gps", "lat/lon", volume2);
            createSensor("ACC-002", "acceleration", "g", volume2);
            createSensor("GPS-003", "gps", "lat/lon", volume3);
            createSensor("ACC-003", "acceleration", "g", volume3);

            // Cliente 2 - João Pereira (para testar isolamento / erro 403 entre clientes)
            // Encomenda 23458 para não colidir com a encomenda 23457 usada no requests/orders.http
            Client joao = entityManager.find(Client.class, "joao");

            Order orderJoao = new Order("23458", "in_transit", joao);
            entityManager.persist(orderJoao);

            Volume volumeJoao = new Volume(
                    "4", // temporário até Volume.java remover unique=true global e usar (order_id, code)
                    "Caixa isotérmica - Vacinas",
                    "in_transit",
                    2.0,
                    8.0,
                    orderJoao
            );
            entityManager.persist(volumeJoao);
            orderJoao.getVolumes().add(volumeJoao);

            createSensor("TEMP-002", "temperature", "Celsius", volumeJoao);

            entityManager.flush();

            // Leituras iniciais
            sensorReadingBean.create("TEMP-001", -18.5, null, null);
            sensorReadingBean.create("PRES-001", 1013.25, null, null);
            sensorReadingBean.create("GPS-002", null, 39.7436, -8.8071);
            sensorReadingBean.create("ACC-002", 5.0, null, null);
            sensorReadingBean.create("GPS-003", null, 39.7500, -8.8100);
            sensorReadingBean.create("TEMP-002", 4.5, null, null);

            System.out.println("Dados de teste inicializados com sucesso!");
        } catch (Exception e) {
            throw new IllegalStateException("Erro ao inicializar a base de dados", e);
        }
    }

    private void createSensor(String code, String type, String unit, Volume volume) {
        Sensor sensor = new Sensor(code, type, unit, volume);
        entityManager.persist(sensor);
        volume.getSensors().add(sensor);
    }
}