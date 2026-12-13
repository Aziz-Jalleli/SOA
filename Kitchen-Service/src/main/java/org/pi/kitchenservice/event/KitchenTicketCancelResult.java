package org.pi.kitchenservice.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor @AllArgsConstructor
public class KitchenTicketCancelResult {
    private Long orderId;
    private Long ticketId;
    private boolean canceled;
    private String reason;
}
