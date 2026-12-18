package pt.ulo.estg.dei.ei.dae.monitorizacao.ws;

import jakarta.ejb.EJB;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import pt.ulo.estg.dei.ei.dae.monitorizacao.dtos.*;
import pt.ulo.estg.dei.ei.dae.monitorizacao.ejbs.OrderBean;
import pt.ulo.estg.dei.ei.dae.monitorizacao.ejbs.VolumeBean;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Client;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Order;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Sensor;
import pt.ulo.estg.dei.ei.dae.monitorizacao.entities.Volume;
import pt.ulo.estg.dei.ei.dae.monitorizacao.exceptions.MyConstraintViolationException;
import pt.ulo.estg.dei.ei.dae.monitorizacao.exceptions.MyEntityExistsException;
import pt.ulo.estg.dei.ei.dae.monitorizacao.exceptions.MyEntityNotFoundException;
import pt.ulo.estg.dei.ei.dae.monitorizacao.exceptions.MyForbiddenException;
import pt.ulo.estg.dei.ei.dae.monitorizacao.exceptions.MyUnauthorizedException;
import pt.ulo.estg.dei.ei.dae.monitorizacao.security.AllowedRoles;
import pt.ulo.estg.dei.ei.dae.monitorizacao.security.AuthenticatedUser;
import pt.ulo.estg.dei.ei.dae.monitorizacao.security.SecurityHelper;

import java.util.*;

@Path("/orders")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class OrderService {

    @EJB
    private OrderBean orderBean;

    @EJB
    private VolumeBean volumeBean;

    // EP08 - Manager vê todas as encomendas; Client vê apenas as suas
    @GET
    @AllowedRoles({SecurityHelper.ROLE_MANAGER, SecurityHelper.ROLE_CLIENT})
    public Response getAllOrders(@Context SecurityContext securityContext)
            throws MyUnauthorizedException {
        AuthenticatedUser authUser = SecurityHelper.getAuthenticatedUser(securityContext);
        List<Order> orderEntities = SecurityHelper.isClient(securityContext)
                ? orderBean.getByClientWithDetails(authUser.username())
                : orderBean.getAllWithDetails();

        List<OrderDTO> orders = orderEntities
                .stream()
                .map(this::toOrderDTO)
                .toList();
        return Response.ok(orders).build();
    }

    // EP03 - Criar nova encomenda com volumes e sensores (LogisticsOperator)
    @POST
    @AllowedRoles({SecurityHelper.ROLE_LOGISTICS})
    public Response createOrder(OrderDTO request)
            throws MyEntityExistsException, MyEntityNotFoundException, MyConstraintViolationException {
        Order created = orderBean.createFromDTO(request);
        int activeSensors = countActiveSensors(created);

        Map<String, Object> responseBody = new LinkedHashMap<>();
        responseBody.put("orderId", parseLongId(created.getCode(), request.getOrderId()));
        responseBody.put("status", created.getStatus());
        responseBody.put("activeSensors", activeSensors);

        return Response.status(Response.Status.CREATED).entity(responseBody).build();
    }

    // EP10 - Consultar detalhes de uma encomenda (Manager ou Client dono)
    @GET
    @Path("/{orderId}")
    @AllowedRoles({SecurityHelper.ROLE_MANAGER, SecurityHelper.ROLE_CLIENT})
    public Response getOrderDetails(@PathParam("orderId") String orderId,
                                    @Context SecurityContext securityContext)
            throws MyEntityNotFoundException, MyUnauthorizedException, MyForbiddenException {
        Order order = orderBean.findWithDetailsByExternalOrCode(orderId);
        Long ownerClientId = order.getClient() != null ? order.getClient().getClientId() : null;
        SecurityHelper.ensureClientAccess(securityContext, ownerClientId);
        return Response.ok(toOrderDTO(order)).build();
    }

    // EP06 - Atualizar estado da encomenda e desativar sensores (LogisticsOperator)
    @PATCH
    @Path("/{orderId}/status")
    @AllowedRoles({SecurityHelper.ROLE_LOGISTICS})
    public Response updateOrderStatus(@PathParam("orderId") String orderId, StatusUpdateDTO body)
            throws MyEntityNotFoundException, MyConstraintViolationException {
        if (body == null || body.getStatus() == null || body.getStatus().isBlank()) {
            throw new MyConstraintViolationException("O campo status é obrigatório.");
        }

        List<String> deactivatedSensors = orderBean.updateStatusAndDeactivateSensors(orderId, body.getStatus());
        Order updatedOrder = orderBean.findWithDetailsByExternalOrCode(orderId);

        Map<String, Object> responseBody = new LinkedHashMap<>();
        responseBody.put("orderId", parseLongId(updatedOrder.getCode(), 0L));
        responseBody.put("status", updatedOrder.getStatus());
        responseBody.put("deactivatedSensors", deactivatedSensors);

        return Response.ok(responseBody).build();
    }

    // EP04 - Adicionar volumes a uma encomenda existente (LogisticsOperator)
    @POST
    @Path("/{orderId}/volumes")
    @AllowedRoles({SecurityHelper.ROLE_LOGISTICS})
    public Response addVolumesToOrder(@PathParam("orderId") String orderId, VolumesRequestDTO request)
            throws MyEntityNotFoundException, MyEntityExistsException, MyConstraintViolationException {
        Order order = orderBean.findWithDetailsByExternalOrCode(orderId);

        if (request == null || request.getVolumes() == null || request.getVolumes().isEmpty()) {
            throw new MyConstraintViolationException("A lista de volumes não pode estar vazia.");
        }

        List<Long> addedVolumeIds = volumeBean.addVolumesToOrder(order, request.getVolumes());
        Order updatedOrder = orderBean.findWithDetailsByExternalOrCode(orderId);
        int activeSensors = countActiveSensors(updatedOrder);

        Map<String, Object> responseBody = new LinkedHashMap<>();
        responseBody.put("orderId", parseLongId(updatedOrder.getCode(), 0L));
        responseBody.put("status", updatedOrder.getStatus());
        responseBody.put("addedVolumes", addedVolumeIds);
        responseBody.put("activeSensors", activeSensors);

        return Response.status(Response.Status.CREATED).entity(responseBody).build();
    }

    // EP05 - Atualizar estado de um volume e desativar sensores (LogisticsOperator)
    @PATCH
    @Path("/{orderId}/volumes/{volumeId}/status")
    @AllowedRoles({SecurityHelper.ROLE_LOGISTICS})
    public Response updateVolumeStatus(@PathParam("orderId") String orderId,
                                       @PathParam("volumeId") String volumeId,
                                       StatusUpdateDTO body)
            throws MyEntityNotFoundException, MyConstraintViolationException {
        if (body == null || body.getStatus() == null || body.getStatus().isBlank()) {
            throw new MyConstraintViolationException("O campo status é obrigatório.");
        }

        Order order = orderBean.findWithDetailsByExternalOrCode(orderId);
        List<String> deactivatedSensors = volumeBean.updateStatusAndDeactivateSensors(order, volumeId, body.getStatus());
        Order updatedOrder = orderBean.findWithDetailsByExternalOrCode(orderId);
        Volume updatedVolume = volumeBean.findInOrder(updatedOrder, volumeId);

        Map<String, Object> responseBody = new LinkedHashMap<>();
        responseBody.put("orderId", parseLongId(updatedOrder.getCode(), 0L));
        responseBody.put("volumeId", parseLongId(updatedVolume != null ? updatedVolume.getCode() : volumeId, 0L));
        responseBody.put("status", updatedVolume != null ? updatedVolume.getStatus() : body.getStatus());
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