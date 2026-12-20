package com.overmild.mugs.repositories;

import com.overmild.mugs.models.Pour;
import com.overmild.mugs.models.Style;
import com.overmild.mugs.models.entities.FillEntity;
import com.overmild.mugs.models.entities.FillTotals;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Every query is scoped to one owner and one mug. */
@Repository
@RequiredArgsConstructor
public class FillRepository {

    private static final String COLUMNS =
            "id, mug_id, owner_id, pour, drink_name, style, price, filled_on, note, created_at";

    private static final String TOTALS = """
            count(*) FILTER (WHERE pour = 'FULL') AS full_pours,
            count(*) FILTER (WHERE pour = 'HALF') AS half_pours,
            coalesce(sum(price), 0) AS total_spent,
            max(filled_on) AS last_filled_on""";

    private static final RowMapper<FillEntity> ROW_MAPPER = (rs, rowNum) -> new FillEntity(
            rs.getLong("id"),
            rs.getLong("mug_id"),
            rs.getObject("owner_id", UUID.class),
            Pour.fromValue(rs.getString("pour")),
            rs.getString("drink_name"),
            Style.fromValue(rs.getString("style")),
            rs.getBigDecimal("price"),
            rs.getObject("filled_on", LocalDate.class),
            rs.getString("note"),
            rs.getObject("created_at", OffsetDateTime.class).toInstant()
    );

    private static final RowMapper<FillTotals> TOTALS_MAPPER = (rs, rowNum) -> new FillTotals(
            rs.getInt("full_pours"),
            rs.getInt("half_pours"),
            rs.getBigDecimal("total_spent"),
            rs.getObject("last_filled_on", LocalDate.class)
    );

    private final NamedParameterJdbcTemplate jdbc;

    /** Newest first; either date bound may be null. */
    public List<FillEntity> findAllByMug(long mugId, UUID ownerId, LocalDate from, LocalDate to) {
        return jdbc.query(
                """
                        SELECT %s FROM fills
                        WHERE mug_id = :mugId AND owner_id = :ownerId
                          AND (CAST(:from AS DATE) IS NULL OR filled_on >= :from)
                          AND (CAST(:to AS DATE) IS NULL OR filled_on <= :to)
                        ORDER BY filled_on DESC, id DESC
                        """.formatted(COLUMNS),
                new MapSqlParameterSource()
                        .addValue("mugId", mugId)
                        .addValue("ownerId", ownerId)
                        .addValue("from", from, Types.DATE)
                        .addValue("to", to, Types.DATE),
                ROW_MAPPER);
    }

    public Optional<FillEntity> findByIdAndMug(long id, long mugId, UUID ownerId) {
        return jdbc.query(
                        "SELECT %s FROM fills WHERE id = :id AND mug_id = :mugId AND owner_id = :ownerId"
                                .formatted(COLUMNS),
                        Map.of("id", id, "mugId", mugId, "ownerId", ownerId),
                        ROW_MAPPER)
                .stream()
                .findFirst();
    }

    public FillEntity insert(FillEntity fill) {
        return jdbc.queryForObject(
                """
                        INSERT INTO fills (mug_id, owner_id, pour, drink_name, style, price, filled_on, note)
                        VALUES (:mugId, :ownerId, :pour, :drinkName, :style, :price, :filledOn, :note)
                        RETURNING %s
                        """.formatted(COLUMNS),
                params(fill),
                ROW_MAPPER);
    }

    public FillEntity update(FillEntity fill) {
        return jdbc.queryForObject(
                """
                        UPDATE fills
                        SET pour = :pour,
                            drink_name = :drinkName,
                            style = :style,
                            price = :price,
                            filled_on = :filledOn,
                            note = :note
                        WHERE id = :id AND mug_id = :mugId AND owner_id = :ownerId
                        RETURNING %s
                        """.formatted(COLUMNS),
                params(fill).addValue("id", fill.id()),
                ROW_MAPPER);
    }

    public boolean deleteByIdAndMug(long id, long mugId, UUID ownerId) {
        return jdbc.update(
                "DELETE FROM fills WHERE id = :id AND mug_id = :mugId AND owner_id = :ownerId",
                Map.of("id", id, "mugId", mugId, "ownerId", ownerId)) > 0;
    }

    public FillTotals totalsForMug(long mugId, UUID ownerId) {
        return jdbc.queryForObject(
                "SELECT %s FROM fills WHERE mug_id = :mugId AND owner_id = :ownerId".formatted(TOTALS),
                Map.of("mugId", mugId, "ownerId", ownerId),
                TOTALS_MAPPER);
    }

    /** Totals for every mug the owner has fills on, keyed by mug id; mugs with no fills are absent. */
    public Map<Long, FillTotals> totalsByMugForOwner(UUID ownerId) {
        Map<Long, FillTotals> totals = new HashMap<>();
        jdbc.query(
                "SELECT mug_id, %s FROM fills WHERE owner_id = :ownerId GROUP BY mug_id".formatted(TOTALS),
                Map.of("ownerId", ownerId),
                rs -> {
                    totals.put(rs.getLong("mug_id"), TOTALS_MAPPER.mapRow(rs, 0));
                });
        return totals;
    }

    private MapSqlParameterSource params(FillEntity fill) {
        return new MapSqlParameterSource()
                .addValue("mugId", fill.mugId())
                .addValue("ownerId", fill.ownerId())
                .addValue("pour", fill.pour().getValue())
                .addValue("drinkName", fill.drinkName())
                .addValue("style", fill.style().getValue())
                .addValue("price", fill.price())
                .addValue("filledOn", fill.filledOn())
                .addValue("note", fill.note());
    }
}
