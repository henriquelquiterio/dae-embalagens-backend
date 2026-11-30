package pt.ulo.estg.dei.ei.dae.monitorizacao.ejbs;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Client;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Order;

import java.util.List;

@Stateless
public class OrderBean {
    @PersistenceContext
    private EntityManager entityManager;

    public Order create(String code, String status, String clientUsername) {
        Client client = entityManager.find(Client.class, clientUsername);
        if (client == null) {
            throw new IllegalArgumentException("Cliente não encontrado: " + clientUsername);
        }

        Order order = new Order(code, status, client);
        entityManager.persist(order);
        client.getOrders().add(order);
        return order;
    }

    public Order find(String code) {
        List<Order> results = entityManager.createQuery(
                        "SELECT o FROM Order o WHERE o.code = :code", Order.class)
                .setParameter("code", code)
                .getResultList();
        return results.isEmpty() ? null : results.get(0);
    }

    public List<Order> getAll() {
        return entityManager.createNamedQuery("getAllOrders", Order.class).getResultList();
    }

    public List<Order> getByClient(String clientUsername) {
        return entityManager.createQuery(
                        "SELECT o FROM Order o WHERE o.client.username = :username ORDER BY o.createdAt DESC",
                        Order.class)
                .setParameter("username", clientUsername)
                .getResultList();
    }

    public Order updateStatus(String code, String status) {
        Order order = find(code);
        if (order == null) {
            throw new IllegalArgumentException("Encomenda não encontrada: " + code);
        }
        order.setStatus(status);
        return entityManager.merge(order);
    }
}
