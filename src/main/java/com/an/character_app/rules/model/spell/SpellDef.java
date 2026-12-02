package com.an.character_app.rules.model.spell;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Set;

@Entity
@Table(name = "spell_def")
@Getter
@NoArgsConstructor
public class SpellDef {

    @Id
    private String id;

    private String name;

    private int spellLevel;

    @Enumerated(EnumType.STRING)
    private SpellSchool spellSchool;

    private String castingTime;

    private String spellRange;

    private String components;

    private String duration;

    private String description;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "spell_def_classes", joinColumns = @JoinColumn(name = "spell_def_id"))
    @Column(name = "class_def_id")
    private Set<String> classes;

    private String source;
}
