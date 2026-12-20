package com.overmild.mugs.controllers;

import com.overmild.mugs.mappers.ResponseMapper;
import com.overmild.mugs.models.OwnerResponse;
import com.overmild.mugs.models.UpdateOwnerRequest;
import com.overmild.mugs.services.OwnerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class OwnerController {

    private final OwnerService ownerService;
    private final ResponseMapper mapper;

    @GetMapping("/api/me")
    public OwnerResponse getMe(@AuthenticationPrincipal Jwt jwt) {
        return mapper.toOwnerResponse(ownerService.getOrCreate(CurrentUser.ownerId(jwt), CurrentUser.email(jwt)));
    }

    @PatchMapping("/api/me")
    public OwnerResponse updateMe(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateOwnerRequest request) {
        return mapper.toOwnerResponse(
                ownerService.update(CurrentUser.ownerId(jwt), CurrentUser.email(jwt), request));
    }
}
