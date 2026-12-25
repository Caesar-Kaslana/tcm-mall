package com.tcmmall.service.ai;

import com.tcmmall.dto.AiChat;
import com.tcmmall.entity.Goods;
import com.tcmmall.mapper.GoodsMapper;
import com.tcmmall.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class CatalogRetrieval {
    private final GoodsMapper goods;
    private static final Pattern WORD = Pattern.compile("[\\p{IsHan}a-z0-9]{2,}");
    private static final String DELIVERY = "单笔商品金额满" + OrderService.FREE_SHIPPING.intValue()
            + "元包邮，未满收取" + OrderService.SHIPPING_FEE.intValue() + "元运费。按结算时的商品现价计算。";
    private static final String ORDERING = "注册并登录后添加收货地址，可选中购物车商品结算，也可在商品页立即购买。"
            + "待付款订单可取消，支持微信、支付宝和余额模拟支付，不会发生真实扣款。";
    private static final String AFTER_SALES = "待发货、待收货或已完成的订单可在我的订单中填写原因申请退款。"
            + "审核通过后订单显示已退款，拒绝则恢复申请前状态。未付款请直接取消。";
    private static final String SHIPPING = "支付后等待商家发货。发货后可在订单详情查看物流单号，收到商品后确认收货并评价。";

    private record Intent(String signals, String products, String guidance) {
        boolean matches(String text) {
            return containsAny(text, signals);
        }
    }

    private static final List<Intent> INTENTS = List.of(
            new Intent("熬夜|护眼|干涩|眼干|眼睛干|用眼|明目|视疲劳|看屏幕|眼疲劳",
                    "枸杞|菊花", "长时间看屏幕后眼睛干涩，可以先安排用眼间歇，尽量规律作息。选购时可比较单味枸杞与花茶的配料。"),
            new Intent("疲劳|乏力|疲倦|补气|气虚|没力气|容易累|没精神|体力差|疲惫",
                    "黄芪|人参|野山参", "乏力可能有多种原因，不能仅凭疲劳判断气虚。先留意睡眠、饮食和持续时间，补益类药材请先辨证。"),
            new Intent("手脚冰凉|手脚凉|怕冷|痛经|宫寒|补血|气血|经期|手脚发冷|畏寒",
                    "当归|四物汤|艾灸", "怕冷或经期不适需区分具体原因。保暖和规律作息可作为日常习惯，药材和外用器具应分别了解禁忌。"),
            new Intent("湿气|水肿|脾胃|痰湿|祛湿|去湿|健脾|腹胀|消化|浮肿",
                    "薏米|陈皮|祛湿茶|芡实", "关注饮食规律与活动量。可对比谷物茶和陈皮的配料，出现水肿应先就医查明原因。"),
            new Intent("肩颈|肩膀|颈椎|脖子|酸痛|低头族|落枕|久坐|按摩器|按摩仪",
                    "颈椎按摩器|按摩仪|艾灸仪", "久坐或低头后先调整姿势，安排适当休息。突发疼痛或外伤时不要自行强力按摩。"),
            new Intent("送礼|礼物|长辈|父母|老人|礼盒|活血化瘀|三七粉",
                    "野山参|三七|陈皮", "送礼可以先了解收礼人的喜好、过敏史和用药情况。礼盒便于保存，药材是否适用仍需专业判断。"),
            new Intent("艾灸|艾柱|艾绒|蕲艾", "艾灸|艾柱", "可以比较控温设备与艾柱的使用环境、通风要求和安全说明。"),
            new Intent("睡不好|失眠|安神|睡眠", "安神", "睡眠情况与作息、压力等多种因素有关，持续失眠应咨询专业医师。")
    );

    public record Match(List<Goods> items, List<String> guidance, List<String> policies, boolean urgent) {}
    private record Scored(Goods item, int score) {}

    public Match retrieve(AiChat.Request request) {
        String text = request.message().toLowerCase(Locale.ROOT).strip();
        if (containsAny(text, "胸痛|呼吸困难|昏迷|大量出血|意识不清|突然失明")) {
            return new Match(List.of(), List.of("请立即联系当地急救服务，勿因选购商品延误就医。"), List.of(), true);
        }
        List<String> policies = policies(text);
        List<Intent> intents = matching(text);
        Set<String> terms = new LinkedHashSet<>();
        addKeywords(terms, intents);
        tokenize(text, terms);
        List<Goods> items = rank(terms, text, intents);
        if (items.isEmpty() && intents.isEmpty() && policies.isEmpty()) {
            // Resolve short follow-ups such as “那怎么用？” against recent user turns first.
            List<AiChat.Message> history = request.history();
            for (int i = history.size() - 1; i >= 0; i--) {
                AiChat.Message message = history.get(i);
                if (!"user".equals(message.role())) continue;
                String prior = message.content().toLowerCase(Locale.ROOT);
                intents = matching(prior);
                policies = policies(prior);
                terms.clear();
                addKeywords(terms, intents);
                tokenize(prior, terms);
                items = rank(terms, prior, intents);
                if (!items.isEmpty() || !policies.isEmpty() || !intents.isEmpty()) break;
            }
        }
        return new Match(items, intents.stream().limit(2).map(Intent::guidance).toList(), policies, false);
    }

    private List<Goods> rank(Set<String> words, String question, List<Intent> intents) {
        if (words.isEmpty()) return List.of();
        return goods.searchInStock(words).stream()
                .map(item -> new Scored(item, score(item, question, words, intents)))
                .filter(candidate -> candidate.score() > 0)
                .sorted(Comparator.comparingInt(Scored::score).reversed())
                .limit(3).map(Scored::item).toList();
    }

    private int score(Goods item, String question, Set<String> words, List<Intent> intents) {
        String name = item.getName().toLowerCase(Locale.ROOT);
        String metadata = String.join(" ", Objects.toString(item.getTags(), ""), Objects.toString(item.getOrigin(), ""),
                Objects.toString(item.getCategoryName(), ""), Objects.toString(item.getEffect(), "")).toLowerCase(Locale.ROOT);
        int score = question.contains(name) ? 1000 : 0;
        for (Intent intent : intents) {
            int priority = 90;
            for (String product : intent.products().split("\\|")) {
                if (name.contains(product)) {
                    score += priority;
                    break;
                }
                priority -= 10;
            }
        }
        for (String word : words) {
            if (name.contains(word)) score += question.contains(word) ? 30 : 6;
            else if (metadata.contains(word)) score += question.contains(word) ? 12 : 3;
            else if (Objects.toString(item.getDescription(), "").contains(word)) score++;
        }
        return score;
    }

    private void addKeywords(Set<String> words, List<Intent> intents) {
        for (Intent intent : intents) Collections.addAll(words, intent.products().split("\\|"));
    }

    private void tokenize(String text, Set<String> words) {
        Matcher matcher = WORD.matcher(text);
        while (matcher.find() && words.size() < 32) {
            String part = matcher.group();
            if (part.length() <= 12) words.add(part);
            for (int i = 0; i + 1 < part.length() && words.size() < 32; i++) {
                words.add(part.substring(i, i + 2));
            }
        }
    }

    private List<Intent> matching(String text) {
        return INTENTS.stream().filter(intent -> intent.matches(text)).toList();
    }

    private List<String> policies(String text) {
        List<String> results = new ArrayList<>();
        if (containsAny(text, "包邮|运费|邮费|配送费|免邮|快递费")) results.add(DELIVERY);
        if (containsAny(text, "下单|登录|注册|购物车|结算|付款|支付|购买|怎么买|地址|余额")) results.add(ORDERING);
        if (containsAny(text, "退款|退货|售后|取消|退钱")) results.add(AFTER_SALES);
        if (containsAny(text, "发货|收货|评价|物流|快递|配送|单号")) results.add(SHIPPING);
        return results;
    }

    private static boolean containsAny(String text, String choices) {
        return Arrays.stream(choices.split("\\|")).anyMatch(text::contains);
    }
}
