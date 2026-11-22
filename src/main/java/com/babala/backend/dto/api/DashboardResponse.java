package com.babala.backend.dto.api;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import com.babala.backend.entity.*;
public record DashboardResponse(
    long orderCount, long newOrders, long productCount, long customerCount, long openComplaints, BigDecimal sales, long deliveryOrderCount, long totalOrderCount
) {}
