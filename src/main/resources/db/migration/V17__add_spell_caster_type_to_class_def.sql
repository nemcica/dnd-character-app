alter table class_def add spell_caster_type varchar(20) not null default('NONE');

update class_def
set spell_caster_type = 'FULL_CASTER'
where id = 'cleric';

update class_def
set spell_caster_type = 'FULL_CASTER'
where id = 'wizard';