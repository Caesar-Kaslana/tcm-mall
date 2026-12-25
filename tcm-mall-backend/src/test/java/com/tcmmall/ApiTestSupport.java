package com.tcmmall;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"tcm.ai.api-key=", "tcm.upload-dir=target/test-uploads",
        "tcm.ai.requests-per-minute=30", "tcm.jwt.secret=integration-test-key-32-characters-long-only"})
@ActiveProfiles("h2")
@AutoConfigureMockMvc
@SqlConfig(encoding = "UTF-8")
@Sql({"/db/h2/schema.sql", "/db/h2/data.sql"})
abstract class ApiTestSupport {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate db;

    ResultActions call(MockHttpServletRequestBuilder request, String token, Object body) throws Exception {
        if (token != null) request.header("Authorization", "Bearer " + token);
        if (body != null) request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body));
        return mvc.perform(request);
    }

    JsonNode ok(MockHttpServletRequestBuilder request, String token, Object body) throws Exception {
        var result = call(request, token, body).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200)).andReturn();
        return json.readTree(result.getResponse().getContentAsByteArray()).get("data");
    }

    JsonNode read(String url, String token) throws Exception {
        return ok(get(url), token, null);
    }

    void error(int code, MockHttpServletRequestBuilder request, String token, Object body) throws Exception {
        call(request, token, body).andExpect(status().is(code)).andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    JsonNode loginResult(String username, String password) throws Exception {
        return ok(post("/api/user/login"), null, Map.of("username", username, "password", password));
    }

    String login(String username) throws Exception {
        return loginResult(username, "123456").get("token").asText();
    }

    String register(String username) throws Exception {
        ok(post("/api/user/register"), null,
                Map.of("username", username, "password", "123456", "status", 0, "roleIds", new int[]{1}));
        return login(username);
    }

    long address(String token) throws Exception {
        return ok(post("/api/address/add"), token, Map.of(
                "receiverName", "小林", "receiverPhone", "13900000001", "province", "浙江省",
                "city", "杭州市", "district", "西湖区", "detailAddress", "测试路一号")).get("id").asLong();
    }

    JsonNode buy(String token, long product, int quantity, long addressId) throws Exception {
        return ok(post("/api/order/buy-now"), token, Map.of("goodsId", product, "quantity", quantity,
                "addressId", addressId, "remark", "请妥善包装"));
    }

    int stock(long id) {
        return db.queryForObject("SELECT stock FROM goods WHERE id=?", Integer.class, id);
    }

    int sales(long id) {
        return db.queryForObject("SELECT sales FROM goods WHERE id=?", Integer.class, id);
    }
}
