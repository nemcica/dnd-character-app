package com.an.character_app.rules.model.spell;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

@Entity
@Table(name = "class_spell_progression")
@Getter
@NoArgsConstructor
@Immutable
public class ClassSpellProgression {

    @EmbeddedId
    private ClassSpellProgressionId id;

    private int cantripCount;

    private int spellCount;
}
