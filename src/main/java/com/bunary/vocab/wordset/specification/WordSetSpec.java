package com.bunary.vocab.wordset.specification;

import org.springframework.data.jpa.domain.Specification;

import com.bunary.vocab.wordset.model.WordSet;
import com.bunary.vocab.wordset.model.enums.ModerationStatusEnum;
import com.bunary.vocab.wordset.model.enums.VisibilityEnum;

import jakarta.persistence.criteria.JoinType;

public class WordSetSpec {
    public static Specification<WordSet> hasVisibility(VisibilityEnum visibilityEnum) {
        return (root, query, cb) -> {
            if (visibilityEnum == null)
                return cb.conjunction();
            return cb.equal(root.get("visibility"), visibilityEnum);
        };
    }

    public static Specification<WordSet> hasIsSystem(Boolean isSystem) {
        return (root, query, cb) -> {
            if (isSystem == null)
                return cb.conjunction();
            if (Boolean.TRUE.equals(isSystem))
                return cb.isTrue(root.get("isSystem"));
            return cb.or(cb.isFalse(root.get("isSystem")), cb.isNull(root.get("isSystem")));
        };
    }

    public static Specification<WordSet> hasTopicIsNull() {
        return (root, query, cb) -> cb.isNull(root.get("topic"));
    }

    public static Specification<WordSet> isModerationApproved() {
        return (root, query, cb) -> cb.or(
                cb.equal(root.get("moderationStatus"), ModerationStatusEnum.APPROVED),
                cb.isNull(root.get("moderationStatus"))
        );
    }

    public static Specification<WordSet> hasKeyword(String keyword) {
        return (root, query, cb) -> {
            if (keyword == null || keyword.isBlank())
                return cb.conjunction();
            return cb.like(cb.lower(root.get("title")), "%" + keyword.toLowerCase().trim() + "%");
        };
    }

    public static Specification<WordSet> fetchUserAndStat() {
        return (root, query, cb) -> {
            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("user", JoinType.LEFT);
                root.fetch("wordSetStat", JoinType.LEFT);
                query.distinct(true);
            }
            return cb.conjunction();
        };
    }

    public static Specification<WordSet> fetchUser() {
        return (root, query, cb) -> {
            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("user", JoinType.LEFT);
            }
            return cb.conjunction();
        };
    }
}
