package com.overmild.mugs.controllers;

import com.overmild.mugs.mappers.ResponseMapper;
import com.overmild.mugs.models.CreateMugRequest;
import com.overmild.mugs.models.MugResponse;
import com.overmild.mugs.models.UpdateMugRequest;
import com.overmild.mugs.services.MugService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class MugController {

    private final MugService mugService;
    private final ResponseMapper mapper;

    @GetMapping("/api/mugs")
    public List<MugResponse> listMugs(@AuthenticationPrincipal Jwt jwt) {
        return mugService.list(CurrentUser.ownerId(jwt)).stream()
                .map(mapper::toMugResponse)
                .toList();
    }

    @PostMapping("/api/mugs")
    public ResponseEntity<MugResponse> createMug(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateMugRequest request
    ) {
        MugResponse mug = mapper.toMugResponse(
                mugService.create(CurrentUser.ownerId(jwt), CurrentUser.email(jwt), request));
        return ResponseEntity.created(URI.create("/api/mugs/" + mug.getId())).body(mug);
    }

    @GetMapping("/api/mugs/{mugId}")
    public MugResponse getMug(@AuthenticationPrincipal Jwt jwt, @PathVariable @Min(1) long mugId) {
        return mapper.toMugResponse(mugService.get(CurrentUser.ownerId(jwt), mugId));
    }

    @PatchMapping("/api/mugs/{mugId}")
    public MugResponse updateMug(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable @Min(1) long mugId,
            @Valid @RequestBody UpdateMugRequest request
    ) {
        return mapper.toMugResponse(mugService.update(CurrentUser.ownerId(jwt), mugId, request));
    }

    @DeleteMapping("/api/mugs/{mugId}")
    public ResponseEntity<Void> deleteMug(@AuthenticationPrincipal Jwt jwt, @PathVariable @Min(1) long mugId) {
        mugService.delete(CurrentUser.ownerId(jwt), mugId);
        return ResponseEntity.noContent().build();
    }
}
