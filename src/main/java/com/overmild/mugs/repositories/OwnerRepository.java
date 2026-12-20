package com.overmild.mugs.repositories;

import com.overmild.mugs.models.entities.OwnerEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class OwnerRepository {

    private static final String COLUMNS = "id, display_name, email, avatar_url, home_venue, created_at, updated_at";

    private static final RowMapper<OwnerEntity> ROW_MAPPER = (rs, rowNum) -> new OwnerEntity(
            rs.getObject("id", UUID.class),
            rs.getString("display_name"),
            rs.getString("email"),
            rs.getString("avatar_url"),
            rs.getString("home_venue"),
            rs.getObject("created_at", OffsetDateTime.class).toInstant(),
            rs.getObject("updated_at", OffsetDateTime.class).toInstant()
    );

    private final NamedParameterJdbcTemplate jdbc;

    /**
     * Creates the owner on first sight and keeps the email in step with the JWT. The display name is only used
     * when the row is new.
     */
    public OwnerEntity upsert(UUID id, String email, String defaultDisplayName) {
        return jdbc.queryForObject(
                """
                        INSERT INTO mug_owners (id, display_name, email)
                        VALUES (:id, :displayName, :email)
                        ON CONFLICT (id) DO UPDATE
                            SET email = EXCLUDED.email,
                                updated_at = CASE WHEN mug_owners.email IS DISTINCT FROM EXCLUDED.email
                                                  THEN now() ELSE mug_owners.updated_at END
                        RETURNING %s
                        """.formatted(COLUMNS),
                new MapSqlParameterSource()
                        .addValue("id", id)
                        .addValue("displayName", defaultDisplayName)
                        .addValue("email", email),
                ROW_MAPPER);
    }

    public OwnerEntity update(OwnerEntity owner) {
        return jdbc.queryForObject(
                """
                        UPDATE mug_owners
                        SET display_name = :displayName,
                            avatar_url = :avatarUrl,
                            home_venue = :homeVenue,
                            updated_at = now()
                        WHERE id = :id
                        RETURNING %s
                        """.formatted(COLUMNS),
                new MapSqlParameterSource()
                        .addValue("id", owner.id())
                        .addValue("displayName", owner.displayName())
                        .addValue("avatarUrl", owner.avatarUrl())
                        .addValue("homeVenue", owner.homeVenue()),
                ROW_MAPPER);
    }
}
