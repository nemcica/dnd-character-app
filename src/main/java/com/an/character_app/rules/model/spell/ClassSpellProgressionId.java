package com.an.character_app.rules.model.spell;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;

@Embeddable
public record ClassSpellProgressionId(

        @Column(name = "class_id")
        String classId,

        @Column(name = "class_level")
        int classLevel
) implements Serializable {
}
