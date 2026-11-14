package com.babala.backend.controller;
import com.babala.backend.dto.api.*;
import com.babala.backend.service.*;
import com.babala.backend.entity.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

@RestController @RequestMapping("/api/merchant/shipments") @RequiredArgsConstructor
@PreAuthorize("hasRole('MERCHANT')")
public class ShipmentController {
    private final ShipmentService shipments;
    @GetMapping public PageResponse<ShipmentResponse> list(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return shipments.list(page,size); }
    @PutMapping("/{id}") public ShipmentResponse update(@PathVariable Long id,@Valid @RequestBody UpdateShipmentRequest request) { return shipments.update(id,request); }

}
