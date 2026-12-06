package com.an.character_app.rules.mapper;

import com.an.character_app.rules.dto.*;
import com.an.character_app.rules.model.*;
import com.an.character_app.rules.model.armor.ArmorDef;
import com.an.character_app.rules.model.species.SpeciesDef;
import com.an.character_app.rules.model.spell.SpellDef;
import com.an.character_app.rules.model.weapon.WeaponDef;
import com.an.character_app.rules.model.weapon.WeaponTrainingRule;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface RulesMapper {
    @Mapping(target = "spellSlotTable", expression = "java(com.an.character_app.rules.model.spell.SpellSlotTables.getSpellSlotTable(classDef.getSpellCasterType()))")
    ClassResponse toResponse(ClassDef classDef);
    ClassSummary toSummary(ClassDef classDef);

    SpeciesResponse toResponse(SpeciesDef speciesDef);
    SpeciesSummary toSummary(SpeciesDef speciesDef);

    BackgroundResponse toResponse(BackgroundDef backgroundDef);
    BackgroundSummary toSummary(BackgroundDef backgroundDef);

    ArmorResponse toResponse(ArmorDef armorDef);

    @Mapping(target = "masteryDescription", source = "weaponMastery.description")
    WeaponResponse toResponse(WeaponDef weaponDef);

    WeaponTrainingResponse toResponse(WeaponTrainingRule weaponTrainingRule);

    SpellResponse toResponse(SpellDef spellDef);
    SpellSummary toSummary(SpellDef spellDef);
}
