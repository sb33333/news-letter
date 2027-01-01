package com.devletter.common.config;

import org.apache.ibatis.session.SqlSession;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import com.devletter.DevletterApplication;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

@SpringBootTest(classes = {DevletterApplication.class})
@ActiveProfiles("local")
//@Sql(scripts = {"/schema.sql", "/data.sql"})
public class PersistenceConfigTest {

    @Autowired
    private SqlSession sqlSession;

    @Test
    void sqlSessionTest() {
        assertThat(sqlSession).isNotNull();
        List<Object> queryTest = sqlSession.selectList("com.devletter.common.test.selectTest");

        assertThat(queryTest).isNotEmpty();
        System.out.println("queryTest = " + queryTest);


    }

}
