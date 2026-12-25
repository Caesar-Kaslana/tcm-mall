package com.tcmmall.service.ai;

import com.tcmmall.entity.Goods;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.StringJoiner;

@Component
public class LocalAdvisor {
    public String answer(CatalogRetrieval.Match match, String disclaimer) {
        StringJoiner sections = new StringJoiner("\n\n");
        if (match.urgent()) {
            return "**请优先就医**\n\n" + match.guidance().get(0) + "\n\n> " + disclaimer;
        }
        if (!match.policies().isEmpty()) {
            sections.add("### 商城服务\n" + bullets(match.policies()));
        }
        if (!match.items().isEmpty() || !match.guidance().isEmpty() || match.policies().isEmpty()) {
            String thinking = match.guidance().isEmpty()
                    ? "可先比较产地、配料、规格和使用方式。仅凭简短描述无法确定体质或诊断疾病。"
                    : String.join("\n", match.guidance());
            sections.add("### 【辨证/调理思路】\n" + thinking);
            StringBuilder products = new StringBuilder("### 【推荐好物与用法】");
            StringBuilder safety = new StringBuilder("### 【注意事项与禁忌】");
            if (match.items().isEmpty()) {
                products.append("\n暂未找到匹配的在售现货。可以告诉我想了解的药材名称、使用场景或偏好的茶饮。");
                safety.append("\n不要自行配伍或调整药物剂量。");
            }
            for (Goods item : match.items()) {
                String name = display(item.getName());
                products.append("\n\n- **").append(name).append("**（¥").append(item.getPrice().toPlainString())
                        .append("，").append(display(item.getSpec())).append("，库存 ").append(item.getStock())
                        .append("）\n  - 产地与性味归经：").append(display(item.getOrigin())).append("，")
                        .append(display(item.getNature())).append("\n  - 功效说明：").append(display(item.getEffect()))
                        .append("\n  - 用法用量：").append(display(item.getUsage()));
                safety.append("\n- **").append(name).append("**：").append(display(item.getContraindication()));
            }
            sections.add(products.toString());
            sections.add(safety.toString());
        }
        sections.add("### 【温馨提示】\n" + (match.items().isEmpty() ? "" :
                "孕期、哺乳期、儿童、慢性病患者或正在服药者，选用前请先咨询医师或药师。症状持续或加重时请及时就医。\n\n")
                + "> " + disclaimer);
        return sections.toString();
    }

    private String bullets(List<String> rules) {
        return "- " + String.join("\n- ", rules);
    }

    private String display(String text) {
        if (!StringUtils.hasText(text)) return "详情请核对商品说明";
        return text.strip().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("[", "\\[").replace("]", "\\]").replace("\n", " ");
    }
}
