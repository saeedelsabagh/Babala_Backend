package com.babala.backend.repository;
public interface HourlyOrderCount {
    Integer getYear();
    Integer getMonth();
    Integer getDay();
    Integer getHour();
    long getTotal();
}
