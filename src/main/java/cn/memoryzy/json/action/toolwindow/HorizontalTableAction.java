package cn.memoryzy.json.action.toolwindow;

import cn.memoryzy.json.bundle.JsonAssistantBundle;
import cn.memoryzy.json.model.wrapper.JsonWrapper;
import cn.memoryzy.json.toolwindow.JsonTableToolWindowManager;
import cn.memoryzy.json.ui.panel.CombineCardLayout;
import cn.memoryzy.json.ui.panel.JsonAssistantToolWindowPanel;
import cn.memoryzy.json.util.ToolWindowUtil;
import cn.memoryzy.json.util.UIUtils;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.Presentation;
import com.intellij.openapi.actionSystem.UpdateInBackground;
import com.intellij.openapi.project.DumbAwareAction;
import com.intellij.openapi.wm.ex.ToolWindowEx;
import com.intellij.ui.content.Content;
import icons.JsonAssistantIcons;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * 将表格卡片中的内容切换到底部的横向表格窗口中展示。
 * <p>
 * 该操作仅在主窗口处于表格卡片时可见，位置紧邻“切换回编辑器”按钮。
 *
 * @author Memory
 * @since 2025/12/1
 */
public class HorizontalTableAction extends DumbAwareAction implements UpdateInBackground {

    private final ToolWindowEx toolWindow;

    public HorizontalTableAction(ToolWindowEx toolWindow) {
        super();
        this.toolWindow = toolWindow;
        setEnabledInModalContext(true);
        Presentation presentation = getTemplatePresentation();
        presentation.setText(JsonAssistantBundle.messageOnSystem("action.horizontal.table.text"));
        presentation.setDescription(JsonAssistantBundle.messageOnSystem("action.horizontal.table.description"));
        presentation.setIcon(JsonAssistantIcons.ToolWindow.GRID);
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Content selectedContent = ToolWindowUtil.getSelectedContent(toolWindow);
        JsonAssistantToolWindowPanel panel = ToolWindowUtil.getPanelOnContent(selectedContent);
        if (null == panel || null == getEventProject(e)) {
            return;
        }

        // 表格卡片中所展示的 JSON，可能只是文档中的某个子节点，因此不能重新解析编辑器文本
        JsonWrapper wrapper = panel.getGridWrapper();
        if (null == wrapper) {
            return;
        }

        JsonTableToolWindowManager.getInstance(getEventProject(e)).showTable(wrapper);

        // 表格已转移至底部窗口，主窗口回到编辑器视图
        panel.switchToCard(null, null, UIUtils.JSON_EDITOR_CARD_NAME);
    }

    @Override
    public void update(@NotNull AnActionEvent e) {
        // 只有当前处于表格视图才允许切换
        Content selectedContent = ToolWindowUtil.getSelectedContent(toolWindow);
        CombineCardLayout cardLayout = Optional.ofNullable(ToolWindowUtil.getPanelOnContent(selectedContent))
                .map(JsonAssistantToolWindowPanel::getCardLayout)
                .orElse(null);

        boolean enabled = null != getEventProject(e) && null != cardLayout && cardLayout.isGridView();
        e.getPresentation().setEnabledAndVisible(enabled);
    }
}
