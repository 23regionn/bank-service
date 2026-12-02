package com.example.bank.repository;

import com.example.bank.entity.EmailData;
import com.example.bank.entity.PhoneData;
import com.example.bank.entity.User;
import org.springframework.data.jpa.domain.Specification;

import javax.persistence.criteria.Root;
import javax.persistence.criteria.Subquery;
import java.time.LocalDate;

public final class UserSpecifications {

    private static final char LIKE_ESCAPE = '\\';

    private UserSpecifications() {
    }

    public static Specification<User> bornAfter(LocalDate date) {
        return (root, query, cb) -> date == null ? null : cb.greaterThan(root.get("dateOfBirth"), date);
    }

    public static Specification<User> nameStartsWith(String prefix) {
        return (root, query, cb) -> prefix == null
                ? null
                : cb.like(root.get("name"), escapeLike(prefix) + "%", LIKE_ESCAPE);
    }

    public static Specification<User> hasEmail(String email) {
        return (root, query, cb) -> {
            if (email == null) {
                return null;
            }
            Subquery<Long> sub = query.subquery(Long.class);
            Root<EmailData> e = sub.from(EmailData.class);
            sub.select(e.get("id")).where(cb.equal(e.get("user"), root), cb.equal(e.get("email"), email));
            return cb.exists(sub);
        };
    }

    public static Specification<User> hasPhone(String phone) {
        return (root, query, cb) -> {
            if (phone == null) {
                return null;
            }
            Subquery<Long> sub = query.subquery(Long.class);
            Root<PhoneData> p = sub.from(PhoneData.class);
            sub.select(p.get("id")).where(cb.equal(p.get("user"), root), cb.equal(p.get("phone"), phone));
            return cb.exists(sub);
        };
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
