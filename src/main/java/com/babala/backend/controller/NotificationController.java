package com.babala.backend.controller;
import com.babala.backend.dto.api.*;
import com.babala.backend.service.*;
import com.babala.backend.entity.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

@RestController @RequestMapping("/api/notifications") @RequiredArgsConstructor
public class NotificationController {
    private final NotificationService notifications;
    @GetMapping @PreAuthorize("isAuthenticated()")
    public PageResponse<NotificationResponse> list(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return notifications.list(page,size); }
    @GetMapping("/unread-count") @PreAuthorize("isAuthenticated()")
    public java.util.Map<String,Long> unread() { return java.util.Map.of("count",notifications.unreadCount()); }
    @PatchMapping("/{id}/read") @PreAuthorize("isAuthenticated()") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void read(@PathVariable Long id) { notifications.markRead(id); }

}
