package com.overmild.mugs.services;

import com.overmild.mugs.configs.MugsProperties;
import com.overmild.mugs.exceptions.ConflictException;
import com.overmild.mugs.exceptions.InvalidRequestException;
import com.overmild.mugs.exceptions.NotFoundException;
import com.overmild.mugs.models.CreateMugRequest;
import com.overmild.mugs.models.UpdateMugRequest;
import com.overmild.mugs.models.entities.FillTotals;
import com.overmild.mugs.models.entities.MugEntity;
import com.overmild.mugs.repositories.FillRepository;
import com.overmild.mugs.repositories.MugRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

import static com.overmild.mugs.services.Inputs.requiredText;

@Service
@RequiredArgsConstructor
public class MugService {

    private static final String DUPLICATE_MESSAGE = "You already have a mug with this number at this venue";

    private final MugRepository mugRepository;
    private final FillRepository fillRepository;
    private final OwnerService ownerService;
    private final MugsProperties properties;

    @Transactional(readOnly = true)
    public List<MugWithStats> list(UUID ownerId) {
        Map<Long, FillTotals> totals = fillRepository.totalsByMugForOwner(ownerId);
        return mugRepository.findAllByOwner(ownerId).stream()
                .map(mug -> withStats(mug, totals.getOrDefault(mug.id(), FillTotals.NONE)))
                .toList();
    }

    @Transactional(readOnly = true)
    public MugWithStats get(UUID ownerId, long mugId) {
        MugEntity mug = requireMug(ownerId, mugId);
        return withStats(mug, fillRepository.totalsForMug(mugId, ownerId));
    }

    @Transactional
    public MugWithStats create(UUID ownerId, String email, CreateMugRequest request) {
        ownerService.getOrCreate(ownerId, email);
        MugEntity mug = validated(new MugEntity(
                null,
                ownerId,
                request.getMugNumber(),
                request.getVenue(),
                request.getSizeOunces(),
                request.getStandardPourOunces() != null ? request.getStandardPourOunces() : properties.defaultStandardPourOunces(),
                request.getMembershipCost(),
                request.getPurchaseDate(),
                request.getRenewalDate(),
                null,
                null
        ));
        return withStats(rejectDuplicate(() -> mugRepository.insert(mug)), FillTotals.NONE);
    }

    @Transactional
    public MugWithStats update(UUID ownerId, long mugId, UpdateMugRequest request) {
        MugEntity current = requireMug(ownerId, mugId);
        MugEntity changed = validated(new MugEntity(
                current.id(),
                current.ownerId(),
                pick(request.getMugNumber(), current.mugNumber()),
                pick(request.getVenue(), current.venue()),
                pick(request.getSizeOunces(), current.sizeOunces()),
                pick(request.getStandardPourOunces(), current.standardPourOunces()),
                pick(request.getMembershipCost(), current.membershipCost()),
                pick(request.getPurchaseDate(), current.purchaseDate()),
                pick(request.getRenewalDate(), current.renewalDate()),
                current.createdAt(),
                current.updatedAt()
        ));
        MugEntity saved = rejectDuplicate(() -> mugRepository.update(changed));
        return withStats(saved, fillRepository.totalsForMug(mugId, ownerId));
    }

    @Transactional
    public void delete(UUID ownerId, long mugId) {
        if (!mugRepository.deleteByIdAndOwner(mugId, ownerId)) {
            throw mugNotFound();
        }
    }

    /** Loads one of the caller's mugs, or reports 404 whether it is missing or someone else's. */
    @Transactional(readOnly = true)
    public MugEntity requireMug(UUID ownerId, long mugId) {
        return mugRepository.findByIdAndOwner(mugId, ownerId).orElseThrow(MugService::mugNotFound);
    }

    private static NotFoundException mugNotFound() {
        return new NotFoundException("Mug not found");
    }

    private static MugWithStats withStats(MugEntity mug, FillTotals totals) {
        return new MugWithStats(mug, MugStatsCalculator.calculate(mug, totals));
    }

    private static MugEntity validated(MugEntity mug) {
        if (mug.standardPourOunces().compareTo(mug.sizeOunces()) > 0) {
            throw new InvalidRequestException("standardPourOunces", "must not be more than sizeOunces");
        }
        if (mug.renewalDate().isBefore(mug.purchaseDate())) {
            throw new InvalidRequestException("renewalDate", "must be on or after purchaseDate");
        }
        return new MugEntity(
                mug.id(),
                mug.ownerId(),
                requiredText("mugNumber", mug.mugNumber()),
                requiredText("venue", mug.venue()),
                mug.sizeOunces(),
                mug.standardPourOunces(),
                mug.membershipCost(),
                mug.purchaseDate(),
                mug.renewalDate(),
                mug.createdAt(),
                mug.updatedAt()
        );
    }

    private static MugEntity rejectDuplicate(Supplier<MugEntity> write) {
        try {
            return write.get();
        } catch (DuplicateKeyException e) {
            throw new ConflictException(DUPLICATE_MESSAGE);
        }
    }

    private static <T> T pick(T requested, T current) {
        return requested != null ? requested : current;
    }
}
