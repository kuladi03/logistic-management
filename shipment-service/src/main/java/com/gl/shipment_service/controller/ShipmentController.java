package com.gl.shipment_service.controller;

import com.gl.shipment_service.dto.ShipmentDTO;
import com.gl.shipment_service.dto.request.ShipmentRequestDTO;
import com.gl.shipment_service.dto.request.ShipmentUpdateDTO;
import com.gl.shipment_service.dto.request.ShipmentStatusUpdateDTO;
import com.gl.shipment_service.dto.response.ShipmentSummaryDTO;
import com.gl.shipment_service.dto.response.WarehouseDTO;
import com.gl.shipment_service.entity.Status;
import com.gl.shipment_service.service.ShipmentService;
import com.gl.shipment_service.entity.Receiver;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/shipments")
public class ShipmentController {

    private final ShipmentService shipmentService;

    ShipmentController(ShipmentService shipmentService){
        this.shipmentService=shipmentService;
    }

    @PostMapping("/")
    public ResponseEntity<ShipmentDTO> createShipment(@RequestBody ShipmentRequestDTO shipmentRequestDTO){
        return ResponseEntity.status(HttpStatus.CREATED).body(shipmentService.createShipment(shipmentRequestDTO));
    }

    /** Imports rows with headers: originWarehouseId,receiverFullName,receiverAddress,receiverCity,receiverState,receiverCountry,receiverPostalCode,weight. */
    @PostMapping(value = "/import/csv", consumes = "multipart/form-data")
    public ResponseEntity<CsvImportResult> importCsv(@RequestPart("file") MultipartFile file) {
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CSV file is empty.");
        }

        int imported = 0;
        List<CsvRowError> errors = new ArrayList<>();
        Set<String> requiredHeaders = Set.of("originWarehouseId", "receiverFullName", "receiverAddress",
                "receiverCity", "receiverState", "receiverCountry", "receiverPostalCode", "weight");

        try (Reader reader = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8);
             CSVParser parser = CSVFormat.DEFAULT.builder()
                     .setHeader()
                     .setSkipHeaderRecord(true)
                     .setIgnoreEmptyLines(true)
                     .setTrim(true)
                     .get()
                     .parse(reader)) {
            if (!parser.getHeaderMap().keySet().containsAll(requiredHeaders)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "CSV is missing required headers: " + requiredHeaders);
            }

            for (CSVRecord row : parser) {
                try {
                    ShipmentRequestDTO request = new ShipmentRequestDTO();
                    request.setOriginWarehouseId(UUID.fromString(row.get("originWarehouseId")));
                    double weight = Double.parseDouble(row.get("weight"));
                    if (!Double.isFinite(weight) || weight <= 0) {
                        throw new IllegalArgumentException("weight must be a positive number.");
                    }
                    request.setWeight(weight);
                    Receiver receiver = new Receiver();
                    receiver.setFullName(row.get("receiverFullName"));
                    receiver.setAddress(row.get("receiverAddress"));
                    receiver.setCity(row.get("receiverCity"));
                    receiver.setState(row.get("receiverState"));
                    receiver.setCountry(row.get("receiverCountry"));
                    int postalCode = Integer.parseInt(row.get("receiverPostalCode"));
                    if (receiver.getFullName().isBlank() || receiver.getAddress().isBlank()
                            || receiver.getCity().isBlank() || receiver.getCountry().isBlank() || postalCode < 0) {
                        throw new IllegalArgumentException("receiver name, address, city, country, and valid postal code are required.");
                    }
                    receiver.setPostalCode(postalCode);
                    request.setReceiver(receiver);
                    shipmentService.createShipment(request);
                    imported++;
                } catch (RuntimeException exception) {
                    errors.add(new CsvRowError(row.getRecordNumber(),
                            exception.getMessage() == null ? "Invalid row." : exception.getMessage()));
                }
            }
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Could not read the CSV file.", exception);
        }
        return ResponseEntity.ok(new CsvImportResult(imported, errors.size(), errors));
    }

    public record CsvImportResult(int imported, int failed, List<CsvRowError> errors) { }
    public record CsvRowError(long row, String message) { }

    @GetMapping("/{id}")
    public ResponseEntity<ShipmentDTO> getShipment(@PathVariable UUID id){
        return ResponseEntity.status(HttpStatus.OK).body(shipmentService.getShipment(id));
    }

    @GetMapping("/")
    public ResponseEntity<List<ShipmentDTO>> getAllShipments(){
        return ResponseEntity.status(HttpStatus.OK).body(shipmentService.getAllShipments());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteShipment(@PathVariable UUID id){
        shipmentService.deleteShipment(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @DeleteMapping("/permanent/{id}")
    public ResponseEntity<Void> permanentlyDeleteShipment(@PathVariable UUID id){
        shipmentService.permanentlyDeleteShipment(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ShipmentDTO> updateShipment(@PathVariable UUID id, @RequestBody ShipmentUpdateDTO shipmentUpdateDTO){
        return ResponseEntity.status(HttpStatus.OK).body(shipmentService.updateShipment(id,shipmentUpdateDTO));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ShipmentDTO> updateShipmentStatus(@PathVariable UUID id, @RequestBody ShipmentStatusUpdateDTO shipmentStatusUpdateDTO){
        return ResponseEntity.status(HttpStatus.OK).body(shipmentService.updateShipmentStatus(id, shipmentStatusUpdateDTO));
    }

    @GetMapping("/getWarehouse/{warehouse_id}")
    public ResponseEntity<WarehouseDTO> getWarehouseDetails(@PathVariable UUID warehouse_id){
        return ResponseEntity.status(HttpStatus.OK).body(shipmentService.getWarehouseDetails(warehouse_id));
    }

    @GetMapping
    public Page<ShipmentDTO> getAllShipments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Status status,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String sortOrder ){
        return shipmentService.getAllShipments(page , size , status , sortBy , sortOrder);
    }

    @GetMapping("/dashboard-summary")
    ResponseEntity<ShipmentSummaryDTO> getDashboardSummary(){
        return ResponseEntity.status(HttpStatus.OK).body(shipmentService.getShipmentDashboard());
    }
}
