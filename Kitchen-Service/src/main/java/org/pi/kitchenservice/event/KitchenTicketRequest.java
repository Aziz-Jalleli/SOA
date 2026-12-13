package org.pi.kitchenservice.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.pi.kitchenservice.dto.LineItemRequest;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class KitchenTicketRequest {
    private Long orderId;
    private Long restaurantId;
    private List<LineItemRequest> lineItems;
}
