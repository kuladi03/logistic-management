package com.gl.shipment_service.repository;

import com.gl.shipment_service.entity.Shipment;
import com.gl.shipment_service.entity.Status;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface ShipmentRepository extends MongoRepository<Shipment, UUID> {
    Page<Shipment> findByUserIdAndDeleted(UUID id, boolean isDeleted, Pageable pageable);
    Page<Shipment> findByUserIdAndStatusAndDeleted(UUID id, Status status , boolean isDeleted, Pageable pageable);

    Page<Shipment> findByStatusAndDeleted(Status status, boolean b, Pageable pageable);

    Page<Shipment> findByDeleted(boolean b, Pageable pageable);
}
