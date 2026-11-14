package com.babala.backend.controller;
import com.babala.backend.dto.api.*;
import com.babala.backend.service.*;
import com.babala.backend.entity.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

@RestController @RequestMapping("/api/merchant/dashboard") @RequiredArgsConstructor
@PreAuthorize("hasRole('MERCHANT')")
public class DashboardController {
    private final DashboardService dashboard;
    @GetMapping public DashboardResponse summary() { return dashboard.summary(); }
    @GetMapping("/statistics")
    public OrderStatisticsResponse statistics(@RequestParam(defaultValue="daily") String view,@RequestParam(defaultValue="0") int offset) { return dashboard.statistics(view,offset); }

}
