package cn.memoryzy.json.action.query;

import cn.hutool.core.util.StrUtil;
import cn.memoryzy.json.bundle.JsonAssistantBundle;
import cn.memoryzy.json.enums.JsonQueryLanguage;
import cn.memoryzy.json.model.query.QuerySyntaxTemplate;
import cn.memoryzy.json.service.persistent.state.QueryState;
import cn.memoryzy.json.ui.JsonQueryComponentProvider;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.Presentation;
import com.intellij.openapi.project.DumbAwareAction;
import com.intellij.openapi.ui.popup.JBPopup;
import com.intellij.openapi.ui.popup.JBPopupFactory;
import com.intellij.ui.ColoredListCellRenderer;
import com.intellij.ui.JBColor;
import com.intellij.ui.SimpleTextAttributes;
import icons.JsonAssistantIcons;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 展示当前查询语言（JSONPath / JMESPath）下高频使用的查询语法，
 * 选中后填入查询框并执行，语法中可编辑的部分以占位符形式高亮。
 *
 * @author Memory
 * @since 2026/12/6
 */
public class QuerySyntaxAction extends DumbAwareAction {

    /**
     * 展示文本中的占位符（$名称$）
     */
    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\$\\w+\\$");

    private static final SimpleTextAttributes PLACEHOLDER_ATTRIBUTES =
            new SimpleTextAttributes(SimpleTextAttributes.STYLE_BOLD, JBColor.BLUE);

    private final QueryState queryState;
    private final JsonQueryComponentProvider queryComponentProvider;

    public QuerySyntaxAction(QueryState queryState, JsonQueryComponentProvider queryComponentProvider) {
        super();
        this.queryState = queryState;
        this.queryComponentProvider = queryComponentProvider;
        setEnabledInModalContext(true);
        Presentation presentation = getTemplatePresentation();
        presentation.setText(JsonAssistantBundle.messageOnSystem("action.query.syntax.text"));
        presentation.setDescription(JsonAssistantBundle.messageOnSystem("action.query.syntax.description"));
        presentation.setIcon(JsonAssistantIcons.SHORTCUTS);
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        boolean jmesPath = JsonQueryLanguage.JMESPath == queryState.getQueryLanguage();
        List<SyntaxExample> examples = jmesPath ? jmesPathExamples() : jsonPathExamples();
        String languageName = jmesPath ? "JMESPath" : "JSONPath";

        JBPopup popup = JBPopupFactory.getInstance()
                .createPopupChooserBuilder(examples)
                .setTitle(JsonAssistantBundle.messageOnSystem("action.query.syntax.popup.title", languageName))
                .setRenderer(new SyntaxExampleRenderer())
                .setMovable(false)
                .setResizable(false)
                .setRequestFocus(true)
                .setItemChosenCallback(item -> queryComponentProvider.applyQueryExample(item.getTemplate()))
                .createPopup();

        Component source = (null == e.getInputEvent()) ? null : (Component) e.getInputEvent().getSource();
        if (null != source && source.isShowing()) {
            popup.showUnderneathOf(source);
        } else {
            popup.showInBestPositionFor(e.getDataContext());
        }
    }

    private List<SyntaxExample> jsonPathExamples() {
        List<SyntaxExample> examples = new ArrayList<>();
        // 数组取字段（最常用）
        examples.add(new SyntaxExample("$.{#list:data.list#}[*].{#key:name#}", "action.query.syntax.jsonpath.1"));
        examples.add(new SyntaxExample("$.{#list:data.list#}[*]['{#k1:name#}','{#k2:price#}']", "action.query.syntax.jsonpath.2"));
        // 条件过滤
        examples.add(new SyntaxExample("$.{#list:data.list#}[?(@.{#key:price#} < {#value:5000#})].{#out:name#}", "action.query.syntax.jsonpath.3"));
        examples.add(new SyntaxExample("$.{#list:data.list#}[?(@.{#key:status#} == '{#value:onSale#}')].{#out:name#}", "action.query.syntax.jsonpath.4"));
        examples.add(new SyntaxExample("$.{#list:data.list#}[?(@.price > {#min:4000#} && @.price < {#max:6000#})].{#out:name#}", "action.query.syntax.jsonpath.5"));
        examples.add(new SyntaxExample("$.{#list:data.list#}[?(@.{#key:tags#})].{#out:name#}", "action.query.syntax.jsonpath.6"));
        examples.add(new SyntaxExample("$.{#list:data.list#}[?(!@.{#key:stock#})].{#out:name#}", "action.query.syntax.jsonpath.7"));
        examples.add(new SyntaxExample("$.{#list:data.list#}[?(@.{#path:stock.count#} > {#value:0#})].{#out:name#}", "action.query.syntax.jsonpath.8"));
        examples.add(new SyntaxExample("$.{#list:data.list#}[?(@.{#key:status#} != '{#value:onSale#}')].{#out:name#}", "action.query.syntax.jsonpath.9"));
        examples.add(new SyntaxExample("$.{#list:data.list#}[?(@.{#key:name#} =~ /{#pattern:.*phone.*#}/i)].{#out:name#}", "action.query.syntax.jsonpath.10"));
        // 下标
        examples.add(new SyntaxExample("$.{#list:data.list#}[{#index:0#}]", "action.query.syntax.jsonpath.11"));
        examples.add(new SyntaxExample("$.{#list:data.list#}[-1]", "action.query.syntax.jsonpath.12"));
        examples.add(new SyntaxExample("$.{#list:data.list#}[{#i1:0#},{#i2:2#}]", "action.query.syntax.jsonpath.13"));
        examples.add(new SyntaxExample("$.{#list:data.list#}[{#from:0#}:{#to:2#}]", "action.query.syntax.jsonpath.14"));
        examples.add(new SyntaxExample("$.{#list:data.list#}[-{#count:2#}:]", "action.query.syntax.jsonpath.15"));
        // 递归与统计
        examples.add(new SyntaxExample("$..{#key:name#}", "action.query.syntax.jsonpath.16"));
        examples.add(new SyntaxExample("$..{#key:list#}.length()", "action.query.syntax.jsonpath.17"));
        examples.add(new SyntaxExample("$..{#key:price#}.max()", "action.query.syntax.jsonpath.18"));
        examples.add(new SyntaxExample("$.{#path:data.list[0]#}.keys()", "action.query.syntax.jsonpath.19"));
        examples.add(new SyntaxExample("$.{#list:data.list#}[*].{#key:tags#}[*]", "action.query.syntax.jsonpath.20"));
        examples.add(new SyntaxExample("$.{#list:data.list#}[*].{#key:tags#}[{#index:0#}]", "action.query.syntax.jsonpath.21"));
        examples.add(new SyntaxExample("$..*", "action.query.syntax.jsonpath.22"));
        return examples;
    }

    private List<SyntaxExample> jmesPathExamples() {
        List<SyntaxExample> examples = new ArrayList<>();
        // 数组取字段（最常用）
        examples.add(new SyntaxExample("{#list:data.list#}[*].{#key:name#}", "action.query.syntax.jmespath.1"));
        examples.add(new SyntaxExample("{#list:data.list#}[].{#key:name#}", "action.query.syntax.jmespath.2"));
        // 条件过滤
        examples.add(new SyntaxExample("{#list:data.list#}[?{#key:price#} > `{#value:5000#}`].{#out:name#}", "action.query.syntax.jmespath.3"));
        examples.add(new SyntaxExample("{#list:data.list#}[?{#key:status#} == '{#value:onSale#}'].{#out:name#}", "action.query.syntax.jmespath.4"));
        examples.add(new SyntaxExample("{#list:data.list#}[?{#key:status#} == '{#value:onSale#}' && {#key2:price#} < `{#max:5000#}`].{#out:name#}", "action.query.syntax.jmespath.5"));
        examples.add(new SyntaxExample("{#list:data.list#}[?{#key:tags#}].{#out:name#}", "action.query.syntax.jmespath.6"));
        examples.add(new SyntaxExample("{#list:data.list#}[?!{#key:stock#}].{#out:name#}", "action.query.syntax.jmespath.7"));
        examples.add(new SyntaxExample("{#list:data.list#}[?contains({#key:tags#}, '{#value:apple#}')].{#out:name#}", "action.query.syntax.jmespath.8"));
        examples.add(new SyntaxExample("{#list:data.list#}[?starts_with({#key:name#}, '{#value:i#}')].{#out:name#}", "action.query.syntax.jmespath.9"));
        // 对象构造
        examples.add(new SyntaxExample("{#list:data.list#}[*].{id: {#k1:id#}, name: {#k2:name#}}", "action.query.syntax.jmespath.10"));
        examples.add(new SyntaxExample("{#list:data.list#}[*].[{#k1:id#}, {#k2:name#}]", "action.query.syntax.jmespath.11"));
        // 下标
        examples.add(new SyntaxExample("{#list:data.list#}[{#index:0#}]", "action.query.syntax.jmespath.12"));
        examples.add(new SyntaxExample("{#list:data.list#}[-1]", "action.query.syntax.jmespath.13"));
        examples.add(new SyntaxExample("{#list:data.list#}[{#from:0#}:{#to:2#}]", "action.query.syntax.jmespath.14"));
        // 函数
        examples.add(new SyntaxExample("sort_by({#list:data.list#}, &{#key:price#})[].{#out:name#}", "action.query.syntax.jmespath.15"));
        examples.add(new SyntaxExample("max_by({#list:data.list#}, &{#key:price#}).{#out:name#}", "action.query.syntax.jmespath.16"));
        examples.add(new SyntaxExample("min_by({#list:data.list#}, &{#key:price#}).{#out:name#}", "action.query.syntax.jmespath.17"));
        examples.add(new SyntaxExample("length({#list:data.list#})", "action.query.syntax.jmespath.18"));
        examples.add(new SyntaxExample("{#list:data.list#}[*].{#key:tags#}[]", "action.query.syntax.jmespath.19"));
        examples.add(new SyntaxExample("keys({#obj:data#})", "action.query.syntax.jmespath.20"));
        examples.add(new SyntaxExample("join('{#sep:, #}', {#list:data.list#}[*].{#key:name#})", "action.query.syntax.jmespath.21"));
        examples.add(new SyntaxExample("{#list:data.list#}[*].{#key:price#} | sum(@)", "action.query.syntax.jmespath.22"));
        return examples;
    }

    /**
     * 一条语法示例：模板 + 用途说明
     */
    private static final class SyntaxExample {

        private final String template;
        private final String descriptionKey;

        private SyntaxExample(String template, String descriptionKey) {
            this.template = template;
            this.descriptionKey = descriptionKey;
        }

        public String getTemplate() {
            return template;
        }

        /**
         * 弹窗中展示的文本：占位符渲染为 $名称$
         */
        public String getDisplayText() {
            return QuerySyntaxTemplate.of(template).getDisplayText();
        }

        public String getDescription() {
            return JsonAssistantBundle.messageOnSystem(descriptionKey);
        }
    }

    private static final class SyntaxExampleRenderer extends ColoredListCellRenderer<SyntaxExample> {

        @Override
        protected void customizeCellRenderer(@NotNull JList<? extends SyntaxExample> list,
                                             SyntaxExample value,
                                             int index,
                                             boolean selected,
                                             boolean hasFocus) {
            String displayText = value.getDisplayText();
            Matcher matcher = PLACEHOLDER_PATTERN.matcher(displayText);
            int last = 0;
            while (matcher.find()) {
                if (matcher.start() > last) {
                    append(displayText.substring(last, matcher.start()), SimpleTextAttributes.REGULAR_ATTRIBUTES);
                }
                // 可编辑的占位符部分单独着色，便于识别
                append(matcher.group(), PLACEHOLDER_ATTRIBUTES);
                last = matcher.end();
            }
            if (last < displayText.length()) {
                append(displayText.substring(last), SimpleTextAttributes.REGULAR_ATTRIBUTES);
            }

            String description = value.getDescription();
            if (StrUtil.isNotBlank(description)) {
                append("    ", SimpleTextAttributes.REGULAR_ATTRIBUTES);
                append(description, SimpleTextAttributes.GRAYED_SMALL_ATTRIBUTES);
            }
        }
    }
}
