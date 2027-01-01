package org.pi.kitchenservice.service;

import lombok.RequiredArgsConstructor;
import org.pi.kitchenservice.dto.AcceptTicketRequest;
import org.pi.kitchenservice.dto.TicketRequest;
import org.pi.kitchenservice.dto.TicketResponse;
import org.pi.kitchenservice.exception.InvalidTicketStateException;
import org.pi.kitchenservice.exception.TicketNotFoundException;
import org.pi.kitchenservice.mapper.TicketMapper;
import org.pi.kitchenservice.model.Ticket;
import org.pi.kitchenservice.model.TicketState;
import org.pi.kitchenservice.event.KitchenTicketAcceptedEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.pi.kitchenservice.repository.TicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class TicketServiceImpl implements TicketService {

    private final TicketRepository ticketRepository;
    private final TicketMapper ticketMapper;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Override
    public TicketResponse createTicket(TicketRequest request) {
        Ticket saved = ticketRepository.save(ticketMapper.toEntity(request));
        return ticketMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public TicketResponse getTicket(Long id) {
        return ticketMapper.toResponse(findOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TicketResponse> getAllTickets() {
        return ticketRepository.findAll().stream().map(ticketMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TicketResponse> getTicketsByRestaurant(Long restaurantId) {
        return ticketRepository.findByRestaurantId(restaurantId).stream()
                .map(ticketMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TicketResponse> getTicketsByState(TicketState state) {
        return ticketRepository.findByState(state).stream()
                .map(ticketMapper::toResponse).toList();
    }

    @Override
    public TicketResponse reviseTicket(Long id, TicketRequest request) {
        Ticket ticket = findOrThrow(id);
        requireState(ticket, "revise", TicketState.CREATED, TicketState.ACCEPTED);

        ticket.setRestaurantId(request.restaurantId());
        ticket.clearLineItems();
        request.lineItems().forEach(item -> ticket.addLineItem(ticketMapper.toEntity(item)));
        return ticketMapper.toResponse(ticketRepository.save(ticket));
    }

    @Override
    public TicketResponse updateStatus(Long id, TicketState state, AcceptTicketRequest request) {
        Ticket ticket = findOrThrow(id);

        switch (state) {
            case ACCEPTED -> {
                requireState(ticket, "accept", TicketState.CREATED);
                if (request == null || request.preparingTime() == null) {
                    throw new IllegalArgumentException("preparingTime is required to accept a ticket");
                }
                ticket.setPreparingTime(request.preparingTime());
            }
            case PREPARING -> requireState(ticket, "start preparing", TicketState.ACCEPTED);
            case READY -> requireState(ticket, "mark as ready", TicketState.PREPARING);
            case PICKED_UP -> {
                requireState(ticket, "mark as picked up", TicketState.READY);
                ticket.setPickedUpTime(LocalDateTime.now());
            }
            case CANCELED -> requireState(ticket, "cancel",
                    TicketState.CREATED, TicketState.ACCEPTED, TicketState.PREPARING);
            default -> throw new InvalidTicketStateException(ticket.getId(), ticket.getState(),
                    "move to " + state);
        }

        ticket.setState(state);
        Ticket saved = ticketRepository.save(ticket);
        if (state == TicketState.ACCEPTED && saved.getOrderId() != null) {
            kafkaTemplate.send("kitchen-ticket-accepted", String.valueOf(saved.getOrderId()),
                    new KitchenTicketAcceptedEvent(saved.getOrderId(), saved.getId(), request.preparingTime()));
        }
        return ticketMapper.toResponse(saved);
    }

    @Override
    public TicketResponse updateStatusForRestaurant(Long restaurantId, Long ticketId, TicketState state,
                                                     AcceptTicketRequest request) {
        Ticket ticket = findOrThrow(ticketId);
        if (!restaurantId.equals(ticket.getRestaurantId())) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN, "Ticket belongs to another restaurant");
        }
        return updateStatus(ticketId, state, request);
    }

    @Override
    public void deleteTicket(Long id) {
        ticketRepository.delete(findOrThrow(id));
    }

    @Override
    public TicketResponse cancelTicketForOrder(Long orderId, Long ticketId) {
        Ticket ticket = ticketRepository.findByOrderId(orderId)
                .orElseThrow(() -> new TicketNotFoundException(ticketId));
        if (!ticket.getId().equals(ticketId)) {
            throw new IllegalStateException("Ticket does not belong to order " + orderId);
        }
        if (ticket.getState() == TicketState.CANCELED) {
            return ticketMapper.toResponse(ticket);
        }
        return updateStatus(ticketId, TicketState.CANCELED, null);
    }

    private Ticket findOrThrow(Long id) {
        return ticketRepository.findById(id).orElseThrow(() -> new TicketNotFoundException(id));
    }

    private void requireState(Ticket ticket, String action, TicketState... allowed) {
        for (TicketState state : allowed) {
            if (ticket.getState() == state) {
                return;
            }
        }
        throw new InvalidTicketStateException(ticket.getId(), ticket.getState(), action);
    }
}
