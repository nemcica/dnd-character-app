package com.an.character_app.character.dto;

import com.an.character_app.rules.model.DamageType;
import com.an.character_app.rules.model.weapon.WeaponMastery;
import com.an.character_app.rules.model.weapon.WeaponProperty;

import java.util.Set;

public record CarriedWeaponResponse(
        Long id,
        String name,
        int hitModifier,
        String damage,
        int damageModifier,
        DamageType damageType,
        String range,
        String versatileDamage,
        Set<WeaponProperty> properties,
        WeaponMastery mastery,
        String masteryDescription
) {
}
