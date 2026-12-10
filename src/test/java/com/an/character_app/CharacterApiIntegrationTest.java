package com.an.character_app;

import com.an.character_app.character.repository.PlayerCharacterRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.ObjectMapper;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "app.demo-data.enabled=false")
@AutoConfigureMockMvc
@Testcontainers
public class CharacterApiIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16");

    @Autowired
    MockMvc mockMvc;
    @Autowired
    ObjectMapper objectMapper;
    @Autowired
    PlayerCharacterRepository playerCharacterRepository;
    @Autowired
    JdbcTemplate jdbcTemplate;

    @AfterEach
    void cleanUp() {
        playerCharacterRepository.deleteAll();
    }

    // Creating and reading characters

    @Test
    void fighterSheetIsCalculatedFromTheSeededRules() throws Exception {
        // level 5: proficiency +3. STR 15 + 2 = 17 (+3), DEX 14 (+2), CON 13 + 1 = 14 (+2).
        // HP: 10 + 2, then 4 levels of (5 + 1 + 2) = 44. AC: chain mail 16 (heavy ignores DEX) + shield 2.
        sheetOf(fighter())
                .andExpect(jsonPath("$.name").value("Tom"))
                .andExpect(jsonPath("$.className").value("Fighter"))
                .andExpect(jsonPath("$.backgroundName").value("Soldier"))
                .andExpect(jsonPath("$.calculatedStats.proficiencyBonus").value(3))
                .andExpect(jsonPath("$.calculatedStats.abilities.STR.total").value(17))
                .andExpect(jsonPath("$.calculatedStats.abilities.STR.modifier").value(3))
                .andExpect(jsonPath("$.calculatedStats.abilities.CON.total").value(14))
                .andExpect(jsonPath("$.calculatedStats.maxHp").value(44))
                .andExpect(jsonPath("$.calculatedStats.armorClass").value(18))
                .andExpect(jsonPath("$.calculatedStats.skills.ATHLETICS").value(6))     // from the Soldier
                .andExpect(jsonPath("$.calculatedStats.skills.PERCEPTION").value(3))     // a class pick
                .andExpect(jsonPath("$.calculatedStats.skills.STEALTH").value(2))        // not proficient
                .andExpect(jsonPath("$.calculatedStats.savingThrows.STR").value(6))
                .andExpect(jsonPath("$.calculatedStats.savingThrows.CON").value(5))
                .andExpect(jsonPath("$.calculatedStats.savingThrows.DEX").value(2))
                // trained in everything, so chain mail costs nothing but stealth
                .andExpect(jsonPath("$.armorTraining", containsInAnyOrder("LIGHT", "MEDIUM", "HEAVY", "SHIELD")))
                .andExpect(jsonPath("$.calculatedStats.armorWarnings", containsInAnyOrder("STEALTH_DISADVANTAGE")))
                .andExpect(jsonPath("$.toolProficiencies", containsInAnyOrder("DICE")))
                .andExpect(jsonPath("$.carriedWeapons").isEmpty());
    }

    @Test
    void wizardInPlateWithAShieldIsAcceptedButPenalized() throws Exception {
        Map<String, Object> wizard = wizard();
        wizard.put("armorId", "plate");
        wizard.put("shieldId", "shield");

        sheetOf(wizard)
                .andExpect(jsonPath("$.armorTraining").isEmpty())
                .andExpect(jsonPath("$.toolProficiencies", containsInAnyOrder("CALLIGRAPHERS_SUPPLIES")))
                // plate 18 and nothing else: DEX is ignored and the untrained shield adds no bonus
                .andExpect(jsonPath("$.calculatedStats.armorClass").value(18))
                .andExpect(jsonPath("$.calculatedStats.armorWarnings",
                        containsInAnyOrder("UNTRAINED_ARMOR", "UNTRAINED_SHIELD",
                                "STR_REQUIREMENT", "STEALTH_DISADVANTAGE")));
    }

    @Test
    void rogueWithCriminalBackgroundGetsToolsWeaponTrainingAndWeaponModifiers() throws Exception {
        Map<String, Object> rogue = rogue();
        rogue.put("carriedWeaponIds", List.of("longsword", "dagger", "dagger"));

        // level 3: proficiency +2. STR 10 (+0), DEX 15 + 2 = 17 (+3).
        sheetOf(rogue)
                // Thieves' Tools come from both the class and the background, and are listed once
                .andExpect(jsonPath("$.toolProficiencies", containsInAnyOrder("THIEVES_TOOLS")))
                .andExpect(jsonPath("$.weaponTraining.length()").value(3))
                .andExpect(jsonPath("$.weaponTraining[0].category").value("SIMPLE"))
                .andExpect(jsonPath("$.weaponTraining[1].category").value("MARTIAL"))
                .andExpect(jsonPath("$.weaponTraining[1].requiredProperty").value("FINESSE"))
                .andExpect(jsonPath("$.weaponTraining[2].requiredProperty").value("LIGHT"))
                .andExpect(jsonPath("$.carriedWeapons.length()").value(3))
                // dagger: simple, Finesse, so DEX +3 plus proficiency +2
                .andExpect(jsonPath("$.carriedWeapons[0].name").value("Dagger"))
                .andExpect(jsonPath("$.carriedWeapons[0].hitModifier").value(5))
                .andExpect(jsonPath("$.carriedWeapons[0].damageModifier").value(3))
                .andExpect(jsonPath("$.carriedWeapons[1].name").value("Dagger"))
                // longsword: martial with neither Finesse nor Light, so STR +0 and no proficiency
                .andExpect(jsonPath("$.carriedWeapons[2].name").value("Longsword"))
                .andExpect(jsonPath("$.carriedWeapons[2].hitModifier").value(0))
                .andExpect(jsonPath("$.carriedWeapons[2].damageModifier").value(0));

        // the same tool from two sources is two rows
        Integer rows = jdbcTemplate.queryForObject(
                "select count(*) from tool_proficiency_grant where tool = 'THIEVES_TOOLS'", Integer.class);
        assertThat(rows).isEqualTo(2);
    }

    @Test
    void clericSheetShowsPreparedSpellsAndSpellcastingNumbers() throws Exception {
        Map<String, Object> cleric = cleric();
        cleric.put("cantrips", List.of("toll-the-dead", "thaumaturgy"));                         // scrambled on purpose
        cleric.put("spells", List.of("revivify", "bless", "spiritual-weapon", "healing-word"));

        // level 5: proficiency +3. WIS 15 + 2 = 17 (+3). Save DC 8 + 3 + 3 = 14, attack bonus 3 + 3 = 6.
        sheetOf(cleric)
                .andExpect(jsonPath("$.calculatedStats.spellCastingModifiers.spellSaveDc").value(14))
                .andExpect(jsonPath("$.calculatedStats.spellCastingModifiers.spellAttackBonus").value(6))
                // cantrips by name, spells by level and then name
                .andExpect(jsonPath("$.preparedCantrips[*].name", contains("Thaumaturgy", "Toll the Dead")))
                .andExpect(jsonPath("$.preparedSpells[*].name",
                        contains("Bless", "Healing Word", "Spiritual Weapon", "Revivify")))
                // the sheet carries the whole spell, so nobody has to look it up
                .andExpect(jsonPath("$.preparedSpells[3].id").value("revivify"))
                .andExpect(jsonPath("$.preparedSpells[3].spellLevel").value(3))
                .andExpect(jsonPath("$.preparedSpells[3].spellSchool").value("NECROMANCY"))
                .andExpect(jsonPath("$.preparedSpells[3].castingTime").value("Action"))
                .andExpect(jsonPath("$.preparedSpells[3].description").isNotEmpty());
    }

    @Test
    void wizardSpellcastingUsesIntelligence() throws Exception {
        Map<String, Object> wizard = wizard();
        wizard.put("cantrips", List.of("mage-hand", "toll-the-dead"));
        wizard.put("spells", List.of("shield", "hold-person", "misty-step"));

        // level 3: proficiency +2. INT 15 + 2 = 17 (+3), WIS only +1.
        // Save DC 8 + 2 + 3 = 13 and attack bonus 2 + 3 = 5; using WIS by mistake would give 11 and 3.
        sheetOf(wizard)
                .andExpect(jsonPath("$.calculatedStats.spellCastingModifiers.spellSaveDc").value(13))
                .andExpect(jsonPath("$.calculatedStats.spellCastingModifiers.spellAttackBonus").value(5))
                .andExpect(jsonPath("$.preparedCantrips[*].name", contains("Mage Hand", "Toll the Dead")))
                .andExpect(jsonPath("$.preparedSpells[*].name", contains("Shield", "Hold Person", "Misty Step")));
    }

    // Rejections that depend on the seeded data

    static Stream<Arguments> rejectedRequests() {
        return Stream.of(
                Arguments.of("a Soldier who picks no gaming set",
                        (Consumer<Map<String, Object>>) c -> c.remove("backgroundTool"),
                        "requires you to select"),
                Arguments.of("a class skill the Soldier already grants",
                        (Consumer<Map<String, Object>>) c -> c.put("classSkills", List.of("ATHLETICS", "PERCEPTION")),
                        "already provided by background")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("rejectedRequests")
    void requestsThatBreakTheSeededRulesAreRejectedAndSaveNothing(
            String description, Consumer<Map<String, Object>> mutation, String fragment) throws Exception {
        Map<String, Object> character = fighter();
        mutation.accept(character);

        mockMvc.perform(post("/characters")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(character)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString(fragment)));

        assertThat(playerCharacterRepository.count()).isZero();
    }

    static Stream<Arguments> rejectedSpellSelections() {
        return Stream.of(
                // Shield is on the Wizard list only
                Arguments.of("a spell from another class's list",
                        (Supplier<Map<String, Object>>) () -> withSpells(cleric(), List.of("shield")),
                        "not available for this class"),
                // Fly is level 3, and a level 3 full caster has slots up to level 2
                Arguments.of("a spell above the highest slot level",
                        (Supplier<Map<String, Object>>) () -> withSpells(wizard(), List.of("fly")),
                        "required level spell slot")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("rejectedSpellSelections")
    void spellSelectionsThatBreakTheSeededRulesAreRejectedAndSaveNothing(
            String description, Supplier<Map<String, Object>> character, String fragment) throws Exception {
        mockMvc.perform(post("/characters")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(character.get())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString(fragment)));

        assertThat(playerCharacterRepository.count()).isZero();
    }

    // Listing, deleting and sorting

    @Test
    void listIsPaginatedAndDeleteRemovesTheCharacter() throws Exception {
        create(fighter());
        create(fighter());

        mockMvc.perform(get("/characters?size=1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.page.totalElements").value(2))
                .andExpect(jsonPath("$.page.totalPages").value(2));

        Long id = playerCharacterRepository.findAll().getFirst().getId();
        mockMvc.perform(delete("/characters/" + id)).andExpect(status().isNoContent());
        mockMvc.perform(get("/characters/" + id)).andExpect(status().isNotFound());
        assertThat(playerCharacterRepository.count()).isEqualTo(1);
    }

    @Test
    void sortingByAnUnknownPropertyReturns400() throws Exception {
        mockMvc.perform(get("/characters?sort=banana"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("banana")));
    }

    // Helpers

    // creates the character, then fetches it in a second request, so the sheet is read back from the database
    private ResultActions sheetOf(Map<String, Object> character) throws Exception {
        String location = create(character).getResponse().getHeader("Location");
        return mockMvc.perform(get(location)).andExpect(status().isOk());
    }

    private MvcResult create(Map<String, Object> character) throws Exception {
        return mockMvc.perform(post("/characters")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(character)))
                .andExpect(status().isCreated())
                .andReturn();
    }

    // Request bodies. Built as maps, so a test changes one field without
    // matching text. Each is valid against the seeded rules.

    private static Map<String, Object> fighter() {
        Map<String, Object> c = new LinkedHashMap<>();
        c.put("name", "Tom");
        c.put("level", 5);
        c.put("baseAbilityScores", Map.of("strength", 15, "dexterity", 14, "constitution", 13,
                "intelligence", 12, "wisdom", 10, "charisma", 8));
        c.put("classId", "fighter");
        c.put("speciesId", "human");
        c.put("backgroundId", "soldier");
        c.put("backgroundAbilityBonuses", Map.of("STR", 2, "CON", 1));
        c.put("armorId", "chain-mail");
        c.put("shieldId", "shield");
        c.put("classSkills", List.of("ANIMAL_HANDLING", "PERCEPTION"));
        c.put("backgroundTool", "DICE");
        c.put("cantrips", Set.of());
        c.put("spells", Set.of());
        return c;
    }

    private static Map<String, Object> wizard() {
        Map<String, Object> c = new LinkedHashMap<>();
        c.put("name", "Merlin");
        c.put("level", 3);
        c.put("baseAbilityScores", Map.of("strength", 8, "dexterity", 14, "constitution", 13,
                "intelligence", 15, "wisdom", 12, "charisma", 10));
        c.put("classId", "wizard");
        c.put("speciesId", "elf");
        c.put("backgroundId", "acolyte");
        c.put("backgroundAbilityBonuses", Map.of("INT", 2, "WIS", 1));
        c.put("classSkills", List.of("ARCANA", "HISTORY"));
        c.put("cantrips", Set.of("mage-hand", "toll-the-dead"));
        c.put("spells", Set.of("shield", "hold-person"));
        return c;
    }

    private static Map<String, Object> rogue() {
        Map<String, Object> c = new LinkedHashMap<>();
        c.put("name", "Sly");
        c.put("level", 3);
        c.put("baseAbilityScores", Map.of("strength", 10, "dexterity", 15, "constitution", 14,
                "intelligence", 12, "wisdom", 10, "charisma", 8));
        c.put("classId", "rogue");
        c.put("speciesId", "human");
        c.put("backgroundId", "criminal");
        c.put("backgroundAbilityBonuses", Map.of("DEX", 2, "CON", 1));
        c.put("classSkills", List.of("ACROBATICS", "ATHLETICS", "DECEPTION", "INSIGHT"));
        c.put("cantrips", Set.of());
        c.put("spells", Set.of());
        return c;
    }

    private static Map<String, Object> withSpells(Map<String, Object> character, List<String> spells) {
        character.put("spells", spells);
        return character;
    }

    private static Map<String, Object> cleric() {
        Map<String, Object> c = new LinkedHashMap<>();
        c.put("name", "Clara");
        c.put("level", 5);
        c.put("baseAbilityScores", Map.of("strength", 10, "dexterity", 12, "constitution", 14,
                "intelligence", 8, "wisdom", 15, "charisma", 13));
        c.put("classId", "cleric");
        c.put("speciesId", "human");
        c.put("backgroundId", "acolyte");
        c.put("backgroundAbilityBonuses", Map.of("WIS", 2, "CHA", 1));
        c.put("classSkills", List.of("HISTORY", "MEDICINE"));   // the Acolyte already grants Insight and Religion
        return c;
    }
}