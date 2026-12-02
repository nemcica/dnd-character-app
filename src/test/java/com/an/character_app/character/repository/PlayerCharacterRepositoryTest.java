package com.an.character_app.character.repository;

import com.an.character_app.character.model.*;
import com.an.character_app.rules.model.*;
import com.an.character_app.rules.model.armor.ArmorCategory;
import com.an.character_app.rules.model.skill.ProficiencyLevel;
import com.an.character_app.rules.model.skill.Skill;
import com.an.character_app.rules.model.tool.Tool;
import com.an.character_app.rules.model.weapon.WeaponDef;
import com.an.character_app.rules.repository.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class PlayerCharacterRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16");

    @Autowired
    PlayerCharacterRepository playerCharacterRepository;

    @Autowired
    ClassDefRepository classDefRepository;

    @Autowired
    BackgroundDefRepository backgroundDefRepository;

    @Autowired
    SpeciesDefRepository speciesDefRepository;

    @Autowired
    ArmorDefRepository armorDefRepository;

    @Autowired
    WeaponDefRepository weaponDefRepository;

    @Autowired
    EntityManager entityManager;

    // every table that holds rows belonging to a character
    private static final List<String> CHILD_TABLES = List.of(
            "ability_score_modifier",
            "skill_proficiency_grant",
            "tool_proficiency_grant",
            "armor_training_grant",
            "carried_weapon"
    );

    @Test
    void characterAndEveryKindOfChildRowSurviveARoundTripThroughPostgres() {
        Long id = playerCharacterRepository.saveAndFlush(newTestCharacterWithEveryChildKind()).getId();
        entityManager.clear();   // force the reads below to hit the database, not the session cache

        PlayerCharacter loaded = playerCharacterRepository.findById(id).orElseThrow();

        // six different values, so a column mapped to the wrong ability would show
        assertThat(Arrays.stream(Ability.values()).map(loaded.getBaseAbilityScores()::getAbility))
                .containsExactly(15, 14, 13, 12, 10, 8);

        assertThat(loaded.getAbilityScoreModifiers())
                .extracting(AbilityScoreModifier::getAbility, AbilityScoreModifier::getAmount,
                        AbilityScoreModifier::getSource)
                .containsExactlyInAnyOrder(
                        tuple(Ability.STR, 2, "BACKGROUND:soldier"),
                        tuple(Ability.CON, 1, "BACKGROUND:soldier"));

        assertThat(loaded.getSkillProficiencyGrants())
                .extracting(SkillProficiencyGrant::getSkill, SkillProficiencyGrant::getProficiencyLevel)
                .containsExactlyInAnyOrder(
                        tuple(Skill.SLEIGHT_OF_HAND, ProficiencyLevel.PROFICIENT),
                        tuple(Skill.ACROBATICS, ProficiencyLevel.EXPERTISE));

        assertThat(loaded.getToolProficiencyGrants())
                .extracting(ToolProficiencyGrant::getTool, ToolProficiencyGrant::getSource)
                .containsExactlyInAnyOrder(
                        tuple(Tool.THIEVES_TOOLS, "CLASS:rogue"),
                        tuple(Tool.THIEVES_TOOLS, "BACKGROUND:criminal"),
                        tuple(Tool.CALLIGRAPHERS_SUPPLIES, "BACKGROUND:acolyte"));

        assertThat(loaded.getArmorTrainingGrants())
                .extracting(ArmorTrainingGrant::getArmorCategory, ArmorTrainingGrant::getSource)
                .containsExactlyInAnyOrder(
                        tuple(ArmorCategory.LIGHT, "CLASS:rogue"),
                        tuple(ArmorCategory.SHIELD, "FEAT:test"));

        assertThat(loaded.getCarriedWeapons())
                .extracting(cw -> cw.getWeapon().getId())
                .containsExactlyInAnyOrder("longsword", "dagger", "dagger");
    }

    @Test
    void deletingACharacterRemovesAllItsChildRowsButNeverCatalogData() {
        Long id = playerCharacterRepository.saveAndFlush(newTestCharacterWithEveryChildKind()).getId();
        entityManager.clear();

        playerCharacterRepository.deleteById(id);
        playerCharacterRepository.flush();
        entityManager.clear();

        for (String table : CHILD_TABLES) {
            assertThat(countRows(table, id)).as(table).isZero();
        }
        assertThat(weaponDefRepository.findById("longsword")).isPresent();
        assertThat(weaponDefRepository.findById("dagger")).isPresent();
    }

    // Helpers

    // one row of every kind of child, including the cases the design allows:
    // the same tool from two sources, and the same weapon carried twice
    private PlayerCharacter newTestCharacterWithEveryChildKind() {
        PlayerCharacter c = newTestCharacter();
        WeaponDef dagger = weaponDefRepository.findById("dagger").orElseThrow();

        c.addAbilityScoreModifier(Ability.STR, 2, "BACKGROUND:soldier");
        c.addAbilityScoreModifier(Ability.CON, 1, "BACKGROUND:soldier");

        c.addSkillProficiencyGrant(Skill.SLEIGHT_OF_HAND, ProficiencyLevel.PROFICIENT, "CLASS:rogue");
        c.addSkillProficiencyGrant(Skill.ACROBATICS, ProficiencyLevel.EXPERTISE, "CLASS:rogue");

        c.addToolProficiencyGrant(Tool.THIEVES_TOOLS, "CLASS:rogue");
        c.addToolProficiencyGrant(Tool.THIEVES_TOOLS, "BACKGROUND:criminal");
        c.addToolProficiencyGrant(Tool.CALLIGRAPHERS_SUPPLIES, "BACKGROUND:acolyte");

        c.addArmorTrainingGrant(ArmorCategory.LIGHT, "CLASS:rogue");
        c.addArmorTrainingGrant(ArmorCategory.SHIELD, "FEAT:test");

        c.addCarriedWeapon(weaponDefRepository.findById("longsword").orElseThrow());
        c.addCarriedWeapon(dagger);
        c.addCarriedWeapon(dagger);
        return c;
    }

    private PlayerCharacter newTestCharacter() {
        PlayerCharacter playerCharacter = new PlayerCharacter();
        playerCharacter.setName("Test fighter");
        playerCharacter.setLevel(1);
        playerCharacter.setBaseAbilityScores(new AbilityScores(15, 14, 13, 12, 10, 8));
        playerCharacter.setCharacterClass(classDefRepository.findById("fighter").orElseThrow());
        playerCharacter.setSpecies(speciesDefRepository.findById("human").orElseThrow());
        playerCharacter.setBackground(backgroundDefRepository.findById("soldier").orElseThrow());
        playerCharacter.setArmor(armorDefRepository.findById("chain-mail").orElseThrow());
        return playerCharacter;
    }

    private long countRows(String table, Long characterId) {
        Number count = (Number) entityManager
                .createNativeQuery("select count(*) from " + table + " where player_character_id = :id")
                .setParameter("id", characterId)
                .getSingleResult();
        return count.longValue();
    }
}