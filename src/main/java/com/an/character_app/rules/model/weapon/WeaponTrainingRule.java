package com.an.character_app.rules.model.weapon;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@NoArgsConstructor
@EqualsAndHashCode
public class WeaponTrainingRule {

    @Enumerated(EnumType.STRING)
    @Column(name = "category")
    private WeaponCategory category;

    @Enumerated(EnumType.STRING)
    @Column(name = "required_property")
    private WeaponProperty requiredProperty;
}
