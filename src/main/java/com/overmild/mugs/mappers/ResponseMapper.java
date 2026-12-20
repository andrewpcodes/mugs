package com.overmild.mugs.mappers;

import com.overmild.mugs.models.FillResponse;
import com.overmild.mugs.models.MugResponse;
import com.overmild.mugs.models.OwnerResponse;
import com.overmild.mugs.models.entities.FillEntity;
import com.overmild.mugs.models.entities.OwnerEntity;
import com.overmild.mugs.services.MugWithStats;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.net.URI;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Mapper(componentModel = "spring")
public interface ResponseMapper {

    OwnerResponse toOwnerResponse(OwnerEntity owner);

    @Mapping(target = ".", source = "mug")
    @Mapping(target = "stats", source = "stats")
    MugResponse toMugResponse(MugWithStats mugWithStats);

    FillResponse toFillResponse(FillEntity fill);

    default OffsetDateTime map(Instant value) {
        return value == null ? null : value.atOffset(ZoneOffset.UTC);
    }

    default URI map(String value) {
        return value == null ? null : URI.create(value);
    }
}
