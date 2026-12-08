package com.stockastic.identity.controller;

import com.stockastic.identity.dto.request.IdentityScaffoldRequest;
import com.stockastic.identity.dto.response.IdentityScaffoldResponse;
import com.stockastic.identity.service.IdentityScaffoldService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/identity/scaffold")
@RequiredArgsConstructor
public class IdentityScaffoldController {

    private final IdentityScaffoldService identityScaffoldService;

    @PostMapping
    public ResponseEntity<IdentityScaffoldResponse> create(
            @Valid @RequestBody IdentityScaffoldRequest request) {
        return ResponseEntity.ok(identityScaffoldService.create(request));
    }
}
