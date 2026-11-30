package pt.ulo.estg.dei.ei.dae.monitorizacao.ejbs;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Order;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Volume;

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

    public Volume find(String code) {
        List<Volume> results = entityManager.createQuery(
                        "SELECT v FROM Volume v WHERE v.code = :code", Volume.class)
                .setParameter("code", code)
                .getResultList();
        return results.isEmpty() ? null : results.get(0);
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
}