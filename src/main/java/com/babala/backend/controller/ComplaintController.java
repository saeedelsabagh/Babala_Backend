package com.babala.backend.controller;
import com.babala.backend.dto.api.*;
import com.babala.backend.service.*;
import com.babala.backend.entity.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

@RestController @RequestMapping("/api/complaints") @RequiredArgsConstructor
public class ComplaintController {
    private final ComplaintService complaints;
    @PostMapping @PreAuthorize("hasAnyRole('CUSTOMER','MERCHANT')") @ResponseStatus(HttpStatus.CREATED)
    public ComplaintResponse create(@Valid @RequestBody ComplaintRequest request) { return complaints.create(request); }
    @GetMapping @PreAuthorize("hasAnyRole('CUSTOMER','MERCHANT')")
    public PageResponse<ComplaintResponse> list(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return complaints.list(page,size); }
    @PatchMapping("/{id}/status") @PreAuthorize("hasRole('MERCHANT')")
    public ComplaintResponse status(@PathVariable Long id,@Valid @RequestBody ComplaintStatusRequest request) { return complaints.status(id,request); }

}
