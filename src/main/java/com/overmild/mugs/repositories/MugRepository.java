package com.overmild.mugs.repositories;

import com.overmild.mugs.models.entities.MugEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Every query is scoped to one owner, so another user's mug is never read or changed. */
@Repository
@RequiredArgsConstructor
public class MugRepository {

    private static final String COLUMNS = """
            id, owner_id, mug_number, venue, size_ounces, standard_pour_ounces, membership_cost,
            purchase_date, renewal_date, created_at, updated_at""";

    private static final RowMapper<MugEntity> ROW_MAPPER = (rs, rowNum) -> new MugEntity(
            rs.getLong("id"),
            rs.getObject("owner_id", UUID.class),
            rs.getString("mug_number"),
            rs.getString("venue"),
            rs.getBigDecimal("size_ounces"),
            rs.getBigDecimal("standard_pour_ounces"),
            rs.getBigDecimal("membership_cost"),
            rs.getObject("purchase_date", LocalDate.class),
            rs.getObject("renewal_date", LocalDate.class),
            rs.getObject("created_at", OffsetDateTime.class).toInstant(),
            rs.getObject("updated_at", OffsetDateTime.class).toInstant()
    );

    private final NamedParameterJdbcTemplate jdbc;

    public List<MugEntity> findAllByOwner(UUID ownerId) {
        return jdbc.query(
                "SELECT %s FROM mugs WHERE owner_id = :ownerId ORDER BY created_at DESC, id DESC".formatted(COLUMNS),
                Map.of("ownerId", ownerId),
                ROW_MAPPER);
    }

    public Optional<MugEntity> findByIdAndOwner(long id, UUID ownerId) {
        return jdbc.query(
                        "SELECT %s FROM mugs WHERE id = :id AND owner_id = :ownerId".formatted(COLUMNS),
                        Map.of("id", id, "ownerId", ownerId),
                        ROW_MAPPER)
                .stream()
                .findFirst();
    }

    public MugEntity insert(MugEntity mug) {
        return jdbc.queryForObject(
                """
                        INSERT INTO mugs (owner_id, mug_number, venue, size_ounces, standard_pour_ounces,
                                          membership_cost, purchase_date, renewal_date)
                        VALUES (:ownerId, :mugNumber, :venue, :sizeOunces, :standardPourOunces,
                                :membershipCost, :purchaseDate, :renewalDate)
                        RETURNING %s
                        """.formatted(COLUMNS),
                params(mug),
                ROW_MAPPER);
    }

    public MugEntity update(MugEntity mug) {
        return jdbc.queryForObject(
                """
                        UPDATE mugs
                        SET mug_number = :mugNumber,
                            venue = :venue,
                            size_ounces = :sizeOunces,
                            standard_pour_ounces = :standardPourOunces,
                            membership_cost = :membershipCost,
                            purchase_date = :purchaseDate,
                            renewal_date = :renewalDate,
                            updated_at = now()
                        WHERE id = :id AND owner_id = :ownerId
                        RETURNING %s
                        """.formatted(COLUMNS),
                params(mug).addValue("id", mug.id()),
                ROW_MAPPER);
    }

    public boolean deleteByIdAndOwner(long id, UUID ownerId) {
        return jdbc.update(
                "DELETE FROM mugs WHERE id = :id AND owner_id = :ownerId",
                Map.of("id", id, "ownerId", ownerId)) > 0;
    }

    private MapSqlParameterSource params(MugEntity mug) {
        return new MapSqlParameterSource()
                .addValue("ownerId", mug.ownerId())
                .addValue("mugNumber", mug.mugNumber())
                .addValue("venue", mug.venue())
                .addValue("sizeOunces", mug.sizeOunces())
                .addValue("standardPourOunces", mug.standardPourOunces())
                .addValue("membershipCost", mug.membershipCost())
                .addValue("purchaseDate", mug.purchaseDate())
                .addValue("renewalDate", mug.renewalDate());
    }
}
