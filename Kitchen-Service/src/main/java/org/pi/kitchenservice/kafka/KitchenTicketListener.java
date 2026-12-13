package org.pi.kitchenservice.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.pi.kitchenservice.dto.TicketRequest;
import org.pi.kitchenservice.event.KitchenTicketRequest;
import org.pi.kitchenservice.event.KitchenTicketResult;
import org.pi.kitchenservice.event.KitchenTicketCancelRequest;
import org.pi.kitchenservice.event.KitchenTicketCancelResult;
import org.pi.kitchenservice.model.TicketState;
import org.pi.kitchenservice.service.TicketService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class KitchenTicketListener {
    private final TicketService ticketService;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @KafkaListener(topics = "kitchen-ticket-requests", groupId = "kitchen-service",
            properties = "spring.json.value.default.type=org.pi.kitchenservice.event.KitchenTicketRequest")
    public void onTicketRequest(KitchenTicketRequest event) {
        try {
            var ticket = ticketService.createTicket(new TicketRequest(event.getOrderId(), event.getRestaurantId(), event.getLineItems()));
            kafkaTemplate.send("kitchen-ticket-results", String.valueOf(event.getOrderId()),
                    new KitchenTicketResult(event.getOrderId(), ticket.id(), true, TicketState.CREATED, null));
        } catch (RuntimeException ex) {
            log.error("Could not create kitchen ticket for order {}", event.getOrderId(), ex);
            kafkaTemplate.send("kitchen-ticket-results", String.valueOf(event.getOrderId()),
                    new KitchenTicketResult(event.getOrderId(), null, false, null, ex.getMessage()));
        }
    }

    @KafkaListener(topics = "kitchen-ticket-cancel-requests", groupId = "kitchen-service",
            properties = "spring.json.value.default.type=org.pi.kitchenservice.event.KitchenTicketCancelRequest")
    public void onTicketCancel(KitchenTicketCancelRequest event) {
        try {
            ticketService.cancelTicketForOrder(event.getOrderId(), event.getTicketId());
            kafkaTemplate.send("kitchen-ticket-cancel-results", String.valueOf(event.getOrderId()),
                    new KitchenTicketCancelResult(event.getOrderId(), event.getTicketId(), true, null));
        } catch (RuntimeException ex) {
            log.error("Could not compensate kitchen ticket {} for order {}", event.getTicketId(), event.getOrderId(), ex);
            kafkaTemplate.send("kitchen-ticket-cancel-results", String.valueOf(event.getOrderId()),
                    new KitchenTicketCancelResult(event.getOrderId(), event.getTicketId(), false, ex.getMessage()));
        }
    }
}
