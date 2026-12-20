package com.overmild.mugs.controllers;

import com.overmild.mugs.mappers.ResponseMapper;
import com.overmild.mugs.models.CreateFillRequest;
import com.overmild.mugs.models.FillResponse;
import com.overmild.mugs.models.UpdateFillRequest;
import com.overmild.mugs.services.FillService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class FillController {

    private final FillService fillService;
    private final ResponseMapper mapper;

    @GetMapping("/api/mugs/{mugId}/fills")
    public List<FillResponse> listFills(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable @Min(1) long mugId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return fillService.list(CurrentUser.ownerId(jwt), mugId, from, to).stream()
                .map(mapper::toFillResponse)
                .toList();
    }

    @PostMapping("/api/mugs/{mugId}/fills")
    public ResponseEntity<FillResponse> createFill(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable @Min(1) long mugId,
            @Valid @RequestBody CreateFillRequest request
    ) {
        FillResponse fill = mapper.toFillResponse(fillService.create(CurrentUser.ownerId(jwt), mugId, request));
        return ResponseEntity.created(URI.create("/api/mugs/" + mugId + "/fills/" + fill.getId())).body(fill);
    }

    @PatchMapping("/api/mugs/{mugId}/fills/{fillId}")
    public FillResponse updateFill(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable @Min(1) long mugId,
            @PathVariable @Min(1) long fillId,
            @Valid @RequestBody UpdateFillRequest request
    ) {
        return mapper.toFillResponse(fillService.update(CurrentUser.ownerId(jwt), mugId, fillId, request));
    }

    @DeleteMapping("/api/mugs/{mugId}/fills/{fillId}")
    public ResponseEntity<Void> deleteFill(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable @Min(1) long mugId,
            @PathVariable @Min(1) long fillId
    ) {
        fillService.delete(CurrentUser.ownerId(jwt), mugId, fillId);
        return ResponseEntity.noContent().build();
    }
}
