package com.parcelflow.identity.controller;

import com.parcelflow.identity.dto.IdentityUserSummaryResponse;
import com.parcelflow.identity.service.AdminUserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping("/{id}")
    public IdentityUserSummaryResponse getUser(@PathVariable long id) {
        return adminUserService.getUser(id);
    }
}
