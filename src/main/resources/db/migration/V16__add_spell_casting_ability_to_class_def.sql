alter table class_def add spell_casting_ability varchar(10);

update class_def
set spell_casting_ability = 'INT'
where id = 'wizard';

update class_def
set spell_casting_ability = 'WIS'
where id = 'cleric';