package org.pi.kitchenservice.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.pi.kitchenservice.model.TicketState;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class KitchenTicketResult {
    private Long orderId;
    private Long ticketId;
    private boolean created;
    private TicketState state;
    private String reason;
}
