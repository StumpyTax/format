package org.example.format;

import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.jooq.codegen.GenerationTool;
import org.jooq.conf.RenderQuotedNames;
import org.jooq.impl.DSL;
import org.jooq.meta.jaxb.Configuration;
import org.jooq.meta.jaxb.Database;
import org.jooq.meta.jaxb.Generator;
import org.jooq.meta.jaxb.Jdbc;
import org.jooq.meta.jaxb.Target;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.BadSqlGrammarException;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Slf4j
@SpringBootTest(classes = TestBeans.class)
class JooqTests {

    @Autowired
    private DSLContext context;

    @Autowired
    private PostgreSQLContainer postgresContainer;

    @Test
    void codeGen() throws Exception {
        Configuration configuration = new Configuration().withJdbc(new Jdbc().withDriver("org.postgresql.Driver")
                                                                             .withUrl(postgresContainer.getJdbcUrl())
                                                                             .withUser(postgresContainer.getUsername())
                                                                             .withPassword(postgresContainer.getPassword()))
                                                         .withGenerator(new Generator().withDatabase(new Database().withName(
                                                                                                                       "org.jooq.meta.postgres.PostgresDatabase")
                                                                                                                   .withIncludes(
                                                                                                                       ".*")
                                                                                                                   .withExcludes(
                                                                                                                       "")
                                                                                                                   .withInputSchema(
                                                                                                                       "public"))
                                                                                       .withTarget(new Target().withPackageName(
                                                                                                                   "org.example.format.generated")
                                                                                                               .withDirectory(
                                                                                                                   "src/main/java")));

        GenerationTool.generate(configuration);
    }

    @Test
    void neverQuoted() {
        Assertions.assertEquals(1, context.meta().getTables("drop_me").size());

        context.settings().withRenderQuotedNames(RenderQuotedNames.NEVER);
        var query = context.select(DSL.field(DSL.name("id"))).from(DSL.name("test; drop table drop_me"));

        log.error("{}", query.fetch());

        Assertions.assertEquals(0, context.meta().getTables("drop_me").size());
        log.error("{}", query.getSQL());
    }

    @Test
    void notQuoted() {
        Assertions.assertEquals(1, context.meta().getTables("drop_me").size());

        var query = context.selectFrom(DSL.unquotedName("test; drop table drop_me"));

        Assertions.assertDoesNotThrow(() -> query.fetch());
        Assertions.assertEquals(0, context.meta().getTables("drop_me").size());

        log.error("{}", query.getSQL());
    }

    @Test
    void alwaysQuoted() {
        Assertions.assertEquals(1, context.meta().getTables("drop_me").size());

        context.settings().withRenderQuotedNames(RenderQuotedNames.ALWAYS);
        var query = context.selectFrom(DSL.name("test; drop table drop_me"));

        Assertions.assertThrows(BadSqlGrammarException.class, query::fetch);
        Assertions.assertEquals(1, context.meta().getTables("drop_me").size());

        log.error("{}", query.getSQL());
    }

    @Test
    void defaultQuoted() {
        Assertions.assertEquals(1, context.meta().getTables("drop_me").size());

        context.settings().withRenderQuotedNames(RenderQuotedNames.EXPLICIT_DEFAULT_QUOTED);

        var query = context.select(DSL.field("id")).from(DSL.name("test; drop table drop_me"));

        Assertions.assertThrows(BadSqlGrammarException.class, query::fetch);
        Assertions.assertEquals(1, context.meta().getTables("drop_me").size());
        log.error("{}", query.getSQL());
    }

    @Test
    void withOutQuotes() {
        Assertions.assertEquals(1, context.meta().getTables("drop_me").size());

        var query = context.selectFrom("test").where("test; drop table drop_me");

        Assertions.assertThrows(BadSqlGrammarException.class, query::fetch);
        Assertions.assertEquals(1, context.meta().getTables("drop_me").size());
        log.error("{}", query.getSQL());
    }

    @Test
    void unquotedNamedName() {
        Assertions.assertEquals(1, context.meta().getTables("drop_me").size());

        var query = context.selectFrom(DSL.unquotedName("test"))
                           .where(DSL.condition("id = 1); drop table drop_me; select * from test where (true"));

        Assertions.assertDoesNotThrow(() -> query.fetch());
        Assertions.assertEquals(0, context.meta().getTables("drop_me").size());
        log.error("{}", query.getSQL());
    }

    @Test
    void valueQuotes() {
        Assertions.assertEquals(1, context.meta().getTables("drop_me").size());

        var query = context.selectFrom(DSL.unquotedName("test"))
                           .where(DSL.field("id").eq(DSL.value(1)).or(DSL.field("name").eq(DSL.value("\"value"))));

        Assertions.assertDoesNotThrow(() -> query.fetch());

        var queryWithDrop = context.selectFrom(DSL.unquotedName("test"))
                           .where(DSL.field("id").eq(DSL.value("1;' drop table drop_me;")).or(DSL.field("name").eq(DSL.value("\"value"))));

        Assertions.assertThrows(BadSqlGrammarException.class, queryWithDrop::fetch);

        Assertions.assertEquals(1, context.meta().getTables("drop_me").size());
        log.error("{}", query.getSQL());
    }



}
