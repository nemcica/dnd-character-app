create table class_spell_progression(
    class_id varchar(50) not null references class_def(id),
    class_level int not null,
    cantrip_count int not null default(0),
    spell_count int not null,
    constraint chk_class_level check (class_level between 1 and 20),
    primary key(class_id, class_level)
);

create index idx_class_spell_progression_class_id on class_spell_progression(class_id);

insert into class_spell_progression (class_id, class_level, cantrip_count, spell_count) values
-- Cleric (2024 PHB)
('cleric', 1, 3, 4),
('cleric', 2, 3, 5),
('cleric', 3, 3, 6),
('cleric', 4, 4, 7),
('cleric', 5, 4, 9),
('cleric', 6, 4, 10),
('cleric', 7, 4, 11),
('cleric', 8, 4, 12),
('cleric', 9, 4, 14),
('cleric', 10, 5, 15),
('cleric', 11, 5, 16),
('cleric', 12, 5, 16),
('cleric', 13, 5, 17),
('cleric', 14, 5, 17),
('cleric', 15, 5, 18),
('cleric', 16, 5, 18),
('cleric', 17, 5, 19),
('cleric', 18, 5, 20),
('cleric', 19, 5, 21),
('cleric', 20, 5, 22),

-- Wizard (2024 PHB)
('wizard', 1, 3, 4),
('wizard', 2, 3, 5),
('wizard', 3, 3, 6),
('wizard', 4, 4, 7),
('wizard', 5, 4, 9),
('wizard', 6, 4, 10),
('wizard', 7, 4, 11),
('wizard', 8, 4, 12),
('wizard', 9, 4, 14),
('wizard', 10, 5, 15),
('wizard', 11, 5, 16),
('wizard', 12, 5, 16),
('wizard', 13, 5, 17),
('wizard', 14, 5, 18),
('wizard', 15, 5, 19),
('wizard', 16, 5, 21),
('wizard', 17, 5, 22),
('wizard', 18, 5, 23),
('wizard', 19, 5, 24),
('wizard', 20, 5, 25);
