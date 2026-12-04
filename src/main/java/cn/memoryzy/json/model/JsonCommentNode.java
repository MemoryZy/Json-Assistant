package cn.memoryzy.json.model;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Json 注释节点：描述某一个 Java 类（或类中某个字段）对应的注释信息。
 * <p>
 * 根节点表示一个类：{@link #comments} 保存该类各字段的注释（键为 Json 中的键名），
 * {@link #objectFields} 保存嵌套对象的注释节点，{@link #listFields} 保存集合/数组中元素对象的注释节点。
 * 结构与 Json 的层级一一对应，填充注释时按同样的路径逐层下钻。
 *
 * @author Memory
 * @since 2025/12/3
 */
public class JsonCommentNode {

    /**
     * 字段键名 → 注释
     */
    private final Map<String, String> comments = new LinkedHashMap<>();

    /**
     * 字段键名 → 嵌套对象的注释节点
     */
    private final Map<String, JsonCommentNode> objectFields = new LinkedHashMap<>();

    /**
     * 字段键名 → 集合/数组元素的注释节点
     */
    private final Map<String, JsonCommentNode> listFields = new LinkedHashMap<>();

    public void addComment(String key, String comment) {
        comments.put(key, comment);
    }

    public void addObjectField(String key, JsonCommentNode node) {
        objectFields.put(key, node);
    }

    public void addListField(String key, JsonCommentNode node) {
        listFields.put(key, node);
    }

    public Map<String, String> getComments() {
        return comments;
    }

    public Map<String, JsonCommentNode> getObjectFields() {
        return objectFields;
    }

    public Map<String, JsonCommentNode> getListFields() {
        return listFields;
    }

    /**
     * 是否没有任何可填充的注释
     */
    public boolean isEmpty() {
        return comments.isEmpty() && objectFields.isEmpty() && listFields.isEmpty();
    }
}
