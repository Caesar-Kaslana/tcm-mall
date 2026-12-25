package com.tcmmall;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CatalogAndOperationsTest extends ApiTestSupport {
    @Test
    void embeddedTomcatIncludesMultipartFixForCve202548988() {
        String version = org.apache.catalina.startup.Tomcat.class.getPackage().getImplementationVersion();
        assertThat(Runtime.Version.parse(version)).isGreaterThanOrEqualTo(Runtime.Version.parse("10.1.42"));
    }

    @Test
    void hierarchicalCatalogAndPriceFiltersAreConsistentAcrossPages() throws Exception {
        var herbs = read("/api/goods/list?categoryId=1&sort=price_asc&pageSize=2&pageNum=2", null);
        assertThat(herbs.get("total").asInt()).isEqualTo(5);
        assertThat(herbs.get("list")).hasSize(2);
        assertThat(herbs.at("/list/0/name").asText()).contains("当归");
        assertThat(herbs.at("/list/1/name").asText()).contains("三七");
        var range = read("/api/goods/list?minPrice=45&maxPrice=68&sort=price_desc", null);
        assertThat(range.get("total").asInt()).isEqualTo(3);
        assertThat(range.at("/list/0/price").decimalValue()).isEqualByComparingTo("68.00");
        var popular = read("/api/goods/list?sort=sales_desc&pageSize=1", null);
        assertThat(popular.at("/list/0/name").asText()).contains("枸杞");
        for (String keyword : List.of("三七", "益精", "护眼", "中宁")) {
            assertThat(ok(get("/api/goods/list").param("keyword", keyword), null, null).get("list")).isNotEmpty();
        }
        error(400, get("/api/goods/list?pageNum=0"), null, null);
        error(400, get("/api/goods/list?pageSize=99999"), null, null);
        error(400, get("/api/goods/list?minPrice=30&maxPrice=1"), null, null);
        error(400, get("/api/goods/list?sort=unsupported"), null, null);
        read("/api/goods/category/list?parentId=1", null);
        read("/api/banner/list", null);
        read("/api/notice/list", null);
        String admin = login("goodsadmin");
        ok(put("/api/admin/goods/status/1?status=0"), admin, null);
        assertThat(read("/api/goods/list?status=0", null).get("total").asInt()).isEqualTo(11);
        assertThat(read("/api/admin/goods/list?status=0", admin).get("total").asInt()).isOne();
        assertThat(read("/api/admin/goods/list?pageSize=1000", admin).get("total").asInt()).isEqualTo(12);
        error(404, get("/api/goods/detail/1"), null, null);
        error(400, put("/api/admin/goods/status/1?status=7"), admin, null);
    }

    @Test
    void catalogMaintenanceAndPurchasesRecalculateServerOwnedFields() throws Exception {
        String token = login("goodsadmin");
        var category = ok(post("/api/admin/category/add"), token, Map.of("name", "花果", "parentId", 1));
        long categoryId = category.get("id").asLong();
        var sub = ok(post("/api/admin/category/add"), token, Map.of("name", "新茶", "parentId", categoryId));
        long subId = sub.get("id").asLong();
        error(400, put("/api/admin/category/update"), token, Map.of("id", categoryId, "name", "花果", "parentId", subId));
        error(409, delete("/api/admin/category/delete/" + categoryId), token, null);
        var product = ok(post("/api/admin/goods/add"), token, Map.of("name", "试饮茶", "categoryId", subId,
                "price", 16, "stock", 8, "sales", 999, "rating", 1, "usage", "按包装冲泡", "origin", "杭州"));
        long id = product.get("id").asLong();
        assertThat(product.get("sales").asInt()).isZero();
        assertThat(product.get("rating").decimalValue()).isEqualByComparingTo("5.00");
        assertThat(product.get("usage").asText()).isEqualTo("按包装冲泡");
        assertThat(read("/api/goods/list?categoryId=1", null).get("total").asInt()).isEqualTo(6);
        ok(put("/api/admin/category/update"), token, Map.of("id", subId, "name", "新茶分类"));
        assertThat(read("/api/goods/detail/" + id, null).get("categoryName").asText()).isEqualTo("新茶分类");
        error(400, post("/api/admin/purchase/add"), token, Map.of("goodsId", id, "quantity", -5, "unitPrice", 5));
        var purchase = ok(post("/api/admin/purchase/add"), token, Map.of("goodsId", id, "quantity", 8,
                "unitPrice", new BigDecimal("5.50"), "totalPrice", 0, "goodsName", "错误商品名", "supplier", "门店"));
        assertThat(purchase.get("totalPrice").decimalValue()).isEqualByComparingTo("44.00");
        assertThat(purchase.get("goodsName").asText()).isEqualTo("试饮茶");
        assertThat(stock(id)).isEqualTo(16);
        ok(put("/api/admin/goods/update"), token, Map.of("id", id, "stock", 8, "description", "新描述"));
        assertThat(stock(id)).isEqualTo(16);
        buy(login("user"), id, 2, 1);
        ok(put("/api/admin/goods/update"), token, Map.of("id", id, "stock", 16, "name", "新茶"));
        assertThat(stock(id)).isEqualTo(14);
        assertThat(read("/api/goods/detail/" + id, null).get("name").asText()).isEqualTo("新茶");
        assertThat(read("/api/admin/purchase/list", token).get("total").asInt()).isEqualTo(5);
        error(409, delete("/api/admin/goods/delete/" + id), token, null);
        error(400, put("/api/admin/goods/update"), token, Map.of("id", id, "stock", -1));
    }

    @Test
    void tiedPurchaseDatesArePagedByDescendingId() throws Exception {
        String token = login("goodsadmin");
        db.update("UPDATE purchase SET create_time='2026-01-01 12:00:00'");
        var ids = db.queryForList("SELECT id FROM purchase ORDER BY id DESC", Long.class);
        for (int i = 0; i < ids.size(); i++) {
            var page = read("/api/admin/purchase/list?pageSize=1&pageNum=" + (i + 1), token);
            assertThat(page.at("/list/0/id").asLong()).isEqualTo(ids.get(i));
        }
    }

    @Test
    void permissionTreeRejectsMissingParentsSelfAndDescendants() throws Exception {
        String token = login("admin"), path = "/api/admin/permission/";
        error(400, post(path + "add"), token, Map.of("name", "子权限", "code", "child", "parentId", 9999));
        long child = ok(post(path + "add"), token, Map.of("name", "子权限", "code", "child", "parentId", 2))
                .get("id").asLong();
        for (long parent : List.of(9999L, 1L, 2L, child)) {
            error(400, put(path + "update"), token,
                    Map.of("id", 1, "name", "后台管理", "code", "admin", "parentId", parent));
        }
        error(409, delete(path + "delete/2"), token, null);
        ok(put(path + "update"), token, Map.of("id", child, "name", "子权限", "code", "child", "parentId", 0));
        assertThat(db.queryForObject("SELECT parent_id FROM permission WHERE id=1", Long.class)).isZero();
    }

    @Test
    void favoritesArePerUserAndAddressUpdatesDoNotTransferOwnership() throws Exception {
        String user = login("user"), other = login("admin");
        assertThat(ok(post("/api/favorite/toggle/4"), user, null).asBoolean()).isTrue();
        assertThat(read("/api/favorite/check/4", user).asBoolean()).isTrue();
        assertThat(read("/api/favorite/check/4", other).asBoolean()).isFalse();
        assertThat(read("/api/favorite/list", user).at("/0/id").asLong()).isEqualTo(4);
        assertThat(ok(post("/api/favorite/toggle/4"), user, null).asBoolean()).isFalse();
        assertThat(read("/api/favorite/list", user)).isEmpty();
        error(404, post("/api/favorite/toggle/9999"), user, null);
        long addressId = address(user);
        ok(put("/api/address/default/" + addressId), user, null);
        ok(put("/api/address/update"), user, Map.of("id", addressId, "receiverName", "王五", "userId", 1));
        var row = read("/api/address/detail/" + addressId, user);
        assertThat(row.get("receiverName").asText()).isEqualTo("王五");
        assertThat(row.get("userId").asLong()).isEqualTo(4);
        assertThat(read("/api/address/detail/1", user).get("isDefault").asInt()).isZero();
        ok(delete("/api/address/delete/" + addressId), user, null);
        assertThat(read("/api/address/detail/1", user).get("isDefault").asInt()).isOne();
    }

    @Test
    void uploadIsAuthenticatedChecksHeadersAndExposesOnlyGeneratedNames() throws Exception {
        byte[] png = Base64.getDecoder().decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jRZkAAAAASUVORK5CYII=");
        var file = new MockMultipartFile("file", "../../a.PNG", "image/png", png);
        String token = login("user");
        String path = "/api/upload/image";
        error(401, multipart(path).file(file), null, null);
        error(400, multipart(path).file(new MockMultipartFile("file", "p.html", "text/html", png)), token, null);
        error(400, multipart(path).file(new MockMultipartFile("file", "p.jpg", "image/jpeg", png)), token, null);
        error(413, multipart(path).file(new MockMultipartFile("file", "big.png", "image/png",
                new byte[5 * 1024 * 1024 + 1])), token, null);
        String url = ok(multipart(path).file(file), token, null).get("url").asText();
        assertThat(url).matches("/uploads/[a-f0-9-]{36}\\.png");
        Path saved = Path.of("target", "test-uploads", url.substring(url.lastIndexOf('/') + 1));
        try {
            assertThat(Files.readAllBytes(saved)).containsExactly(png);
            mvc.perform(get(url)).andExpect(status().isOk()).andExpect(content().bytes(png));
        } finally {
            Files.deleteIfExists(saved);
        }
    }

    @Test
    void csvHasUtf8BomFilteredRowsAndEscapedFormulaCells() throws Exception {
        String admin = login("orderadmin");
        db.update("UPDATE `order` SET remark=? WHERE id=8", "=1+1,\"quoted\"");
        byte[] bytes = call(get("/api/admin/order/export?status=0"), admin, null)
                .andExpect(status().isOk()).andExpect(header().exists("Content-Disposition"))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(bytes).startsWith((byte) 0xef, (byte) 0xbb, (byte) 0xbf);
        String csv = new String(bytes, StandardCharsets.UTF_8);
        assertThat(csv).contains("订单号", "待付款", "张三", "'=1+1,\"\"quoted\"\"").doesNotContain("已取消");
        assertThat(csv.lines().count()).isEqualTo(2);
    }

    @Test
    void adminContentRoleAndPermissionCrudHasValidDefaults() throws Exception {
        String token = login("admin");
        long role = ok(post("/api/admin/role/add"), token, Map.of("name", "客服", "code", "support")).get("id").asLong();
        long perm = ok(post("/api/admin/permission/add"), token,
                Map.of("name", "咨询", "code", "support:view", "parentId", 1)).get("id").asLong();
        ok(post("/api/admin/role/assignPermission"), token, Map.of("roleId", role, "permissionIds", List.of(1, perm)));
        assertThat(read("/api/admin/permission/role/" + role, token)).hasSize(2);
        ok(put("/api/admin/role/update"), token, Map.of("id", role, "name", "客服组", "code", "support"));
        ok(put("/api/admin/permission/update"), token, Map.of("id", perm, "name", "咨询管理", "code", "support:view"));
        ok(delete("/api/admin/permission/delete/" + perm), token, null);
        ok(delete("/api/admin/role/delete/" + role), token, null);
        long banner = ok(post("/api/admin/banner/add"), token, Map.of("image", "/images/a.png")).get("id").asLong();
        long notice = ok(post("/api/admin/notice/add"), token, Map.of("title", "测试公告")).get("id").asLong();
        assertThat(read("/api/banner/list", null)).hasSize(4);
        assertThat(read("/api/notice/list", null)).hasSize(4);
        ok(put("/api/admin/banner/update"), token, Map.of("id", banner, "image", "/images/b.png", "status", 0));
        ok(put("/api/admin/notice/update"), token, Map.of("id", notice, "title", "编辑后", "status", 0));
        assertThat(read("/api/banner/list", null)).hasSize(3);
        assertThat(read("/api/notice/list", null)).hasSize(3);
        ok(delete("/api/admin/banner/delete/" + banner), token, null);
        ok(delete("/api/admin/notice/delete/" + notice), token, null);
    }
}
