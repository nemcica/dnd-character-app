package com.an.character_app.rules.repository;

import com.an.character_app.rules.model.species.SpeciesDef;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpeciesDefRepository extends JpaRepository<SpeciesDef, String> {
}
