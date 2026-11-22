package com.babala.backend.service;
import com.babala.backend.entity.*;
import com.babala.backend.repository.*;
import com.babala.backend.dto.api.*;
import com.babala.backend.exception.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import java.math.*;
import java.time.*;
import java.util.*;

@Service @RequiredArgsConstructor @Transactional
public class DashboardService {
    private final CurrentUserService current;
    private final OrderRepository orders;
    private final ProductRepository products;
    private final MerchantCustomerRepository customers;
    private final ComplaintRepository complaints;
    private final DeliveryRequestRepository delivery;
    @Transactional(readOnly=true)
    public DashboardResponse summary() {
        Long id=current.merchant().getId();long own=orders.countByMerchantId(id),incoming=delivery.countIncomingOrders(id);
        return new DashboardResponse(own,orders.countByMerchantIdAndStatus(id,OrderStatus.NEW),products.countByMerchantId(id),customers.countByMerchantId(id)+delivery.countBusinessCustomers(id),complaints.countByMerchantIdAndStatusIn(id,List.of(ComplaintStatus.OPEN,ComplaintStatus.IN_PROGRESS)),orders.sales(id),incoming,own+incoming);
    }
    @Transactional(readOnly=true)
    public OrderStatisticsResponse statistics(String view,int offset) {
        if(!view.equals("daily")&&!view.equals("monthly"))throw new BusinessRuleException("view must be daily or monthly");
        if(offset < -100||offset > 100)throw new BusinessRuleException("offset must be between -100 and 100");
        LocalDate today=LocalDate.now(ZoneId.of("Africa/Cairo"));boolean monthly=view.equals("monthly");
        LocalDate start=monthly?LocalDate.of(today.getYear()+offset,1,1):today.minusDays((today.getDayOfWeek().getValue()+1)%7).plusWeeks(offset);
        LocalDate end=monthly?start.plusYears(1):start.plusWeeks(1);
        LocalDate previous=monthly?start.minusYears(1):start.minusWeeks(1);
        var counts=new HashMap<LocalDate,Long>();
        // JDBC stores timestamps in UTC. Group by UTC hour, then place counts
        // into Cairo calendar days; this also handles Cairo DST at midnight.
        for(var row:orders.hourlyCounts(current.merchant().getId(),previous.atStartOfDay(),end.atStartOfDay())) {
            LocalDate cairoDay=LocalDateTime.of(row.getYear(),row.getMonth(),row.getDay(),row.getHour(),0)
                .atZone(ZoneOffset.UTC).withZoneSameInstant(ZoneId.of("Africa/Cairo")).toLocalDate();
            counts.merge(cairoDay,row.getTotal(),Long::sum);
        }
        var buckets=new ArrayList<StatisticsBucket>();long total=0,previousTotal=0;
        for(int i=0;i<(monthly?12:7);i++) {
            LocalDate day=monthly?start.plusMonths(i):start.plusDays(i);long count=0,previousCount=0;
            if(monthly) {
                for(int d=0;d<day.lengthOfMonth();d++)count+=counts.getOrDefault(day.plusDays(d),0L);
                LocalDate old=day.minusYears(1);for(int d=0;d<old.lengthOfMonth();d++)previousCount+=counts.getOrDefault(old.plusDays(d),0L);
            } else { count=counts.getOrDefault(day,0L);previousCount=counts.getOrDefault(day.minusWeeks(1),0L); }
            buckets.add(new StatisticsBucket(day.toString(),count,previousCount));total+=count;previousTotal+=previousCount;
        }
        return new OrderStatisticsResponse(view,start,end.minusDays(1),total,previousTotal,buckets);
    }

}
