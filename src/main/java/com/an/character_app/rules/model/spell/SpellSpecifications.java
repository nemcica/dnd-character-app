package com.an.character_app.rules.model.spell;

import com.an.character_app.rules.dto.SpellSearchRequest;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;


public class SpellSpecifications {

    public static Specification<SpellDef> withFilters(SpellSearchRequest request) {
        return (root, query, criteriaBuilder) -> {
            Predicate predicate = criteriaBuilder.conjunction();

            if (request == null) {
                return predicate;
            }

            if (request.query() != null && !request.query().isBlank()) {
                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.or(
                                criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), "%" + request.query().toLowerCase() + "%"),
                                criteriaBuilder.like(criteriaBuilder.lower(root.get("description")), "%" + request.query().toLowerCase() + "%")
                        )
                );
            }

            if (request.minSpellLevel() != null) {
                predicate = criteriaBuilder.and(predicate, criteriaBuilder.greaterThanOrEqualTo(root.get("spellLevel"), request.minSpellLevel()));
            }

            if (request.maxSpellLevel() != null) {
                predicate = criteriaBuilder.and(predicate, criteriaBuilder.lessThanOrEqualTo(root.get("spellLevel"), request.maxSpellLevel()));
            }

            if (request.spellSchools() != null && !request.spellSchools().isEmpty()) {
                predicate = criteriaBuilder.and(predicate, root.get("spellSchool").in(request.spellSchools()));
            }

            if (request.castingTime() != null && !request.castingTime().isBlank()) {
                predicate = criteriaBuilder.and(predicate, criteriaBuilder.like(criteriaBuilder.lower(root.get("castingTime")), "%" + request.castingTime().toLowerCase() + "%"));
            }

            if (request.spellRange() != null && !request.spellRange().isBlank()) {
                predicate = criteriaBuilder.and(predicate, criteriaBuilder.like(criteriaBuilder.lower(root.get("spellRange")), "%" + request.spellRange().toLowerCase() + "%"));
            }

            if (request.classes() != null && !request.classes().isEmpty()) {
                Join<SpellDef, String> classJoin = root.join("classes", JoinType.INNER);
                predicate = criteriaBuilder.and(predicate, classJoin.in(request.classes()));
                query.distinct(true);
            }

            if (request.source() != null && !request.source().isBlank()) {
                predicate = criteriaBuilder.and(predicate, criteriaBuilder.like(criteriaBuilder.lower(root.get("source")), "%" + request.source().toLowerCase() + "%"));
            }

            return predicate;
        };
    }
}
