package com.pi.customerservice.dto;

public record RestaurantResponse(Long id, String nom, AdresseResponse adresse) {
    public record AdresseResponse(String numero, String rue, String cite, String ville) { }
}
