package edu.cit.gabutan.location.controller;

import edu.cit.gabutan.location.dto.ReverseGeocodeResponse;
import edu.cit.gabutan.location.service.ReverseGeocodingService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/location")
public class LocationController {

    private final ReverseGeocodingService reverseGeocodingService;

    public LocationController(
            ReverseGeocodingService reverseGeocodingService) {
        this.reverseGeocodingService = reverseGeocodingService;
    }

    @GetMapping("/reverse-geocode")
    public ResponseEntity<ReverseGeocodeResponse> reverseGeocode(
            @RequestParam BigDecimal latitude,
            @RequestParam BigDecimal longitude) {

        String address = reverseGeocodingService.reverseGeocode(
                latitude,
                longitude
        );

        return ResponseEntity.ok(
                new ReverseGeocodeResponse(address)
        );
    }
}