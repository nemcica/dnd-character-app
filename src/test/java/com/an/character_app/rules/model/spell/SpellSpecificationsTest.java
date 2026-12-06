package com.an.character_app.rules.model.spell;

import com.an.character_app.rules.dto.SpellSearchRequest;
import com.an.character_app.rules.repository.SpellDefRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A specification is only a query, so it can only be tested against a real database.
 * The test inserts its own spells (source TEST and TEST2) and restricts every search to them,
 * so the result does not depend on whatever the migrations seeded.
 */
@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class SpellSpecificationsTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16");

    @Autowired
    SpellDefRepository spellDefRepository;
    @Autowired
    JdbcTemplate jdbcTemplate;

    private static final Specification<SpellDef> ONLY_TEST_ROWS =
            (root, query, cb) -> cb.like(root.get("source"), "TEST%");

    private static final String FIRE_BOLT = "test-fire-bolt";         // level 0, evocation, wizard
    private static final String SACRED_FLAME = "test-sacred-flame";   // level 0, evocation, cleric
    private static final String DETECT_MAGIC = "test-detect-magic";   // level 1, divination, wizard and cleric
    private static final String CURE_WOUNDS = "test-cure-wounds";     // level 1, abjuration, cleric
    private static final String COUNTERSPELL = "test-counterspell";   // level 3, abjuration, wizard
    private static final String FIREBALL = "test-fireball";           // level 3, evocation, wizard, source TEST2

    private static final List<String> ALL =
            List.of(FIRE_BOLT, SACRED_FLAME, DETECT_MAGIC, CURE_WOUNDS, COUNTERSPELL, FIREBALL);

    @BeforeEach
    void insertTestSpells() {
        insertSpell(FIRE_BOLT, "Fire Bolt", 0, "EVOCATION", "Action", "120 feet",
                "A mote of fire is hurled at a target", "TEST", "wizard");
        insertSpell(SACRED_FLAME, "Sacred Flame", 0, "EVOCATION", "Action", "60 feet",
                "Radiance descends on a creature", "TEST", "cleric");
        insertSpell(DETECT_MAGIC, "Detect Magic", 1, "DIVINATION", "Action", "Self",
                "You sense magic nearby", "TEST", "wizard", "cleric");
        insertSpell(CURE_WOUNDS, "Cure Wounds", 1, "ABJURATION", "Action", "Touch",
                "A creature regains Hit Points", "TEST", "cleric");
        insertSpell(COUNTERSPELL, "Counterspell", 3, "ABJURATION",
                "Reaction, which you take when you see a creature casting a spell", "60 feet",
                "You interrupt a spell being cast", "TEST", "wizard");
        insertSpell(FIREBALL, "Fireball", 3, "EVOCATION", "Action", "150 feet",
                "A bright explosion of flame", "TEST2", "wizard");
    }

    // ------------------------------------------------------------------
    // The filters
    // ------------------------------------------------------------------

    static Stream<Arguments> filterCases() {
        return Stream.of(
                Arguments.of("no request at all", null, ALL),
                Arguments.of("an empty request", new SpellSearchRequest(null, null, null, null, null, null, null, null), ALL),
                Arguments.of("a blank text query is ignored", queryOf("   "), ALL),

                Arguments.of("text in the name, in any case", queryOf("COUNTER"), List.of(COUNTERSPELL)),
                Arguments.of("text only in the description", queryOf("radiance"), List.of(SACRED_FLAME)),

                Arguments.of("a minimum level", levels(1, null), List.of(DETECT_MAGIC, CURE_WOUNDS, COUNTERSPELL, FIREBALL)),
                Arguments.of("a maximum level", levels(null, 0), List.of(FIRE_BOLT, SACRED_FLAME)),
                Arguments.of("both level bounds are inclusive", levels(1, 1), List.of(DETECT_MAGIC, CURE_WOUNDS)),
                Arguments.of("a minimum above the maximum matches nothing", levels(3, 1), List.of()),

                Arguments.of("one school", schools(SpellSchool.EVOCATION), List.of(FIRE_BOLT, SACRED_FLAME, FIREBALL)),
                Arguments.of("several schools mean any of them",
                        schools(SpellSchool.ABJURATION, SpellSchool.DIVINATION),
                        List.of(CURE_WOUNDS, COUNTERSPELL, DETECT_MAGIC)),

                Arguments.of("casting time, in any case", castingTime("REACTION"), List.of(COUNTERSPELL)),
                Arguments.of("range", range("touch"), List.of(CURE_WOUNDS)),

                Arguments.of("one class", classes("cleric"), List.of(SACRED_FLAME, DETECT_MAGIC, CURE_WOUNDS)),
                // Detect Magic belongs to both classes: it must appear once, and be counted once
                Arguments.of("several classes mean any of them, without duplicates", classes("wizard", "cleric"), ALL),

                Arguments.of("source", source("TEST2"), List.of(FIREBALL)),

                Arguments.of("filters combine with AND",
                        new SpellSearchRequest(null, null, 0, Set.of(SpellSchool.EVOCATION), null, null, Set.of("cleric"), null),
                        List.of(SACRED_FLAME))
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("filterCases")
    void filtersReturnExactlyTheMatchingSpells(String description, SpellSearchRequest request,
                                               List<String> expectedIds) {
        Page<SpellDef> page = spellDefRepository.findAll(
                ONLY_TEST_ROWS.and(SpellSpecifications.withFilters(request)), PageRequest.of(0, 50));

        assertThat(page.getContent()).extracting(SpellDef::getId)
                .containsExactlyInAnyOrderElementsOf(expectedIds);
        assertThat(page.getTotalElements()).isEqualTo(expectedIds.size());   // the count query must not double count either
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static SpellSearchRequest queryOf(String query) {
        return new SpellSearchRequest(query, null, null, null, null, null, null, null);
    }

    private static SpellSearchRequest levels(Integer min, Integer max) {
        return new SpellSearchRequest(null, min, max, null, null, null, null, null);
    }

    private static SpellSearchRequest schools(SpellSchool... schools) {
        return new SpellSearchRequest(null, null, null, Set.of(schools), null, null, null, null);
    }

    private static SpellSearchRequest castingTime(String castingTime) {
        return new SpellSearchRequest(null, null, null, null, castingTime, null, null, null);
    }

    private static SpellSearchRequest range(String range) {
        return new SpellSearchRequest(null, null, null, null, null, range, null, null);
    }

    private static SpellSearchRequest classes(String... classIds) {
        return new SpellSearchRequest(null, null, null, null, null, null, Set.of(classIds), null);
    }

    private static SpellSearchRequest source(String source) {
        return new SpellSearchRequest(null, null, null, null, null, null, null, source);
    }

    // plain SQL, because SpellDef is read-only and has no constructor or setters
    private void insertSpell(String id, String name, int level, String school, String castingTime,
                             String range, String description, String source, String... classIds) {
        jdbcTemplate.update("""
                        insert into spell_def (id, name, spell_level, spell_school, casting_time, spell_range,
                                               components, duration, description, source)
                        values (?, ?, ?, ?, ?, ?, 'V, S', 'Instantaneous', ?, ?)
                        """,
                id, name, level, school, castingTime, range, description, source);
        for (String classId : classIds) {
            jdbcTemplate.update("insert into spell_def_classes (spell_def_id, class_def_id) values (?, ?)", id, classId);
        }
    }
}