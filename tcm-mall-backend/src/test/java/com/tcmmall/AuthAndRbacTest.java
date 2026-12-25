package com.tcmmall;

import com.tcmmall.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AuthAndRbacTest extends ApiTestSupport {
    @Autowired UserMapper users;
    @Autowired BCryptPasswordEncoder bcrypt;

    @Test
    void registerLoginAndProfileAreProtectedFromMassAssignmentAndLeakingHashes() throws Exception {
        String token = register("newuser");
        assertThat(token.split("\\.")).hasSize(3);
        var account = users.selectByUsername("newuser");
        assertThat(bcrypt.matches("123456", account.getPassword())).isTrue();
        assertThat(json.writeValueAsString(account)).doesNotContain("password", "tokenVersion", "$2a$");
        var data = loginResult("newuser", "123456");
        assertThat(data.toString()).doesNotContain("password", "$2", "tokenVersion");
        assertThat(data.at("/user/status").asInt()).isOne();
        assertThat(data.at("/roles/0/code").asText()).isEqualTo("user");
        assertThat(data.get("permissions")).isEmpty();
        assertThat(data.get("permissionCodes")).isEmpty();

        ok(put("/api/user/update"), token, Map.of("id", 1, "status", 0, "password", "mypass",
                "nickname", "新昵称", "username", "admin"));
        var info = read("/api/user/info", token);
        assertThat(info.get("nickname").asText()).isEqualTo("新昵称");
        assertThat(info.get("username").asText()).isEqualTo("newuser");
        assertThat(info.has("password")).isFalse();
        assertThat(login("newuser")).isNotBlank();
        error(409, post("/api/user/register"), null, Map.of("username", "newuser", "password", "123456"));
        error(400, post("/api/user/register"), null, Map.of("username", "short", "password", "123"));
        error(400, post("/api/user/register"), null, Map.of("username", "overlong", "password", "中".repeat(25)));
    }

    @Test
    void passwordChangeAndLogoutRevokeExistingTokens() throws Exception {
        String token = login("user");
        error(400, put("/api/user/password"), token, Map.of("oldPassword", "bad", "newPassword", "secret789"));
        ok(put("/api/user/password"), token, Map.of("oldPassword", "123456", "newPassword", "secret789"));
        error(401, get("/api/user/info"), token, null);
        error(401, post("/api/user/login"), null, Map.of("username", "user", "password", "123456"));
        String next = loginResult("user", "secret789").get("token").asText();
        ok(post("/api/user/logout"), next, null);
        error(401, get("/api/user/info"), next, null);
    }

    @Test
    void authenticationAndRoleBoundariesApplyToBothReadsAndWrites() throws Exception {
        error(401, get("/api/admin/dashboard"), null, null);
        error(401, get("/api/user/info"), "malformed", null);
        String shopper = login("user");
        error(401, get("/api/user/info"), "a" + shopper.substring(1), null);
        error(403, get("/api/admin/dashboard"), shopper, null);
        error(403, get("/api/admin/user/list"), shopper, null);
        error(403, post("/api/admin/goods/add"), shopper, Map.of());
        error(404, get("/api/user/list"), shopper, null);
        String goods = login("goodsadmin");
        for (String path : List.of("dashboard", "goods/list", "category/all", "banner/list", "review/list", "purchase/list")) {
            read("/api/admin/" + path, goods);
        }
        for (String path : List.of("user/list", "role/list", "permission/list", "order/list", "order/export", "notice/list")) {
            call(get("/api/admin/" + path), goods, null).andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.message").value("无权限访问"));
        }
        String orders = login("orderadmin");
        for (String path : List.of("dashboard", "order/list", "purchase/list", "notice/list")) {
            read("/api/admin/" + path, orders);
        }
        error(403, get("/api/admin/goods/list"), orders, null);
        error(403, put("/api/admin/review/reply/1"), orders, Map.of("reply", "收到"));
    }

    @Test
    void administratorCanReadEveryModuleAndUserRoleAssignments() throws Exception {
        var login = loginResult("admin", "123456");
        String admin = login.get("token").asText();
        assertThat(login.get("permissionCodes")).hasSize(12);
        assertThat(login.at("/permissions/0/url").asText()).isEqualTo("/admin");
        for (String path : List.of("dashboard", "user/list", "role/list", "role/detail/1", "permission/list",
                "permission/role/2", "category/all", "goods/list", "goods/lowStock", "order/list",
                "order/detail/1", "order/statistics", "purchase/list", "purchase/detail/1", "banner/list",
                "notice/list", "review/list")) {
            assertThat(read("/api/admin/" + path, admin).toString()).doesNotContain("password", "$2a$", "tokenVersion");
        }
        assertThat(read("/api/admin/user/2/roles", admin).at("/0/code").asText()).isEqualTo("goods_admin");
        var summary = read("/api/admin/dashboard", admin);
        assertThat(summary.at("/salesTrend")).hasSize(7);
        assertThat(summary.at("/totalOrderCount").asInt()).isEqualTo(8);
        assertThat(summary.at("/goodsCount").asInt()).isEqualTo(12);
        assertThat(summary.at("/lowStockCount").asInt()).isEqualTo(2);
        assertThat(summary.at("/pendingRefundCount").asInt()).isOne();
        assertThat(summary.at("/pendingShipCount").asInt()).isOne();
        assertThat(summary.at("/categorySales")).hasSize(3);
        assertThat(summary.at("/recentOrders").toString()).doesNotContain("receiverPhone", "receiverAddress");
        assertThat(summary.at("/topGoods")).isNotEmpty();
    }

    @Test
    void numericPermissionIdsAreSafeAndChangesApplyToExistingTokens() throws Exception {
        String admin = login("admin");
        String goods = login("goodsadmin");
        String shopper = login("user");
        read("/api/admin/goods/list", goods);
        ok(post("/api/admin/role/assignPermission"), admin, Map.of("roleId", 2, "permissionIds", List.of(1, 2, 6)));
        error(403, get("/api/admin/goods/list"), goods, null);
        read("/api/admin/dashboard", goods);
        ok(post("/api/admin/role/assignPermission"), admin, Map.of("roleId", 2, "permissionIds", List.of(7)));
        error(403, get("/api/admin/goods/list"), goods, null);
        ok(post("/api/admin/role/assignPermission"), admin, Map.of("roleId", 2, "permissionIds", List.of(1, 7, 7)));
        read("/api/admin/goods/list", goods);
        error(404, post("/api/admin/role/assignPermission"), admin, Map.of("roleId", 2, "permissionIds", List.of(9999)));
        read("/api/admin/goods/list", goods);
        ok(post("/api/admin/user/assignRole"), admin, Map.of("userId", 4, "roleIds", List.of(4, 2)));
        read("/api/admin/goods/list", shopper);
        assertThat(read("/api/admin/user/4/roles", admin)).hasSize(2);
        ok(post("/api/admin/user/assignRole"), admin, Map.of("userId", 4, "roleIds", List.of(4)));
        error(403, get("/api/admin/goods/list"), shopper, null);
    }

    @Test
    void delegatedManagersCannotEscalateOrReplaceProtectedAssignments() throws Exception {
        String admin = login("admin"), manager = login("goodsadmin");
        String assign = "/api/admin/user/assignRole", grant = "/api/admin/role/assignPermission";
        error(400, post(assign), admin, Map.of("userId", 1, "roleIds", List.of(4)));
        ok(post(grant), admin, Map.of("roleId", 2, "permissionIds", List.of(1, 3, 4, 7)));
        error(400, post(assign), manager, Map.of("userId", 2, "roleIds", List.of(1)));
        error(403, post(assign), manager, Map.of("userId", 1, "roleIds", List.of()));
        error(403, post(assign), manager, Map.of("userId", 4, "roleIds", List.of(1)));
        error(403, post(assign), manager, Map.of("userId", 4, "roleIds", List.of(4, 3)));
        error(403, post(grant), manager, Map.of("roleId", 1, "permissionIds", List.of()));
        error(403, post(grant), manager, Map.of("roleId", 2, "permissionIds", List.of(1)));
        error(403, post(grant), manager, Map.of("roleId", 3, "permissionIds", List.of(1, 7, 8)));
        error(403, put("/api/admin/role/update"), manager, Map.of("id", 2, "name", "测试", "code", "ROLE_ADMIN"));
        error(403, post("/api/admin/role/add"), manager, Map.of("name", "测试", "code", "ROLE_ADMIN"));
        assertThat(read("/api/admin/user/4/roles", admin).at("/0/code").asText()).isEqualTo("user");
        read("/api/admin/order/list", login("orderadmin"));

        ok(post(grant), manager, Map.of("roleId", 3, "permissionIds", List.of(1, 7)));
        ok(post(assign), manager, Map.of("userId", 4, "roleIds", List.of(4, 3)));
        String shopper = login("user");
        read("/api/admin/goods/list", shopper);
        error(403, get("/api/admin/order/list"), shopper, null);
    }

    @Test
    void statisticsRequiresDashboardAndBothSuperAdminCodesBypassModuleChecks() throws Exception {
        String orders = login("orderadmin"), admin = login("admin");
        String grant = "/api/admin/role/assignPermission";
        ok(post(grant), admin, Map.of("roleId", 3, "permissionIds", List.of(1, 8)));
        read("/api/admin/order/list", orders);
        error(403, get("/api/admin/order/statistics"), orders, null);
        ok(post(grant), admin, Map.of("roleId", 3, "permissionIds", List.of(2)));
        error(403, get("/api/admin/order/statistics"), orders, null);
        ok(post(grant), admin, Map.of("roleId", 3, "permissionIds", List.of(1, 2, 3, 4)));
        read("/api/admin/order/statistics", orders);
        error(403, get("/api/admin/order/list"), orders, null);
        ok(post(grant), admin, Map.of("roleId", 1, "permissionIds", List.of()));
        read("/api/admin/dashboard", admin);
        db.update("UPDATE `role` SET code='ROLE_ADMIN' WHERE id=1");
        read("/api/admin/dashboard", admin);
        error(403, post("/api/admin/user/assignRole"), orders, Map.of("userId", 4, "roleIds", List.of(1)));
        error(403, post(grant), orders, Map.of("roleId", 1, "permissionIds", List.of(2)));
    }

    @Test
    void disablingAnAccountRevokesTokensAndCannotTargetYourself() throws Exception {
        String admin = login("admin");
        String shopper = login("user");
        error(400, put("/api/admin/user/status/1?status=0"), admin, null);
        ok(put("/api/admin/user/status/4"), admin, Map.of("status", 0));
        error(401, get("/api/cart/list"), shopper, null);
        error(403, post("/api/user/login"), null, Map.of("username", "user", "password", "123456"));
        ok(put("/api/admin/user/status/4?status=1"), admin, null);
        error(401, get("/api/cart/list"), shopper, null);
        read("/api/user/info", login("user"));
    }

    @Test
    void corsValidationAndBearerDocumentation() throws Exception {
        mvc.perform(options("/api/order/create").header("Origin", "http://127.0.0.1:5173")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "authorization,content-type"))
                .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin", "http://127.0.0.1:5173"));
        mvc.perform(options("/api/order/create").header("Origin", "https://untrusted.invalid")
                .header("Access-Control-Request-Method", "POST")).andExpect(status().isForbidden());
        mvc.perform(post("/api/user/login").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400));
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.paths['/api/order/buy-now']").exists());
        mvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
    }
}
