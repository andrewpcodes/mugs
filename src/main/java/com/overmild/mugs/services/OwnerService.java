package com.overmild.mugs.services;

import com.overmild.mugs.models.UpdateOwnerRequest;
import com.overmild.mugs.models.entities.OwnerEntity;
import com.overmild.mugs.repositories.OwnerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static com.overmild.mugs.services.Inputs.optionalText;
import static com.overmild.mugs.services.Inputs.requiredText;

@Service
@RequiredArgsConstructor
public class OwnerService {

    static final String FALLBACK_DISPLAY_NAME = "Mug owner";
    private static final int MAX_DISPLAY_NAME = 50;

    private final OwnerRepository ownerRepository;

    /** Returns the caller's profile, creating it from the JWT on the first request. */
    @Transactional
    public OwnerEntity getOrCreate(UUID ownerId, String email) {
        return ownerRepository.upsert(ownerId, email, defaultDisplayName(email));
    }

    @Transactional
    public OwnerEntity update(UUID ownerId, String email, UpdateOwnerRequest request) {
        OwnerEntity current = getOrCreate(ownerId, email);
        OwnerEntity changed = new OwnerEntity(
                current.id(),
                request.getDisplayName() != null ? requiredText("displayName", request.getDisplayName()) : current.displayName(),
                current.email(),
                request.getAvatarUrl() != null ? optionalText(request.getAvatarUrl().toString()) : current.avatarUrl(),
                request.getHomeVenue() != null ? optionalText(request.getHomeVenue()) : current.homeVenue(),
                current.createdAt(),
                current.updatedAt()
        );
        return ownerRepository.update(changed);
    }

    static String defaultDisplayName(String email) {
        if (email == null || email.isBlank()) {
            return FALLBACK_DISPLAY_NAME;
        }
        String name = email.substring(0, email.contains("@") ? email.indexOf('@') : email.length()).trim();
        if (name.isEmpty()) {
            return FALLBACK_DISPLAY_NAME;
        }
        return name.length() > MAX_DISPLAY_NAME ? name.substring(0, MAX_DISPLAY_NAME) : name;
    }
}
