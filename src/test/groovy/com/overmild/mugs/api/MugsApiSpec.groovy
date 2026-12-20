package com.overmild.mugs.api

import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import org.spockframework.spring.SpringBean
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActions
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder
import spock.lang.Specification

import java.time.LocalDate
import java.time.ZoneOffset

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

/** Runs every endpoint through security, validation and SQL against a real Postgres. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig)
class MugsApiSpec extends Specification {

    static final String ALICE = "1d20f53f-2c6d-49d1-8f36-8eaf2d9f9939"
    static final String BOB = "7a0e3c55-9d61-4c3e-a2a4-5b1f0f6e2c11"

    @Autowired
    MockMvc mockMvc

    @Autowired
    JdbcTemplate jdbcTemplate

    @SpringBean
    JwtDecoder jwtDecoder = Mock()

    def setup() {
        jdbcTemplate.execute("TRUNCATE fills, mugs, mug_owners RESTART IDENTITY CASCADE")
    }

    // Owner profile

    def "requests without a token are rejected"() {
        expect:
        mockMvc.perform(get(path)).andExpect(status().isUnauthorized())

        where:
        path << ["/api/me", "/api/mugs", "/api/mugs/1", "/api/mugs/1/fills"]
    }

    def "the profile is created from the token on first request"() {
        expect:
        call(get("/api/me"), ALICE)
                .andExpect(status().isOk())
                .andExpect(jsonPath('$.id').value(ALICE))
                .andExpect(jsonPath('$.displayName').value("alice"))
                .andExpect(jsonPath('$.email').value("alice@example.com"))
    }

    def "the profile can be updated, leaving other fields alone"() {
        given:
        call(patch("/api/me").content(json(homeVenue: "Overmild Brewing")), ALICE).andExpect(status().isOk())

        expect:
        call(patch("/api/me").content(json(displayName: "  Al  ", avatarUrl: "https://example.com/a.png")), ALICE)
                .andExpect(status().isOk())
                .andExpect(jsonPath('$.displayName').value("Al"))
                .andExpect(jsonPath('$.avatarUrl').value("https://example.com/a.png"))
                .andExpect(jsonPath('$.homeVenue').value("Overmild Brewing"))
    }

    def "a blank display name is rejected"() {
        expect:
        call(patch("/api/me").content(json(displayName: "   ")), ALICE)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath('$.errors[0].field').value("displayName"))
    }

    // Mugs

    def "creating a mug returns 201 with a location, the default standard pour and empty stats"() {
        expect:
        call(post("/api/mugs").content(json(mugInput())), ALICE)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/mugs/1"))
                .andExpect(jsonPath('$.id').value(1))
                .andExpect(jsonPath('$.mugNumber').value("42"))
                .andExpect(jsonPath('$.venue').value("Overmild Brewing"))
                .andExpect(jsonPath('$.standardPourOunces').value(16.0d))
                .andExpect(jsonPath('$.stats.fillCount').value(0))
                .andExpect(jsonPath('$.stats.leftToPayoff').value(75.00d))
                .andExpect(jsonPath('$.stats.paidOff').value(false))
                .andExpect(jsonPath('$.createdAt').exists())
    }

    def "invalid mugs are rejected with the field that failed"() {
        expect:
        call(post("/api/mugs").content(json(mugInput(changes))), ALICE)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath('$.errors[0].field').value(field))

        where:
        changes                                                  || field
        [venue: null]                                            || "venue"
        [mugNumber: ""]                                          || "mugNumber"
        [mugNumber: "  "]                                        || "mugNumber"
        [sizeOunces: 0]                                          || "sizeOunces"
        [standardPourOunces: 24]                                 || "standardPourOunces"
        [renewalDate: "2025-12-31"]                              || "renewalDate"
        [membershipCost: -1]                                     || "membershipCost"
    }

    def "the same mug number at the same venue is a conflict"() {
        given:
        call(post("/api/mugs").content(json(mugInput())), ALICE).andExpect(status().isCreated())

        expect:
        call(post("/api/mugs").content(json(mugInput())), ALICE).andExpect(status().isConflict())
        call(post("/api/mugs").content(json(mugInput(venue: "Other Bar"))), ALICE).andExpect(status().isCreated())
        call(post("/api/mugs").content(json(mugInput())), BOB).andExpect(status().isCreated())
    }

    def "listing mugs shows only the caller's own"() {
        given:
        createMug(ALICE, [mugNumber: "1"])
        createMug(ALICE, [mugNumber: "2"])
        createMug(BOB, [mugNumber: "3"])

        expect:
        call(get("/api/mugs"), ALICE)
                .andExpect(status().isOk())
                .andExpect(jsonPath('$.length()').value(2))
                .andExpect(jsonPath('$[0].mugNumber').value("2"))
                .andExpect(jsonPath('$[1].mugNumber').value("1"))
    }

    def "another user's mug looks exactly like a missing one"() {
        given:
        long mugId = createMug(ALICE)

        expect:
        call(get("/api/mugs/$mugId"), BOB).andExpect(status().isNotFound())
        call(patch("/api/mugs/$mugId").content(json(venue: "Stolen")), BOB).andExpect(status().isNotFound())
        call(delete("/api/mugs/$mugId"), BOB).andExpect(status().isNotFound())
        call(get("/api/mugs/$mugId/fills"), BOB).andExpect(status().isNotFound())
        call(post("/api/mugs/$mugId/fills").content(json(fillInput())), BOB).andExpect(status().isNotFound())
        call(get("/api/mugs/999"), ALICE).andExpect(status().isNotFound())

        and: "Alice's mug is untouched"
        call(get("/api/mugs/$mugId"), ALICE)
                .andExpect(status().isOk())
                .andExpect(jsonPath('$.venue').value("Overmild Brewing"))
    }

    def "patching a mug changes only the fields sent and still checks the rules"() {
        given:
        long mugId = createMug(ALICE)

        expect:
        call(patch("/api/mugs/$mugId").content(json(mugNumber: "7", sizeOunces: 24)), ALICE)
                .andExpect(status().isOk())
                .andExpect(jsonPath('$.mugNumber').value("7"))
                .andExpect(jsonPath('$.sizeOunces').value(24.0d))
                .andExpect(jsonPath('$.venue').value("Overmild Brewing"))

        call(patch("/api/mugs/$mugId").content(json(standardPourOunces: 30)), ALICE)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath('$.errors[0].field').value("standardPourOunces"))
    }

    def "a non-numeric mug id is a bad request"() {
        expect:
        call(get("/api/mugs/abc"), ALICE).andExpect(status().isBadRequest())
        call(get("/api/mugs/0"), ALICE).andExpect(status().isBadRequest())
    }

    def "deleting a mug deletes its fills"() {
        given:
        long mugId = createMug(ALICE)
        createFill(ALICE, mugId)

        expect:
        call(delete("/api/mugs/$mugId"), ALICE).andExpect(status().isNoContent())
        call(get("/api/mugs/$mugId/fills"), ALICE).andExpect(status().isNotFound())
        jdbcTemplate.queryForObject("SELECT count(*) FROM fills", Long) == 0
    }

    // Fills

    def "logging a fill returns 201 and defaults the date to today in UTC"() {
        given:
        long mugId = createMug(ALICE)

        expect:
        call(post("/api/mugs/$mugId/fills").content(json(fillInput(note: "  Fresh keg "))), ALICE)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/mugs/$mugId/fills/1"))
                .andExpect(jsonPath('$.mugId').value(mugId))
                .andExpect(jsonPath('$.pour').value("FULL"))
                .andExpect(jsonPath('$.drinkName').value("Juicy Bits"))
                .andExpect(jsonPath('$.style').value("IPA"))
                .andExpect(jsonPath('$.price').value(6.00d))
                .andExpect(jsonPath('$.filledOn').value(LocalDate.now(ZoneOffset.UTC).toString()))
                .andExpect(jsonPath('$.note').value("Fresh keg"))
    }

    def "invalid fills are rejected"() {
        given:
        long mugId = createMug(ALICE)

        expect:
        call(post("/api/mugs/$mugId/fills").content(json(fillInput(changes))), ALICE)
                .andExpect(status().isBadRequest())

        where:
        changes << [
                [style: null],
                [style: "MEAD"],
                [pour: "PINT"],
                [drinkName: " "],
                [price: -1],
                [filledOn: LocalDate.now(ZoneOffset.UTC).plusDays(2).toString()],
        ]
    }

    def "a fill dated today in the furthest-ahead time zone is allowed, so local dates work everywhere"() {
        given:
        long mugId = createMug(ALICE)

        expect:
        call(post("/api/mugs/$mugId/fills").content(json(fillInput(filledOn: LocalDate.now(ZoneOffset.ofHours(14)).toString()))), ALICE)
                .andExpect(status().isCreated())
    }

    def "fills list newest first and can be filtered by date"() {
        given:
        long mugId = createMug(ALICE)
        createFill(ALICE, mugId, [filledOn: "2026-12-01", drinkName: "First"])
        createFill(ALICE, mugId, [filledOn: "2026-12-10", drinkName: "Second"])
        createFill(ALICE, mugId, [filledOn: "2026-12-18", drinkName: "Third"])

        expect:
        call(get("/api/mugs/$mugId/fills"), ALICE)
                .andExpect(jsonPath('$[*].drinkName').value(["Third", "Second", "First"]))
        call(get("/api/mugs/$mugId/fills").param("from", "2026-12-05").param("to", "2026-12-15"), ALICE)
                .andExpect(jsonPath('$[*].drinkName').value(["Second"]))
        call(get("/api/mugs/$mugId/fills").param("from", "2026-12-15").param("to", "2026-12-05"), ALICE)
                .andExpect(status().isBadRequest())
    }

    def "a fill can be corrected or deleted, but not through someone else's mug"() {
        given:
        long mugId = createMug(ALICE)
        long otherMugId = createMug(ALICE, [mugNumber: "99"])
        long fillId = createFill(ALICE, mugId)

        expect:
        call(patch("/api/mugs/$mugId/fills/$fillId").content(json(price: 5.5, pour: "HALF", note: "")), ALICE)
                .andExpect(status().isOk())
                .andExpect(jsonPath('$.price').value(5.5d))
                .andExpect(jsonPath('$.pour').value("HALF"))
                .andExpect(jsonPath('$.drinkName').value("Juicy Bits"))
                .andExpect(jsonPath('$.note').doesNotExist())

        call(patch("/api/mugs/$otherMugId/fills/$fillId").content(json(price: 1)), ALICE).andExpect(status().isNotFound())
        call(patch("/api/mugs/$mugId/fills/$fillId").content(json(price: 1)), BOB).andExpect(status().isNotFound())
        call(delete("/api/mugs/$mugId/fills/$fillId"), BOB).andExpect(status().isNotFound())

        call(delete("/api/mugs/$mugId/fills/$fillId"), ALICE).andExpect(status().isNoContent())
        call(delete("/api/mugs/$mugId/fills/$fillId"), ALICE).andExpect(status().isNotFound())
    }

    def "mug stats add up the fills and work out what is left to pay off"() {
        given: "a 20 oz mug against a 16 oz pour, costing 75.00"
        long mugId = createMug(ALICE)
        createFill(ALICE, mugId, [price: 6.00, filledOn: "2026-12-01"])
        createFill(ALICE, mugId, [price: 6.00, filledOn: "2026-12-18"])
        createFill(ALICE, mugId, [price: 3.50, pour: "HALF", filledOn: "2026-12-10"])

        expect: "saved = 15.50 x 4/16 = 3.875, rounded to 3.88"
        call(get("/api/mugs/$mugId"), ALICE)
                .andExpect(jsonPath('$.stats.fillCount').value(3))
                .andExpect(jsonPath('$.stats.fullPours').value(2))
                .andExpect(jsonPath('$.stats.halfPours').value(1))
                .andExpect(jsonPath('$.stats.totalSpent').value(15.50d))
                .andExpect(jsonPath('$.stats.extraOunces').value(10.0d))
                .andExpect(jsonPath('$.stats.saved').value(3.88d))
                .andExpect(jsonPath('$.stats.leftToPayoff').value(71.12d))
                .andExpect(jsonPath('$.stats.paidOff').value(false))
                .andExpect(jsonPath('$.stats.lastFilledOn').value("2026-12-18"))

        and: "the list shows the same stats"
        call(get("/api/mugs"), ALICE)
                .andExpect(jsonPath('$[0].stats.saved').value(3.88d))
    }

    // Helpers

    private ResultActions call(MockHttpServletRequestBuilder request, String userId) {
        mockMvc.perform(request
                .contentType(MediaType.APPLICATION_JSON)
                .with(jwt().jwt { it.subject(userId).claim("email", userId == ALICE ? "alice@example.com" : "bob@example.com") }))
    }

    private long createMug(String userId, Map changes = [:]) {
        def result = call(post("/api/mugs").content(json(mugInput(changes))), userId)
                .andExpect(status().isCreated())
                .andReturn()
        new JsonSlurper().parseText(result.response.contentAsString).id as long
    }

    private long createFill(String userId, long mugId, Map changes = [:]) {
        def result = call(post("/api/mugs/$mugId/fills").content(json(fillInput(changes))), userId)
                .andExpect(status().isCreated())
                .andReturn()
        new JsonSlurper().parseText(result.response.contentAsString).id as long
    }

    private static Map mugInput(Map changes = [:]) {
        [
                mugNumber     : "42",
                venue         : "Overmild Brewing",
                sizeOunces    : 20,
                membershipCost: 75.00,
                purchaseDate  : "2026-01-15",
                renewalDate   : "2027-01-15",
        ] + changes
    }

    private static Map fillInput(Map changes = [:]) {
        [
                pour     : "FULL",
                drinkName: "Juicy Bits",
                style    : "IPA",
                price    : 6.00,
        ] + changes
    }

    private static String json(Map body) {
        JsonOutput.toJson(body)
    }
}
