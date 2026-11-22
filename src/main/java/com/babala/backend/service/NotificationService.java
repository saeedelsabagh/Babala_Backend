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
public class NotificationService {
    private final NotificationRepository notifications;
    private final CurrentUserService current;
    public void send(User recipient,Order order,String title,String message) {
        if(recipient==null)return;
        var notification=new Notification();notification.setUser(recipient);notification.setOrder(order);notification.setTitle(title);notification.setMessage(message);notifications.save(notification);
    }
    @Transactional(readOnly=true)
    public PageResponse<NotificationResponse> list(int page,int size) {
        return PageResponse.from(notifications.findByUserId(current.principal().id(),Paging.of(page,size)).map(n -> new NotificationResponse(n.getId(),n.getOrder()==null?null:n.getOrder().getId(),n.getTitle(),n.getMessage(),n.getRead(),n.getCreatedAt())));
    }
    @Transactional(readOnly=true)
    public long unreadCount() { return notifications.countByUserIdAndReadFalse(current.principal().id()); }
    public void markRead(Long id) {
        notifications.findByIdAndUserId(id,current.principal().id()).orElseThrow(() -> new ResourceNotFoundException("Notification not found")).setRead(true);
    }

}
