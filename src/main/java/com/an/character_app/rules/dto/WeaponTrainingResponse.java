package com.an.character_app.rules.dto;

import com.an.character_app.rules.model.weapon.WeaponCategory;
import com.an.character_app.rules.model.weapon.WeaponProperty;

public record WeaponTrainingResponse(
        WeaponCategory category,
        WeaponProperty requiredProperty
) {
}
