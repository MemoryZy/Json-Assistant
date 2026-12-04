package cn.memoryzy.json.action.extend;

import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.StrUtil;
import cn.memoryzy.json.bundle.JsonAssistantBundle;
import cn.memoryzy.json.constant.FileTypeHolder;
import cn.memoryzy.json.constant.PluginConstant;
import cn.memoryzy.json.model.JsonCommentNode;
import cn.memoryzy.json.model.wrapper.ArrayWrapper;
import cn.memoryzy.json.model.wrapper.JsonWrapper;
import cn.memoryzy.json.model.wrapper.ObjectWrapper;
import cn.memoryzy.json.service.persistent.SerializationSettings;
import cn.memoryzy.json.util.JavaUtil;
import cn.memoryzy.json.util.Json5Util;
import cn.memoryzy.json.util.JsonUtil;
import cn.memoryzy.json.util.Notifications;
import cn.memoryzy.json.util.PlatformUtil;
import cn.memoryzy.json.util.ToolWindowUtil;
import com.intellij.ide.util.ClassFilter;
import com.intellij.ide.util.TreeClassChooser;
import com.intellij.ide.util.TreeClassChooserFactory;
import com.intellij.notification.NotificationType;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.actionSystem.Presentation;
import com.intellij.openapi.actionSystem.UpdateInBackground;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiClass;
import com.intellij.psi.search.GlobalSearchScope;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

/**
 * 选择项目中的 Java 类，用类字段上的 Javadoc / Swagger 注解注释填充到当前编辑器的 Json 中。
 * <p>
 * 只补充注释，不改动 Json 原有的键值数据；结果以 JSON5（带 // 注释）的形式在新的工具窗口标签页中展示，
 * 当前编辑器中的原文保持不变。
 *
 * @author Memory
 * @since 2025/5/20
 */
public class FillJsonCommentFromClassAction extends AnAction implements UpdateInBackground {

    private static final ClassFilter FILTER = el -> ArrayUtil.isNotEmpty(JavaUtil.getNonStaticFields(el));

    public FillJsonCommentFromClassAction() {
        super();
        setEnabledInModalContext(true);
        Presentation presentation = getTemplatePresentation();
        presentation.setText(JsonAssistantBundle.message("action.fillJsonCommentFromClass.text"));
        presentation.setDescription(JsonAssistantBundle.messageOnSystem("action.fillJsonCommentFromClass.description"));
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Project project = getEventProject(e);
        DataContext dataContext = e.getDataContext();
        if (null == project) return;

        Editor editor = PlatformUtil.getEditor(dataContext);
        if (null == editor) return;

        // 只处理编辑器中的整段文本，选中片段不作为解析目标
        String text = editor.getDocument().getText();
        boolean isJson = JsonUtil.isJson(text);
        JsonWrapper wrapper = isJson ? JsonUtil.parse(text) : Json5Util.parseWithComment(text);
        if (null == wrapper) {
            Notifications.showNotification(
                    JsonAssistantBundle.messageOnSystem("notification.fillComment.invalidJson"),
                    NotificationType.WARNING, project);
            return;
        }

        // 选择类
        PsiClass selected = chooseClass(project);
        if (null == selected) return;

        // 构建注释树
        JsonCommentNode commentNode = JavaUtil.buildCommentNode(selected,
                SerializationSettings.getInstance().getSerializationState());
        if (commentNode.isEmpty()) {
            Notifications.showNotification(
                    JsonAssistantBundle.messageOnSystem("notification.fillComment.noComment"),
                    NotificationType.INFORMATION, project);
            return;
        }

        // 填充注释：仅操作注释元数据，键值保持不变
        if (wrapper instanceof ObjectWrapper) {
            fillComments((ObjectWrapper) wrapper, commentNode);
        } else if (wrapper instanceof ArrayWrapper) {
            // 根节点是数组时，数组元素即类的实例
            for (Object item : (ArrayWrapper) wrapper) {
                if (item instanceof ObjectWrapper) {
                    fillComments((ObjectWrapper) item, commentNode);
                }
            }
        }

        // 带注释的结果需要以 Json5 形式展示
        String result = Json5Util.formatJson5WithDoubleQuote(wrapper);
        if (StrUtil.isBlank(result)) return;

        // 展示在新标签页中，原编辑器内容不受影响
        ToolWindowUtil.addNewContentWithEditorContentIfNeeded(project, result, FileTypeHolder.JSON5, null);
    }

    /**
     * 弹出类选择器
     */
    private PsiClass chooseClass(Project project) {
        TreeClassChooserFactory factory = TreeClassChooserFactory.getInstance(project);
        TreeClassChooser chooser = factory.createWithInnerClassesScopeChooser(
                JsonAssistantBundle.messageOnSystem("dialog.chooser.class.title"),
                GlobalSearchScope.projectScope(project),
                FILTER,
                null);
        // 展示
        chooser.showDialog();
        // 选择
        return chooser.getSelected();
    }

    /**
     * 递归填充注释：已有注释优先保留，只补充缺失的部分
     *
     * @param object      Json 对象
     * @param commentNode 对应的注释节点
     */
    private void fillComments(ObjectWrapper object, JsonCommentNode commentNode) {
        // 合并已有注释（Json5 中的注释保存在特殊键中）
        Map<String, String> comments = new HashMap<>();
        Map<?, ?> existingComments = Json5Util.getCommentsMap(object);
        if (null != existingComments) {
            for (Map.Entry<?, ?> entry : existingComments.entrySet()) {
                if (null != entry.getKey() && null != entry.getValue()) {
                    comments.put(String.valueOf(entry.getKey()), String.valueOf(entry.getValue()));
                }
            }
        }

        for (Map.Entry<String, String> entry : commentNode.getComments().entrySet()) {
            comments.putIfAbsent(entry.getKey(), entry.getValue());
        }

        if (!comments.isEmpty()) {
            object.put(PluginConstant.COMMENT_KEY, comments);
        }

        // 嵌套对象
        for (Map.Entry<String, JsonCommentNode> entry : commentNode.getObjectFields().entrySet()) {
            Object value = object.get(entry.getKey());
            if (value instanceof ObjectWrapper) {
                fillComments((ObjectWrapper) value, entry.getValue());
            }
        }

        // 集合/数组中的元素对象
        for (Map.Entry<String, JsonCommentNode> entry : commentNode.getListFields().entrySet()) {
            Object value = object.get(entry.getKey());
            if (value instanceof ArrayWrapper) {
                for (Object item : (ArrayWrapper) value) {
                    if (item instanceof ObjectWrapper) {
                        fillComments((ObjectWrapper) item, entry.getValue());
                    }
                }
            }
        }
    }

    @Override
    public void update(@NotNull AnActionEvent e) {
        Project project = getEventProject(e);
        e.getPresentation().setEnabledAndVisible(
                null != project && PlatformUtil.hasJavaEnvironment(project));
    }
}

