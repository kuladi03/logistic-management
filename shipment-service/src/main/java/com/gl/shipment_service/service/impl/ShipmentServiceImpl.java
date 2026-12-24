package com.gl.shipment_service.service.impl;

import com.gl.shipment_service.dto.ShipmentDTO;
import com.gl.shipment_service.dto.request.ShipmentRequestDTO;
import com.gl.shipment_service.dto.request.ShipmentUpdateDTO;
import com.gl.shipment_service.dto.request.ShipmentStatusUpdateDTO;
import com.gl.shipment_service.dto.response.ShipmentSummaryDTO;
import com.gl.shipment_service.dto.response.WarehouseDTO;
import com.gl.shipment_service.entity.Shipment;
import com.gl.shipment_service.entity.Status;
import com.gl.shipment_service.entity.TrackingHistory;
import com.gl.shipment_service.exception.ShipmentNotDeleted;
import com.gl.shipment_service.exception.ShipmentNotFound;
import com.gl.shipment_service.exception.WarehouseNotAvailable;
import com.gl.shipment_service.kafka.event.ShipmentCreatedEvent;
import com.gl.shipment_service.kafka.producer.ShipmentEventProducer;
import com.gl.shipment_service.mapper.Mapper;
import com.gl.shipment_service.repository.ShipmentRepository;
import com.gl.shipment_service.security.ShipmentAuthorizationService;
import com.gl.shipment_service.service.ShipmentService;
import com.gl.shipment_service.service.impl.communication.WarehouseCommunication;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.ConditionalOperators;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
public class ShipmentServiceImpl implements ShipmentService {

    private final ShipmentRepository shipmentRepository;
    private final Mapper mapper;
    private final WarehouseCommunication warehouseCommunication;
    private final MongoTemplate mongoTemplate;
    private final ShipmentAuthorizationService shipmentAuthorizationService;
    private final ShipmentEventProducer shipmentEventProducer;

    public ShipmentServiceImpl(
            ShipmentRepository shipmentRepository,
            Mapper mapper,
            WarehouseCommunication warehouseCommunication,
            MongoTemplate mongoTemplate,
            ShipmentAuthorizationService shipmentAuthorizationService,
            ShipmentEventProducer shipmentEventProducer
    ){
        this.shipmentRepository=shipmentRepository;
        this.mapper=mapper;
        this.warehouseCommunication=warehouseCommunication;
        this.mongoTemplate=mongoTemplate;
        this.shipmentAuthorizationService=shipmentAuthorizationService;
        this.shipmentEventProducer=shipmentEventProducer;
    }

    @Override
    public ShipmentDTO createShipment(ShipmentRequestDTO shipmentRequestDTO) {
        UUID warehouseId;
        warehouseId = shipmentRequestDTO.getOriginWarehouseId();
        if (!warehouseCommunication.isWarehouseAvailable(warehouseId, shipmentRequestDTO.getWeight())) {
            throw new WarehouseNotAvailable("Warehouse is not available");
        }

        Shipment shipment = mapper.toShipmentEntity(shipmentRequestDTO);

        shipment.setId(UUID.randomUUID());
        shipment.setTrackingId("SHP-"+UUID.randomUUID());
        shipment.setStatus(Status.CREATED);
        shipment.setDeleted(false);
        shipment.setUserId(getUserId());

        shipment.setTrackingHistory(createInitialTrackingHistory());
        Instant creationTime = Instant.now();
        shipment.setCreatedAt(creationTime);
        shipment.setUpdatedAt(creationTime);

        Shipment savedShipment = shipmentRepository.save(shipment);
        warehouseCommunication.reserveCapacity(warehouseId, shipment.getWeight());

//        Kafka event

        ShipmentCreatedEvent event = new ShipmentCreatedEvent(
                UUID.randomUUID(),
                "SHIPMENT_CREATED",
                savedShipment.getId(),
                savedShipment.getUserId(),
                savedShipment.getStatus()
        );

        shipmentEventProducer.publishShipmentCreated(event)
                .whenComplete((result , exception) -> {
                    if(exception != null){
                        log.error(
                                "Failed to publish shipment created event for shipmentId : {}",
                                savedShipment.getId(),
                                exception
                        );
                    } else {
                        log.info(
                                "Shipment created event published. ShipmentId: {}, Topic: {}, Partition: {}, Offset: {}",
                                savedShipment.getId(),
                                result.getRecordMetadata().topic(),
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset()
                        );
                    }
                });


        return mapper.toShipmentDTO(savedShipment);
    }

    @Override
    public ShipmentDTO getShipment(UUID id) {
        Shipment shipment = findActiveShipmentById(id);
        return mapper.toShipmentDTO(shipment);
    }

    @Override
    public List<ShipmentDTO> getAllShipments() {
        List<Shipment> shipments = shipmentRepository.findAll();
        List<ShipmentDTO> shipmentDTOs = shipments
                .stream()
                .filter(shipment -> !shipment.isDeleted())
                .map(shipment -> mapper.toShipmentDTO(shipment))
                .toList();
        return shipmentDTOs;
    }

    @Override
    public void deleteShipment(UUID id) {
        Shipment shipment = findActiveShipmentById(id);
        double weight = shipment.getWeight();
            shipment.setDeleted(true);
            shipment.setUpdatedAt(Instant.now());
            shipmentRepository.save(shipment);
            warehouseCommunication.decreaseCapacity(shipment.getOriginWarehouseId(),weight);
            publishShipmentEvent(shipment, "SHIPMENT_DELETED");
    }

    @Override
    public void permanentlyDeleteShipment(UUID id) {
        Shipment shipment = shipmentRepository
                .findById(id)
                .orElseThrow(() -> new ShipmentNotFound("Shipment with id :" + id + " not found."));
        if(!shipment.isDeleted()){
            throw new ShipmentNotDeleted("Shipment with id :" + id + " is not deleted.");
        }
        shipmentRepository.delete(shipment);
    }

    @Override
    public ShipmentDTO updateShipment(UUID id, ShipmentUpdateDTO shipmentUpdateDTO) {
        Shipment shipment = findActiveShipmentById(id);

            if(shipmentUpdateDTO.getReceiver() != null){
                shipment.setReceiver(shipmentUpdateDTO.getReceiver());
            }

            if(shipmentUpdateDTO.getWeight() != null){
                shipment.setWeight(shipmentUpdateDTO.getWeight());
            }
        shipment.setUpdatedAt(Instant.now());
        Shipment savedShipment = shipmentRepository.save(shipment);
        publishShipmentEvent(savedShipment, "SHIPMENT_UPDATED");
        return mapper.toShipmentDTO(savedShipment);
    }

    @Override
    public ShipmentDTO updateShipmentStatus(UUID id, ShipmentStatusUpdateDTO shipmentStatusUpdateDTO) {
        if (shipmentStatusUpdateDTO.getStatus() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Shipment status is required.");
        }
        Shipment shipment = findActiveShipmentById(id);
        shipment.setStatus(shipmentStatusUpdateDTO.getStatus());
        TrackingHistory update = new TrackingHistory();
        update.setStatus(shipmentStatusUpdateDTO.getStatus());
        update.setDescription("Shipment status updated");
        update.setTimeStamp(Instant.now());
        if (shipment.getTrackingHistory() == null) shipment.setTrackingHistory(new ArrayList<>());
        shipment.getTrackingHistory().add(update);
        shipment.setUpdatedAt(Instant.now());
        Shipment savedShipment = shipmentRepository.save(shipment);
        publishShipmentEvent(savedShipment, "SHIPMENT_STATUS_UPDATED");
        return mapper.toShipmentDTO(savedShipment);
    }

    @Override
    public WarehouseDTO getWarehouseDetails(UUID warehouseId) {
        return warehouseCommunication.getWarehouseDetails(warehouseId).getBody();
    }

    @Override
    public Page<ShipmentDTO> getAllShipments(int page, int size, Status status, String sortBy, String sortOrder) {
        Sort sort = Sort.unsorted();
        if(sortBy != null && !sortBy.isBlank()){
            Sort.Direction sortDirection =
                    "ASC".equalsIgnoreCase(sortOrder) ? Sort.Direction.ASC : Sort.Direction.DESC;

            sort = Sort.by(sortDirection, sortBy);
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                sort
        );

        Page<Shipment> shipmentPage = null;

        if(status != null){
            shipmentPage = shipmentRepository.findByStatusAndDeleted(
                    status,
                    false,
                    pageable
            );
        } else {
            shipmentPage = shipmentRepository.findByDeleted(
                    false,
                    pageable);

        }
        return shipmentPage.map(
                shipment -> mapper.toShipmentDTO(shipment)
        );
    }

    private List<TrackingHistory> createInitialTrackingHistory(){
        TrackingHistory trackingHistory = new TrackingHistory();
        trackingHistory.setStatus(Status.CREATED);
//        trackingHistory.setLocation();
        trackingHistory.setDescription("Created new shipment");
        trackingHistory.setTimeStamp(Instant.now());

        List<TrackingHistory> history= new ArrayList<>();
        history.add(trackingHistory);
        return history;
    }

    private Shipment findActiveShipmentById(UUID id){
        return shipmentRepository
                .findById(id)
                .filter(existingShipment -> !existingShipment.isDeleted())
                .orElseThrow(() -> new ShipmentNotFound("Shipment with id : " + id + " not found."));
    }

    // Publish a change only after the corresponding shipment write has succeeded.
    private void publishShipmentEvent(Shipment shipment, String eventType) {
        ShipmentCreatedEvent event = new ShipmentCreatedEvent(
                UUID.randomUUID(), eventType, shipment.getId(), shipment.getUserId(), shipment.getStatus());
        shipmentEventProducer.publishShipmentCreated(event).whenComplete((result, exception) -> {
            if (exception != null) {
                log.error("Failed to publish {} event for shipmentId: {}", eventType, shipment.getId(), exception);
            } else {
                log.info("{} event published. ShipmentId: {}, Topic: {}, Partition: {}, Offset: {}",
                        eventType, shipment.getId(), result.getRecordMetadata().topic(),
                        result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
            }
        });
    }

    private UUID getUserId() {
        return (UUID) SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getPrincipal();
    }

    public ShipmentSummaryDTO getShipmentDashboard(){
        Aggregation aggregation = Aggregation.newAggregation(
                // Stage 1: Exclude deleted shipments
                Aggregation.match(
                        Criteria.where("deleted").is(false)
                ),

                // Stage 2: Calculate dashboard metrics
                Aggregation.group()
                        .count().as("totalShipments")

                        .sum(
                                ConditionalOperators.when(
                                        Criteria.where("status").is(Status.IN_TRANSIT)
                                ).then(1).otherwise(0)
                        ).as("inTransit")

                        .sum(
                                ConditionalOperators.when(
                                        Criteria.where("status").is(Status.DELIVERED)
                                ).then(1).otherwise(0)
                        ).as("delivered")

                        .sum(
                                ConditionalOperators.when(
                                        Criteria.where("status")
                                ).then(1).otherwise(0)
                        ).as("totalStatus")
        );

        ShipmentSummaryDTO result = mongoTemplate.aggregate(
                aggregation,
                Shipment.class,
                ShipmentSummaryDTO.class
        ).getUniqueMappedResult();

        if(result == null) return new ShipmentSummaryDTO();

        double deliveredPercentage = result.getTotalShipments() == 0
                ? 0
                : ((double) result.getDelivered() / result.getTotalShipments()) * 100;

        result.setDeliveredPercentage(Math.round(deliveredPercentage * 100.0) / 100.0);
        result.setOtherStatuses(
                result.getTotalShipments()
                - result.getDelivered()
                - result.getInTransit()
        );

        return result;
    }
}
