package com.an.character_app.rules.repository;

import com.an.character_app.rules.model.weapon.WeaponDef;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WeaponDefRepository extends JpaRepository<WeaponDef, String> {
}
