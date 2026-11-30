package pt.ulo.estg.dei.ei.dae.monitorizacao.ejbs;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;

@Singleton
@Startup
public class ConfigBean {
    @EJB
    private UserBean userBean;

    @EJB
    private OrderBean orderBean;

    @EJB
    private VolumeBean volumeBean;

    @PostConstruct
    public void populateDB() {
        System.out.println("A inicializar base de dados de Monitorização...");

        try {
            userBean.createManager("gestor1", "1234", "Carlos Gestor", "gestor@embalagens.pt");
            userBean.createLogisticsOperator("logistica1", "1234", "Sistema Logística", "logistica@embalagens.pt");
            userBean.createClient("maria", "1234", "Maria Silva", "maria@cliente.pt", 10001L);

            orderBean.create("ENC-001", "IN_TRANSIT", "maria");
            orderBean.create("ENC-002", "PENDING", "maria");

            volumeBean.create("VOL-101", "Caixa isotérmica vacinas", "IN_TRANSIT", 2.0, 8.0, "ENC-001");
            volumeBean.create("VOL-102", "Embalagem reagentes sensíveis", "IN_TRANSIT", 15.0, 25.0, "ENC-001");
            volumeBean.create("VOL-201", "Contentor amostras clínicas", "PACKED", 2.0, 6.0, "ENC-002");
        } catch (Exception e) {
            System.err.println("Erro ao popular a base de dados: " + e.getMessage());
            e.printStackTrace();
        }
    }
}