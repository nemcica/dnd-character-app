create table class_def_weapon_training (
    id                bigint       generated always as identity primary key,
    class_def_id      varchar(50)  not null references class_def(id),
    category          varchar(30)  not null,
    required_property varchar(30)
);

create unique index uq_class_def_weapon_training
    on class_def_weapon_training (class_def_id, category, coalesce(required_property, ''));

insert into class_def_weapon_training (class_def_id, category, required_property) values
    ('fighter', 'SIMPLE',  null),
    ('fighter', 'MARTIAL', null),
    ('wizard',  'SIMPLE',  null),
    ('rogue',   'SIMPLE',  null),
    ('rogue',   'MARTIAL', 'FINESSE'),
    ('rogue',   'MARTIAL', 'LIGHT');