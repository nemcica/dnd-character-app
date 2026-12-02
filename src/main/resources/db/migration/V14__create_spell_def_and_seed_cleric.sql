-- Seed Cleric for testing
insert into class_def (id, name, hit_die, source, skill_choice_count, tool_choice_count)
values ('cleric', 'Cleric', 8, 'PHB2024', 2, 0);

insert into class_def_saving_throws (class_def_id, saving_throw)
values ('cleric', 'WIS'), ('cleric', 'CHA');

insert into class_def_skill_options (class_def_id, skill)
values
    ('cleric', 'HISTORY'), ('cleric', 'INSIGHT'),
    ('cleric', 'MEDICINE'), ('cleric', 'PERSUASION'),
    ('cleric', 'RELIGION');

insert into class_def_armor_training(class_def_id, armor_category)
values ('cleric', 'LIGHT'), ('cleric', 'MEDIUM'), ('cleric', 'SHIELD');

insert into class_def_weapon_training (class_def_id, category, required_property)
values ('cleric', 'SIMPLE',  null);
