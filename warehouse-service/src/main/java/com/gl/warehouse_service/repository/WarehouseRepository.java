package com.gl.warehouse_service.repository;

import com.gl.warehouse_service.entity.Status;
import com.gl.warehouse_service.entity.Warehouse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.UUID;

public interface WarehouseRepository extends MongoRepository<Warehouse, UUID> {
    Page<Warehouse> findByStatusAndDeleted(Status status, boolean b, Pageable pageable);

    Page<Warehouse> findByDeleted(boolean b, Pageable pageable);

    List<Warehouse> findByManagerIdAndDeleted(UUID managerId, boolean b);
}
