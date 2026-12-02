package com.an.character_app.calc;

import com.an.character_app.rules.model.weapon.WeaponCategory;
import com.an.character_app.rules.model.weapon.WeaponProperty;

public record WeaponTrainingRuleFacts(
        WeaponCategory category,
        WeaponProperty requiredProperty
) {
}
