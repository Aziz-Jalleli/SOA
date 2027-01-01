package org.pi.kitchenservice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.pi.kitchenservice.dto.AcceptTicketRequest;
import org.pi.kitchenservice.dto.TicketRequest;
import org.pi.kitchenservice.dto.TicketResponse;
import org.pi.kitchenservice.model.TicketState;
import org.pi.kitchenservice.service.TicketService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;

    @PostMapping
    public ResponseEntity<TicketResponse> create(@Valid @RequestBody TicketRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ticketService.createTicket(request));
    }

    @GetMapping
    public List<TicketResponse> getAll(@RequestParam(required = false) TicketState state) {
        return state == null ? ticketService.getAllTickets() : ticketService.getTicketsByState(state);
    }

    @GetMapping("/{id}")
    public TicketResponse getById(@PathVariable Long id) {
        return ticketService.getTicket(id);
    }

    @GetMapping("/restaurant/{restaurantId}")
    public List<TicketResponse> getByRestaurant(@PathVariable Long restaurantId) {
        return ticketService.getTicketsByRestaurant(restaurantId);
    }

    @PutMapping("/{id}")
    public TicketResponse revise(@PathVariable Long id, @Valid @RequestBody TicketRequest request) {
        return ticketService.reviseTicket(id, request);
    }

    @PatchMapping("/{id}/status")
    public TicketResponse updateStatus(@PathVariable Long id,
                                       @RequestParam TicketState state,
                                       @Valid @RequestBody(required = false) AcceptTicketRequest request) {
        return ticketService.updateStatus(id, state, request);
    }

    @PatchMapping("/restaurant/{restaurantId}/{id}/status")
    public TicketResponse updateRestaurantTicketStatus(@PathVariable Long restaurantId,
                                                       @PathVariable Long id,
                                                       @RequestParam TicketState state,
                                                       @Valid @RequestBody(required = false) AcceptTicketRequest request) {
        return ticketService.updateStatusForRestaurant(restaurantId, id, state, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        ticketService.deleteTicket(id);
        return ResponseEntity.noContent().build();
    }
}
