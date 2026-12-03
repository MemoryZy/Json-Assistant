package cn.memoryzy.json.toolwindow;

import cn.memoryzy.json.action.notification.DonateAction;
import cn.memoryzy.json.action.toolwindow.FloatingWindowAction;
import cn.memoryzy.json.bundle.JsonAssistantBundle;
import cn.memoryzy.json.constant.ToolWindowConstant;
import cn.memoryzy.json.model.wrapper.JsonWrapper;
import cn.memoryzy.json.ui.JsonTableToolWindowComponentProvider;
import cn.memoryzy.json.util.ToolWindowUtil;
import com.intellij.openapi.Disposable;
import com.intellij.openapi.actionSystem.Separator;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowAnchor;
import com.intellij.openapi.wm.ToolWindowManager;
import com.intellij.openapi.wm.ex.ToolWindowEx;
import com.intellij.tools.SimpleActionGroup;
import com.intellij.ui.content.Content;
import com.intellij.ui.content.ContentFactory;
import com.intellij.ui.content.ContentManager;
import icons.JsonAssistantIcons;
import org.jetbrains.annotations.NotNull;

/**
 * 管理表格（横向表格）工具窗口的行为。
 * <p>
 * 该窗口停靠在底部，便于展示列数较多的横向表格；每次展示都会新开一个可关闭的标签页，
 * 关闭最后一个标签页后窗口自动隐藏。
 *
 * @author Memory
 * @since 2025/12/1
 */
@Service(Service.Level.PROJECT)
public final class JsonTableToolWindowManager implements Disposable {

    private final Project project;
    private final ToolWindow toolWindow;

    public JsonTableToolWindowManager(Project project) {
        this.project = project;
        this.toolWindow = createToolWindow(project);
    }

    public static JsonTableToolWindowManager getInstance(@NotNull Project project) {
        return project.getService(JsonTableToolWindowManager.class);
    }

    /**
     * 在底部工具窗口中展示表格
     *
     * @param jsonWrapper JSON 对象
     */
    public void showTable(JsonWrapper jsonWrapper) {
        if (null == jsonWrapper) return;

        // 为其分配一个标签页，用于展示
        JsonTableToolWindowComponentProvider provider = new JsonTableToolWindowComponentProvider(jsonWrapper);

        // 创建标签页
        ContentFactory contentFactory = ContentFactory.SERVICE.getInstance();
        ContentManager contentManager = toolWindow.getContentManager();
        String displayName = ToolWindowUtil.generateTagName(contentManager,
                JsonAssistantBundle.messageOnSystem("toolwindow.table.name"));

        Content content = contentFactory.createContent(provider.createComponent(), displayName, false);
        content.setCloseable(true);
        content.setPreferredFocusableComponent(provider.getPreferredFocusedComponent());
        content.setDisposer(ToolWindowUtil.createAuxWindowContentDisposer(project, toolWindow));
        contentManager.addContent(content, contentManager.getContentCount());
        contentManager.setSelectedContent(content, true);

        // 展示
        show();
    }

    @SuppressWarnings("deprecation")
    private ToolWindow createToolWindow(Project project) {
        ToolWindowManager windowManager = ToolWindowManager.getInstance(project);
        ToolWindow toolWindow = windowManager.getToolWindow(ToolWindowConstant.Table.TABLE_TOOLWINDOW_ID);
        if (null == toolWindow) {
            // 这里的parentDisposable无效
            toolWindow = windowManager.registerToolWindow(
                    ToolWindowConstant.Table.TABLE_TOOLWINDOW_ID,
                    true,
                    ToolWindowAnchor.BOTTOM,
                    this,
                    true,
                    false);
        }

        String title = JsonAssistantBundle.message("toolwindow.table.name");
        toolWindow.setTitle(title);
        toolWindow.setStripeTitle(title);
        toolWindow.setIcon(JsonAssistantIcons.ToolWindow.GRID);
        registerAction((ToolWindowEx) toolWindow);
        return toolWindow;
    }

    private void registerAction(ToolWindowEx toolWindow) {
        // 右键弹出菜单
        SimpleActionGroup group = new SimpleActionGroup();
        group.add(Separator.create());
        group.add(new FloatingWindowAction(toolWindow));
        group.add(Separator.create());
        group.add(new DonateAction(JsonAssistantBundle.messageOnSystem("action.donate.text")));
        group.add(Separator.create());
        toolWindow.setAdditionalGearActions(group);
    }

    private void show() {
        if (!toolWindow.isAvailable()) {
            toolWindow.setAvailable(true);
        }
        toolWindow.show();
    }

    public Project getProject() {
        return project;
    }

    public ToolWindow getToolWindow() {
        return toolWindow;
    }

    @Override
    public void dispose() {
    }
}
