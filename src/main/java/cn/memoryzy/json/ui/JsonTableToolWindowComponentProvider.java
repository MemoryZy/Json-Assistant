package cn.memoryzy.json.ui;

import cn.memoryzy.json.model.wrapper.JsonWrapper;
import com.intellij.openapi.ui.SimpleToolWindowPanel;

import javax.swing.*;

/**
 * 底部表格工具窗口的组件提供者
 *
 * @author Memory
 * @since 2025/12/1
 */
public class JsonTableToolWindowComponentProvider {

    private final JsonGridComponentProvider provider;

    /**
     * 构造器
     *
     * @param wrapper JSON对象
     */
    public JsonTableToolWindowComponentProvider(JsonWrapper wrapper) {
        this.provider = new JsonGridComponentProvider(wrapper);
    }

    public JComponent createComponent() {
        SimpleToolWindowPanel panel = new SimpleToolWindowPanel(false, false);
        panel.setContent(provider.getTableComponent());
        return panel;
    }

    public JComponent getPreferredFocusedComponent() {
        return provider.getTable();
    }

    public JsonGridComponentProvider getProvider() {
        return provider;
    }
}
