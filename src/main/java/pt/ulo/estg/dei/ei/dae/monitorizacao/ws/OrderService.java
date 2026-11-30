package pt.ulo.estg.dei.ei.dae.monitorizacao.ws;

import jakarta.ejb.EJB;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import pt.ulo.estg.dei.ei.dae.monitorizacao.dtos.*;
import pt.ulo.estg.dei.ei.dae.monitorizacao.ejbs.OrderBean;
import pt.ulo.estg.dei.ei.dae.monitorizacao.ejbs.VolumeBean;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Client;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Order;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Sensor;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Volume;

import java.util.*;

@Path("/orders")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class OrderService {

    @EJB
    private OrderBean orderBean;

    @EJB
    private VolumeBean volumeBean;

    // EP01 - Criar nova encomenda com volumes e sensores
    @POST
    public Response createOrder(OrderDTO request) {
        if (request == null || request.getOrderId() == null || request.getClientId() == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("error", "orderId e clientId são obrigatórios."))
                    .build();
        }

        try {
            Order created = orderBean.createFromDTO(request);
            int activeSensors = countActiveSensors(created);

            Map<String, Object> responseBody = new LinkedHashMap<>();
            responseBody.put("orderId", parseLongId(created.getCode(), request.getOrderId()));
            responseBody.put("status", created.getStatus());
            responseBody.put("activeSensors", activeSensors);

            return Response.status(Response.Status.CREATED).entity(responseBody).build();
        } catch (Exception e) {
            Throwable root = e;
            while (root != null) {
                if (root instanceof IllegalStateException) {
                    return Response.status(Response.Status.CONFLICT)
                            .entity(Map.of("error", root.getMessage()))
                            .build();
                }
                if (root instanceof IllegalArgumentException) {
                    return Response.status(Response.Status.BAD_REQUEST)
                            .entity(Map.of("error", root.getMessage()))
                            .build();
                }
                root = root.getCause();
            }
            throw e;
        }
    }

    // EP09 - Consultar detalhes de uma encomenda (cliente, volumes e sensores)
    @GET
    @Path("/{orderId}")
    public Response getOrderDetails(@PathParam("orderId") String orderId) {
        Order order = orderBean.findWithDetailsByExternalOrCode(orderId);
        if (order == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(Map.of("error", "Encomenda não encontrada: " + orderId))
                    .build();
        }

        return Response.ok(toOrderDTO(order)).build();
    }

    // EP05 - Atualizar estado da encomenda (ex.: "delivered") e desativar sensores ativos
    @PATCH
    @Path("/{orderId}/status")
    public Response updateOrderStatus(@PathParam("orderId") String orderId, StatusUpdateDTO body) {
        if (body == null || body.getStatus() == null || body.getStatus().isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("error", "O campo status é obrigatório."))
                    .build();
        }

        Order order = orderBean.findWithDetailsByExternalOrCode(orderId);
        if (order == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(Map.of("error", "Encomenda não encontrada: " + orderId))
                    .build();
        }

        List<String> deactivatedSensors = orderBean.updateStatusAndDeactivateSensors(order, body.getStatus());

        Map<String, Object> responseBody = new LinkedHashMap<>();
        responseBody.put("orderId", parseLongId(order.getCode(), 0L));
        responseBody.put("status", order.getStatus());
        responseBody.put("deactivatedSensors", deactivatedSensors);

        return Response.ok(responseBody).build();
    }

    // EP06 - Adicionar volumes adicionais (e sensores) a uma encomenda existente
    @POST
    @Path("/{orderId}/volumes")
    public Response addVolumesToOrder(@PathParam("orderId") String orderId, VolumesRequestDTO request) {
        Order order = orderBean.findWithDetailsByExternalOrCode(orderId);
        if (order == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(Map.of("error", "Encomenda não encontrada: " + orderId))
                    .build();
        }

        if (request == null || request.getVolumes() == null || request.getVolumes().isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("error", "A lista de volumes não pode estar vazia."))
                    .build();
        }

        try {
            List<Long> addedVolumeIds = volumeBean.addVolumesToOrder(order, request.getVolumes());
            Order updatedOrder = orderBean.findWithDetailsByExternalOrCode(orderId);
            int activeSensors = countActiveSensors(updatedOrder);

            Map<String, Object> responseBody = new LinkedHashMap<>();
            responseBody.put("orderId", parseLongId(updatedOrder.getCode(), 0L));
            responseBody.put("status", updatedOrder.getStatus());
            responseBody.put("addedVolumes", addedVolumeIds);
            responseBody.put("activeSensors", activeSensors);

            return Response.status(Response.Status.CREATED).entity(responseBody).build();
        } catch (IllegalStateException e) {
            return Response.status(Response.Status.CONFLICT)
                    .entity(Map.of("error", e.getMessage()))
                    .build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("error", e.getMessage()))
                    .build();
        }
    }

    // EP07 - Atualizar estado de um volume (ex.: "delivered"), desativar sensores e atualizar encomenda se aplicável
    @PATCH
    @Path("/{orderId}/volumes/{volumeId}/status")
    public Response updateVolumeStatus(@PathParam("orderId") String orderId,
                                       @PathParam("volumeId") String volumeId,
                                       StatusUpdateDTO body) {
        if (body == null || body.getStatus() == null || body.getStatus().isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("error", "O campo status é obrigatório."))
                    .build();
        }

        Order order = orderBean.findWithDetailsByExternalOrCode(orderId);
        if (order == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(Map.of("error", "Encomenda não encontrada: " + orderId))
                    .build();
        }

        Volume volume = volumeBean.findInOrder(order, volumeId);
        if (volume == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(Map.of("error", "Volume não encontrado na encomenda: " + volumeId))
                    .build();
        }

        List<String> deactivatedSensors = volumeBean.updateStatusAndDeactivateSensors(order, volume, body.getStatus());
        Order updatedOrder = orderBean.findWithDetailsByExternalOrCode(orderId);

        Map<String, Object> responseBody = new LinkedHashMap<>();
        responseBody.put("orderId", parseLongId(updatedOrder.getCode(), 0L));
        responseBody.put("volumeId", parseLongId(volume.getCode(), 0L));
        responseBody.put("status", volume.getStatus());
        responseBody.put("orderStatus", updatedOrder.getStatus());
        responseBody.put("deactivatedSensors", deactivatedSensors);

        return Response.ok(responseBody).build();
    }

    private OrderDTO toOrderDTO(Order order) {
        Client client = order.getClient();
        Long clientId = client != null ? client.getClientId() : null;
        String clientName = client != null ? client.getName() : null;

        List<VolumeDTO> volumeDTOs = new ArrayList<>();
        if (order.getVolumes() != null) {
            for (Volume v : order.getVolumes()) {
                List<SensorDTO> sensorDTOs = new ArrayList<>();
                if (v.getSensors() != null) {
                    for (Sensor s : v.getSensors()) {
                        sensorDTOs.add(new SensorDTO(s.getCode(), s.getType(), s.isActive()));
                    }
                }
                List<String> products = new ArrayList<>();
                String packageType = v.getDescription();
                if (v.getDescription() != null && v.getDescription().contains(" - ")) {
                    String[] parts = v.getDescription().split(" - ", 2);
                    packageType = parts[0];
                    for (String prod : parts[1].split(",")) {
                        products.add(prod.trim());
                    }
                }
                volumeDTOs.add(new VolumeDTO(
                        parseLongId(v.getCode(), v.getId()),
                        packageType,
                        v.getStatus(),
                        products,
                        sensorDTOs
                ));
            }
        }

        return new OrderDTO(
                parseLongId(order.getCode(), order.getId()),
                clientId,
                clientName,
                order.getStatus(),
                volumeDTOs
        );
    }

    private int countActiveSensors(Order order) {
        int count = 0;
        if (order != null && order.getVolumes() != null) {
            for (Volume v : order.getVolumes()) {
                if (v.getSensors() != null) {
                    for (Sensor s : v.getSensors()) {
                        if (s.isActive()) {
                            count++;
                        }
                    }
                }
            }
        }
        return count;
    }

    private Long parseLongId(String code, Long fallback) {
        if (code == null) return fallback;
        try {
            return Long.parseLong(code.replaceAll("\\D+", ""));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
