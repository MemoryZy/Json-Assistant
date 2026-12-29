package cn.memoryzy.json.model.query;

import cn.hutool.core.util.StrUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 查询语法模板
 * <p>
 * 语法示例中可以声明占位符，书写格式为 <code>{#名称:默认值#}</code>：
 * <ul>
 *     <li>展示时渲染为 IDEA 实时模板风格的 <code>$名称$</code></li>
 *     <li>填入输入框时使用默认值，从而保证表达式开箱即可执行</li>
 * </ul>
 *
 * @author Memory
 * @since 2026/12/6
 */
public class QuerySyntaxTemplate {

    /**
     * 占位符匹配：{#名称#} 或 {#名称:默认值#}
     */
    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\{#([A-Za-z0-9_]+)(?::([^#]*))?#}");

    /**
     * 展示文本（占位符渲染为 $名称$）
     */
    private final String displayText;

    /**
     * 实际填充文本（占位符替换为默认值）
     */
    private final String plainText;

    /**
     * 占位符列表（偏移量基于实际填充文本）
     */
    private final List<Placeholder> placeholders;

    private QuerySyntaxTemplate(String raw) {
        this.placeholders = new ArrayList<>();
        StringBuilder display = new StringBuilder();
        StringBuilder plain = new StringBuilder();

        Matcher matcher = PLACEHOLDER_PATTERN.matcher(raw);
        int last = 0;
        while (matcher.find()) {
            String literal = raw.substring(last, matcher.start());
            display.append(literal);
            plain.append(literal);

            String name = matcher.group(1);
            String defaultValue = StrUtil.emptyToDefault(matcher.group(2), name);
            display.append('$').append(name).append('$');

            int start = plain.length();
            plain.append(defaultValue);
            placeholders.add(new Placeholder(name, start, plain.length()));

            last = matcher.end();
        }

        String tail = raw.substring(last);
        display.append(tail);
        plain.append(tail);

        this.displayText = display.toString();
        this.plainText = plain.toString();
    }

    public static QuerySyntaxTemplate of(String raw) {
        return new QuerySyntaxTemplate(raw);
    }

    public String getDisplayText() {
        return displayText;
    }

    public String getPlainText() {
        return plainText;
    }

    public List<Placeholder> getPlaceholders() {
        return placeholders;
    }

    public boolean hasPlaceholders() {
        return !placeholders.isEmpty();
    }

    /**
     * 一个占位符：名称、在填充文本中的起止位置
     */
    public static final class Placeholder {

        private final String name;
        private final int start;
        private final int end;

        private Placeholder(String name, int start, int end) {
            this.name = name;
            this.start = start;
            this.end = end;
        }

        public String getName() {
            return name;
        }

        public int getStart() {
            return start;
        }

        public int getEnd() {
            return end;
        }
    }
}
