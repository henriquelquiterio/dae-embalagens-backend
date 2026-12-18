package pt.ulo.estg.dei.ei.dae.monitorizacao.dtos;

import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Client;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.LogisticsOperator;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Manager;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.User;

public class UserDTO {
    private String username;
    private String name;
    private String email;
    private String role;
    private Long clientId;

    public UserDTO() {
    }

    public UserDTO(String username, String name, String email, String role, Long clientId) {
        this.username = username;
        this.name = name;
        this.email = email;
        this.role = role;
        this.clientId = clientId;
    }

    public static UserDTO from(User user) {
        if (user instanceof Client client) {
            return new UserDTO(
                    client.getUsername(),
                    client.getName(),
                    client.getEmail(),
                    "Client",
                    client.getClientId()
            );
        }
        if (user instanceof Manager) {
            return new UserDTO(user.getUsername(), user.getName(), user.getEmail(), "Manager", null);
        }
        if (user instanceof LogisticsOperator) {
            return new UserDTO(user.getUsername(), user.getName(), user.getEmail(), "LogisticsOperator", null);
        }
        throw new IllegalStateException("Tipo de utilizador desconhecido: " + user.getClass().getSimpleName());
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Long getClientId() {
        return clientId;
    }

    public void setClientId(Long clientId) {
        this.clientId = clientId;
    }
}