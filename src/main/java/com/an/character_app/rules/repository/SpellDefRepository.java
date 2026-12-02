package com.an.character_app.rules.repository;

import com.an.character_app.rules.model.spell.SpellDef;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface SpellDefRepository extends JpaRepository<SpellDef, String>, JpaSpecificationExecutor<SpellDef> {
}
