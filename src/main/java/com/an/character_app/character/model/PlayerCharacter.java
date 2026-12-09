package com.an.character_app.character.model;

import com.an.character_app.rules.model.*;
import com.an.character_app.rules.model.armor.ArmorCategory;
import com.an.character_app.rules.model.armor.ArmorDef;
import com.an.character_app.rules.model.skill.ProficiencyLevel;
import com.an.character_app.rules.model.skill.Skill;
import com.an.character_app.rules.model.species.SpeciesDef;
import com.an.character_app.rules.model.spell.SpellDef;
import com.an.character_app.rules.model.tool.Tool;
import com.an.character_app.rules.model.weapon.WeaponDef;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "player_character")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class PlayerCharacter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    private int level;

    @Embedded
    private AbilityScores baseAbilityScores;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "class_id")
    private ClassDef characterClass;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private SpeciesDef species;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private BackgroundDef background;

    @ManyToOne(fetch = FetchType.LAZY)
    private ArmorDef armor;

    @ManyToOne(fetch = FetchType.LAZY)
    private ArmorDef shield;

    @OneToMany(mappedBy = "playerCharacter", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AbilityScoreModifier> abilityScoreModifiers = new ArrayList<>();

    @OneToMany(mappedBy = "playerCharacter", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SkillProficiencyGrant> skillProficiencyGrants = new ArrayList<>();

    @OneToMany(mappedBy = "playerCharacter", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ToolProficiencyGrant> toolProficiencyGrants = new ArrayList<>();

    @OneToMany(mappedBy = "playerCharacter", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ArmorTrainingGrant> armorTrainingGrants = new ArrayList<>();

    @OneToMany(mappedBy = "playerCharacter", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CarriedWeapon> carriedWeapons = new ArrayList<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "character_prepared_spells_and_cantrips",
            joinColumns = @JoinColumn(name = "player_character_id"),
            inverseJoinColumns = @JoinColumn(name = "spell_def_id"))
    private Set<SpellDef> preparedSpellsAndCantrips = new HashSet<>();

    public void addAbilityScoreModifier(Ability ability, int amount, String source) {
        abilityScoreModifiers.add(new AbilityScoreModifier(this, ability, amount, source));
    }

    public void addSkillProficiencyGrant(Skill skill, ProficiencyLevel proficiencyLevel, String source) {
        skillProficiencyGrants.add(new SkillProficiencyGrant(this, skill, proficiencyLevel, source));
    }

    public void addToolProficiencyGrant(Tool tool, String source) {
        toolProficiencyGrants.add(new ToolProficiencyGrant(this, tool, source));
    }

    public void addArmorTrainingGrant(ArmorCategory armorCategory, String source) {
        armorTrainingGrants.add(new ArmorTrainingGrant(this, armorCategory, source));
    }

    public void addCarriedWeapon(WeaponDef weapon) {
        carriedWeapons.add(new CarriedWeapon(this, weapon));
    }

    public void addPreparedSpellOrCantrip(SpellDef spell) {
        preparedSpellsAndCantrips.add(spell);
    }
}