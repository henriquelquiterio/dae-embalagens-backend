package pt.ulo.estg.dei.ei.dae.monitorizacao.ejbs;

import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import pt.ulo.estg.dei.ei.dae.monitorizacao.dtos.OrderDTO;
import pt.ulo.estg.dei.ei.dae.monitorizacao.dtos.VolumeDTO;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Client;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Order;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Sensor;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Volume;

import java.util.ArrayList;
import java.util.List;

@Stateless
public class OrderBean {
    @PersistenceContext
    private EntityManager entityManager;

    @EJB
    private VolumeBean volumeBean;

    public Order create(String code, String status, String clientUsername) {
        Client client = entityManager.find(Client.class, clientUsername);
        if (client == null) {
            throw new IllegalArgumentException("Cliente não encontrado: " + clientUsername);
        }

        Order order = new Order(code, status, client);
        entityManager.persist(order);
        if (client.getOrders() != null) {
            client.getOrders().add(order);
        }
        return order;
    }

    public Order createFromDTO(OrderDTO request) {
        String orderCode = String.valueOf(request.getOrderId());
        if (findByExternalOrCode(orderCode) != null) {
            throw new IllegalStateException("A encomenda " + request.getOrderId() + " já existe.");
        }

        Client client = findClientById(request.getClientId());
        if (client == null) {
            throw new IllegalArgumentException("Cliente não encontrado com ID: " + request.getClientId());
        }

        Order order = new Order(orderCode, "in_transit", client);
        entityManager.persist(order);
        if (client.getOrders() != null) {
            client.getOrders().add(order);
        }

        if (request.getVolumes() != null) {
            for (VolumeDTO volDTO : request.getVolumes()) {
                volumeBean.createVolumeForOrder(order, volDTO);
            }
        }

        entityManager.flush();
        return findWithDetailsByExternalOrCode(orderCode);
    }

    public Order find(String code) {
        List<Order> results = entityManager.createQuery(
                        "SELECT o FROM Order o WHERE o.code = :code", Order.class)
                .setParameter("code", code)
                .getResultList();
        return results.isEmpty() ? null : results.get(0);
    }

    public Order findByExternalOrCode(String orderId) {
        Order direct = find(orderId);
        if (direct != null) {
            return direct;
        }
        Order prefixed = find("ENC-" + orderId);
        if (prefixed != null) {
            return prefixed;
        }
        try {
            Long id = Long.parseLong(orderId);
            return entityManager.find(Order.class, id);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public Order findWithDetailsByExternalOrCode(String orderId) {
        List<Order> results = entityManager.createQuery(
                        "SELECT DISTINCT o FROM Order o " +
                                "LEFT JOIN FETCH o.client " +
                                "LEFT JOIN FETCH o.volumes " +
                                "WHERE o.code = :code OR o.code = :prefixed", Order.class)
                .setParameter("code", orderId)
                .setParameter("prefixed", "ENC-" + orderId)
                .getResultList();

        Order order = null;
        if (!results.isEmpty()) {
            order = results.get(0);
        } else {
            try {
                Long id = Long.parseLong(orderId);
                List<Order> byId = entityManager.createQuery(
                                "SELECT DISTINCT o FROM Order o " +
                                        "LEFT JOIN FETCH o.client " +
                                        "LEFT JOIN FETCH o.volumes " +
                                        "WHERE o.id = :id", Order.class)
                        .setParameter("id", id)
                        .getResultList();
                if (!byId.isEmpty()) {
                    order = byId.get(0);
                }
            } catch (NumberFormatException ignored) {
            }
        }

        if (order != null && order.getVolumes() != null && !order.getVolumes().isEmpty()) {
            entityManager.createQuery(
                            "SELECT DISTINCT v FROM Volume v " +
                                    "LEFT JOIN FETCH v.sensors " +
                                    "WHERE v.order = :order", Volume.class)
                    .setParameter("order", order)
                    .getResultList();
        }

        return order;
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

    public List<String> updateStatusAndDeactivateSensors(Order order, String newStatus) {
        Order managedOrder = findWithDetailsByExternalOrCode(order.getCode());
        if (managedOrder == null) {
            managedOrder = order;
        }

        List<String> deactivatedSensors = new ArrayList<>();

        if ("delivered".equalsIgnoreCase(managedOrder.getStatus())) {
            return deactivatedSensors;
        }

        managedOrder.setStatus(newStatus);

        if ("delivered".equalsIgnoreCase(newStatus) && managedOrder.getVolumes() != null) {
            for (Volume volume : managedOrder.getVolumes()) {
                volume.setStatus("delivered");
                if (volume.getSensors() != null) {
                    for (Sensor sensor : volume.getSensors()) {
                        if (sensor.isActive()) {
                            sensor.setActive(false);
                            deactivatedSensors.add(sensor.getCode());
                        }
                    }
                }
            }
        }

        entityManager.flush();
        return deactivatedSensors;
    }

    private Client findClientById(Long clientId) {
        List<Client> results = entityManager.createQuery(
                        "SELECT c FROM Client c WHERE c.clientId = :clientId", Client.class)
                .setParameter("clientId", clientId)
                .getResultList();
        return results.isEmpty() ? null : results.get(0);
    }
}
