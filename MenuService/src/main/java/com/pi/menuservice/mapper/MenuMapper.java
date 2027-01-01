package com.pi.menuservice.mapper;

import org.springframework.stereotype.Component;
import com.pi.menuservice.dto.MenuRequest;
import com.pi.menuservice.dto.MenuResponse;
import com.pi.menuservice.entity.Menu;

@Component
public class MenuMapper {
    public Menu toEntity(MenuRequest request, Long restaurantId) {
        Menu menu = new Menu();
        menu.setNom(request.nom());
        menu.setPrix(request.prix());
        menu.setRestaurantId(restaurantId);
        return menu;
    }
    public void updateEntity(Menu menu, MenuRequest request) {
        menu.setNom(request.nom());
        menu.setPrix(request.prix());
    }
    public MenuResponse toResponse(Menu menu) {
        return new MenuResponse(menu.getId(), menu.getNom(), menu.getPrix(), menu.getRestaurantId());
    }
}
