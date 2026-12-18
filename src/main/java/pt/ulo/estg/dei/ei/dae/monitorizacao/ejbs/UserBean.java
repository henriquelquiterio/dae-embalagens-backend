package pt.ulo.estg.dei.ei.dae.monitorizacao.ejbs;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Client;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.LogisticsOperator;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Manager;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.User;
import pt.ulo.estg.dei.ei.dae.monitorizacao.exceptions.MyEntityExistsException;
import pt.ulo.estg.dei.ei.dae.monitorizacao.security.PasswordHasher;

import java.util.List;

@Stateless
public class UserBean {
    @PersistenceContext
    private EntityManager entityManager;

    public void createClient(String username, String password, String name, String email, Long clientId)
            throws MyEntityExistsException {
        validateUniqueUsername(username);
        if (clientId == null) {
            throw new IllegalArgumentException("O clientId é obrigatório para clientes.");
        }
        if (findClientByClientId(clientId) != null) {
            throw new MyEntityExistsException("Já existe um cliente com o clientId " + clientId + ".");
        }
        var client = new Client(username, PasswordHasher.hash(password), name, email, clientId);
        entityManager.persist(client);
    }

    public void createManager(String username, String password, String name, String email)
            throws MyEntityExistsException {
        validateUniqueUsername(username);
        var manager = new Manager(username, PasswordHasher.hash(password), name, email);
        entityManager.persist(manager);
    }

    public void createLogisticsOperator(String username, String password, String name, String email)
            throws MyEntityExistsException {
        validateUniqueUsername(username);
        var operator = new LogisticsOperator(username, PasswordHasher.hash(password), name, email);
        entityManager.persist(operator);
    }

    public User find(String username) {
        if (username == null || username.isBlank()) {
            return null;
        }
        return entityManager.find(User.class, username);
    }

    public Client findClientByClientId(Long clientId) {
        if (clientId == null) {
            return null;
        }
        List<Client> result = entityManager.createQuery(
                        "SELECT c FROM Client c WHERE c.clientId = :clientId", Client.class)
                .setParameter("clientId", clientId)
                .getResultList();
        return result.isEmpty() ? null : result.get(0);
    }

    public User authenticate(String username, String password) {
        User user = find(username);
        if (user == null || !PasswordHasher.verify(password, user.getPassword())) {
            return null;
        }
        return user;
    }

    public String getRole(User user) {
        if (user instanceof Client) {
            return "Client";
        }
        if (user instanceof Manager) {
            return "Manager";
        }
        if (user instanceof LogisticsOperator) {
            return "LogisticsOperator";
        }
        throw new IllegalStateException("Tipo de utilizador desconhecido: " + user.getClass().getSimpleName());
    }

    public List<User> getAll() {
        return entityManager.createNamedQuery("getAllUsers", User.class).getResultList();
    }

    private void validateUniqueUsername(String username) throws MyEntityExistsException {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("O username é obrigatório.");
        }
        if (find(username) != null) {
            throw new MyEntityExistsException("Já existe um utilizador com o username '" + username + "'.");
        }
    }
}