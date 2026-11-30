package com.an.character_app.rules.dto;

import com.an.character_app.rules.model.WeaponCategory;
import com.an.character_app.rules.model.WeaponProperty;

public record WeaponTrainingResponse(
        WeaponCategory category,
        WeaponProperty requiredProperty
) {
}
