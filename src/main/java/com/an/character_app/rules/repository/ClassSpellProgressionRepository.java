package com.an.character_app.rules.repository;

import com.an.character_app.rules.model.spell.ClassSpellProgression;
import com.an.character_app.rules.model.spell.ClassSpellProgressionId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClassSpellProgressionRepository extends JpaRepository<ClassSpellProgression, ClassSpellProgressionId> {
}
