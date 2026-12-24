package com.gl.shipment_service.security;

import com.gl.shipment_service.repository.ShipmentRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class ShipmentAuthorizationService {

    private final ShipmentRepository shipmentRepository;

    public ShipmentAuthorizationService(ShipmentRepository shipmentRepository){
        this.shipmentRepository=shipmentRepository;
    }

        public UUID getCurrentUserId() {
            return (UUID) SecurityContextHolder
                    .getContext()
                    .getAuthentication()
                    .getPrincipal();
        }

        public String getCurrentUserRole() {
            return SecurityContextHolder
                    .getContext()
                    .getAuthentication()
                    .getAuthorities()
                    .iterator()
                    .next()
                    .getAuthority()
                    .replace("ROLE_", "");
        }


}

