package com.babala.backend.service;
import com.babala.backend.exception.BusinessRuleException;
import org.springframework.data.domain.*;
public final class Paging {
    private Paging() {}
    public static Pageable of(int page,int size) {
        if(page<0||size<1||size>100)throw new BusinessRuleException("page must be >= 0 and size must be between 1 and 100");
        return PageRequest.of(page,size,Sort.by(Sort.Direction.DESC,"id"));
    }
    public static String prefix(String value) {
        return query(value).replace("!","!!").replace("%","!%").replace("_","!_");
    }
    public static String query(String value) {
        if(value==null)return "";
        if(value.length()>100)throw new BusinessRuleException("Search is limited to 100 characters");
        // Prefix searches can use indexes; do not turn input into wildcard SQL.
        return value.trim();
    }
}
