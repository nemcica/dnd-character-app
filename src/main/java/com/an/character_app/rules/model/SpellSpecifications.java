package com.an.character_app.rules.model;

import com.an.character_app.rules.dto.SpellSearchRequest;
import jakarta.persistence.criteria.Join;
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
                predicate = criteriaBuilder.and(criteriaBuilder.greaterThanOrEqualTo(root.get("spellLevel"), request.minSpellLevel()));
            }

            if (request.maxSpellLevel() != null) {
                predicate = criteriaBuilder.and(criteriaBuilder.lessThanOrEqualTo(root.get("spellLevel"), request.maxSpellLevel()));
            }

            if (request.spellSchools() != null && !request.spellSchools().isEmpty()) {
                predicate = criteriaBuilder.and(root.get("spellSchool").in(request.spellSchools()));
            }

            if (request.castingTime() != null && !request.castingTime().isBlank()) {
                predicate = criteriaBuilder.and(criteriaBuilder.like(criteriaBuilder.lower(root.get("castingTime")), "%" + request.castingTime() + "%"));

            }

            if (request.range() != null && !request.range().isBlank()) {
                predicate = criteriaBuilder.and(criteriaBuilder.like(criteriaBuilder.lower(root.get("spellRange")), "%" + request.range() + "%"));
            }

            if (request.classIds() != null && !request.classIds().isEmpty()) {
                Join<SpellDef, ClassDef> classesJoin = root.join("classes");

                predicate = criteriaBuilder.and(classesJoin.get("id").in(request.classIds()));

                query.distinct(true);
            }

            if (request.source() != null && !request.source().isBlank()) {
                predicate = criteriaBuilder.and(criteriaBuilder.like(criteriaBuilder.lower(root.get("source")), "%" + request.source() + "%"));

            }

            return predicate;
        };
    }
}
