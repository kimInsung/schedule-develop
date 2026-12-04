package com.example.scheduledevelop.common;

import com.example.scheduledevelop.comment.entity.Comment;
import com.example.scheduledevelop.comment.repository.CommentRepository;
import com.example.scheduledevelop.schedule.dto.SchedulePageResponseDto;
import com.example.scheduledevelop.schedule.entity.Schedule;
import com.example.scheduledevelop.schedule.repository.ScheduleRepository;
import com.example.scheduledevelop.user.entity.User;
import org.hibernate.SessionFactory;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Query;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Parses/semantically validates every hand-written JPQL query of the Lv 7/8 repositories against the
 * real entity mappings using Hibernate's HQL engine. It builds a SessionFactory WITHOUT any JDBC
 * connection (no database, no MySQL), so it is safe to run anywhere.
 */
class RepositoryQueryValidationTest {

    private static StandardServiceRegistry registry;
    private static SessionFactory sessionFactory;

    @BeforeAll
    static void bootHibernateWithoutDatabase() {
        registry = new StandardServiceRegistryBuilder()
                .applySetting("hibernate.dialect", "org.hibernate.dialect.MySQLDialect")
                .applySetting("hibernate.boot.allow_jdbc_metadata_access", "false")
                .build();
        sessionFactory = new MetadataSources(registry)
                .addAnnotatedClass(User.class)
                .addAnnotatedClass(Schedule.class)
                .addAnnotatedClass(Comment.class)
                .buildMetadata()
                .buildSessionFactory();
    }

    @AfterAll
    static void shutdown() {
        if (sessionFactory != null) {
            sessionFactory.close();
        }
    }

    @Test
    void everyCustomQueryIsValidJpql() {
        List<String> validated = new ArrayList<>();
        for (Class<?> repository : List.of(CommentRepository.class, ScheduleRepository.class)) {
            for (Method method : repository.getDeclaredMethods()) {
                Query query = method.getAnnotation(Query.class);
                if (query == null) {
                    continue;
                }
                validate(query.value(), method, validated);
                if (!query.countQuery().isBlank()) {
                    validate(query.countQuery(), method, validated);
                }
            }
        }
        // 3 comment bulk deletes + schedule page (+count) + schedule bulk delete
        assertFalse(validated.isEmpty());
        org.junit.jupiter.api.Assertions.assertEquals(6, validated.size(), validated.toString());
    }

    private void validate(String jpql, Method method, List<String> validated) {
        try (var session = sessionFactory.openSession()) {
            if (jpql.startsWith("select new")) {
                session.createSelectionQuery(jpql, SchedulePageResponseDto.class);
            } else if (jpql.startsWith("select count")) {
                session.createSelectionQuery(jpql, Long.class);
            } else {
                // bulk delete: creating the MutationQuery parses and type-checks the statement
                session.createMutationQuery(jpql);
            }
            validated.add(method.getName());
        }
    }
}
