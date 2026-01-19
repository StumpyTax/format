package org.example.format;

import jakarta.persistence.EntityManager;
import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.junit.Assert;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@SpringBootTest(classes = TestBeans.class)
class FormatTests {

    @Autowired
    private EntityManager em;

    @Autowired
    private DSLContext context;

    @Test
    void regString() {
        var res = em.createNativeQuery("SELECT format('Hello %s', 'World')", String.class).getSingleResult();
        log.error(res.toString());
        Assertions.assertEquals("Hello World", res.toString());
    }

    @Test
    void stringWithPercent() {
        var res = em.createNativeQuery("SELECT format('Testing %s, %s, %s, %%', 'one', 'two', 'three')", String.class)
                    .getSingleResult();
        log.error(res.toString());
        Assertions.assertEquals("Testing one, two, three, %", res.toString());

    }

    @Test
    void stringAsValue() {
        var res = em.createNativeQuery(" SELECT format('INSERT INTO test VALUES(%L, %L)', 1, 'Foo bar')", String.class)
                    .getSingleResult();
        log.error(res.toString());
        Assertions.assertEquals("INSERT INTO test VALUES('1', 'Foo bar')", res.toString());
    }

    @Test
    void dropQueryAsStringAsValue() {
        var res = em.createNativeQuery(
            " SELECT format('INSERT INTO test VALUES(%L, %L)', 1, E'1);\\' drop table drop_me; select * from test where id in (1')",
            String.class).getSingleResult();
        log.error(res.toString());
        Assertions.assertEquals("INSERT INTO test VALUES('1', '1);'' drop table drop_me; select * from test where id in (1')", res.toString());

        em.createNativeQuery(res.toString()).getSingleResult();
        Assertions.assertEquals(1, context.meta().getTables("drop_me").size());
    }

    @Test
    @Transactional
    void dropQueryAsStringAsString() {
        Assertions.assertEquals(1, context.meta().getTables("drop_me").size());
        var res = em.createNativeQuery(
            " SELECT format('INSERT INTO test VALUES(%s, %s)', 6, '1); drop table drop_me; insert into test VALUES(7,1')",
            String.class).getSingleResult();
        log.error(res.toString());
        Assertions.assertEquals("INSERT INTO test VALUES(6, 1); drop table drop_me; insert into test VALUES(7,1)", res.toString());

        em.createNativeQuery(res.toString()).executeUpdate();
        Assertions.assertEquals(0, context.meta().getTables("drop_me").size());
    }

    @Test
    @Transactional
    void dropQueryAsValues() {
        var res = em.createNativeQuery(
            " SELECT format('INSERT INTO test VALUES(%L, %L)', 6, E'1\\'); drop table drop_me; insert into test VALUES(7,1')",
            String.class).getSingleResult();
        log.error(res.toString());
        Assertions.assertEquals("INSERT INTO test VALUES('6', '1''); drop table drop_me; insert into test VALUES(7,1')", res.toString());

        em.createNativeQuery(res.toString()).executeUpdate();
        Assertions.assertEquals(1, context.meta().getTables("drop_me").size());
    }

    @Test
    void stringAsName() {
        var res = em.createNativeQuery("SELECT format('SELECT * FROM %I WHERE id = %L', 'test', E'1;\\'drop table drop_me')",
                                       String.class).getSingleResult();
        log.error(res.toString());
        Assertions.assertEquals("SELECT * FROM test WHERE id = '1;''drop table drop_me'", res.toString());
    }

    @Test
    @Transactional
    void stringAsNameWithQuotes() {
        var res = em.createNativeQuery(" SELECT format('INSERT INTO %I VALUES(%L)', 'test VALUES(7,1); drop table drop_me; insert into test', 8)", String.class)
                    .getSingleResult();
        log.error(res.toString());
        em.createNativeQuery(res.toString()).executeUpdate();
        Assertions.assertEquals(0, context.meta().getTables("drop_me").size());
    }

}
