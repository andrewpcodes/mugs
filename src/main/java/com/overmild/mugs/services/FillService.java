package com.overmild.mugs.services;

import com.overmild.mugs.exceptions.InvalidRequestException;
import com.overmild.mugs.exceptions.NotFoundException;
import com.overmild.mugs.models.CreateFillRequest;
import com.overmild.mugs.models.UpdateFillRequest;
import com.overmild.mugs.models.entities.FillEntity;
import com.overmild.mugs.repositories.FillRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static com.overmild.mugs.services.Inputs.optionalText;
import static com.overmild.mugs.services.Inputs.requiredText;

@Service
public class FillService {

    /** The furthest-ahead time zone; a date after today there is in the future for everyone. */
    private static final ZoneOffset EARLIEST_ZONE = ZoneOffset.ofHours(14);

    private final FillRepository fillRepository;
    private final MugService mugService;
    private final Clock clock;

    @Autowired
    public FillService(FillRepository fillRepository, MugService mugService) {
        this(fillRepository, mugService, Clock.systemUTC());
    }

    /** All dates and times are UTC; tests pass a fixed clock. */
    FillService(FillRepository fillRepository, MugService mugService, Clock clock) {
        this.fillRepository = fillRepository;
        this.mugService = mugService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<FillEntity> list(UUID ownerId, long mugId, LocalDate from, LocalDate to) {
        mugService.requireMug(ownerId, mugId);
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidRequestException("from", "must be on or before to");
        }
        return fillRepository.findAllByMug(mugId, ownerId, from, to);
    }

    @Transactional
    public FillEntity create(UUID ownerId, long mugId, CreateFillRequest request) {
        mugService.requireMug(ownerId, mugId);
        FillEntity fill = validated(new FillEntity(
                null,
                mugId,
                ownerId,
                request.getPour(),
                request.getDrinkName(),
                request.getStyle(),
                request.getPrice(),
                request.getFilledOn() != null ? request.getFilledOn() : LocalDate.now(clock),
                request.getNote(),
                null
        ));
        return fillRepository.insert(fill);
    }

    @Transactional
    public FillEntity update(UUID ownerId, long mugId, long fillId, UpdateFillRequest request) {
        FillEntity current = fillRepository.findByIdAndMug(fillId, mugId, ownerId)
                .orElseThrow(FillService::fillNotFound);
        FillEntity changed = validated(new FillEntity(
                current.id(),
                current.mugId(),
                current.ownerId(),
                request.getPour() != null ? request.getPour() : current.pour(),
                request.getDrinkName() != null ? request.getDrinkName() : current.drinkName(),
                request.getStyle() != null ? request.getStyle() : current.style(),
                request.getPrice() != null ? request.getPrice() : current.price(),
                request.getFilledOn() != null ? request.getFilledOn() : current.filledOn(),
                request.getNote() != null ? request.getNote() : current.note(),
                current.createdAt()
        ));
        return fillRepository.update(changed);
    }

    @Transactional
    public void delete(UUID ownerId, long mugId, long fillId) {
        if (!fillRepository.deleteByIdAndMug(fillId, mugId, ownerId)) {
            throw fillNotFound();
        }
    }

    private FillEntity validated(FillEntity fill) {
        if (fill.filledOn().isAfter(LocalDate.ofInstant(clock.instant(), EARLIEST_ZONE))) {
            throw new InvalidRequestException("filledOn", "must not be in the future");
        }
        return new FillEntity(
                fill.id(),
                fill.mugId(),
                fill.ownerId(),
                fill.pour(),
                requiredText("drinkName", fill.drinkName()),
                fill.style(),
                fill.price(),
                fill.filledOn(),
                optionalText(fill.note()),
                fill.createdAt()
        );
    }

    private static NotFoundException fillNotFound() {
        return new NotFoundException("Fill not found");
    }
}
