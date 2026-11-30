package com.an.character_app.calc;

import com.an.character_app.rules.model.WeaponCategory;
import com.an.character_app.rules.model.WeaponProperty;

public record WeaponTrainingRuleFacts(
        WeaponCategory category,
        WeaponProperty requiredProperty
) {
}
