package cn.memoryzy.json.ui;

import cn.hutool.core.collection.CollUtil;
import cn.memoryzy.json.bundle.JsonAssistantBundle;
import cn.memoryzy.json.model.wrapper.ArrayWrapper;
import cn.memoryzy.json.model.wrapper.JsonWrapper;
import cn.memoryzy.json.model.wrapper.ObjectWrapper;
import cn.memoryzy.json.ui.component.ModernTable;
import cn.memoryzy.json.util.UIUtils;
import com.intellij.openapi.wm.IdeFocusManager;
import com.intellij.ui.ScrollPaneFactory;
import com.intellij.ui.table.JBTable;
import com.intellij.util.ui.JBUI;
import com.intellij.util.ui.UIUtil;
import com.intellij.util.ui.components.BorderLayoutPanel;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 表格化 JSON（Grid 视图）的组件提供者。
 * <p>
 * 对象展开为「序号 / 键 / 值」，数组展开为「序号 / 首元素的键…」；
 * 单元格保留原始值（字符串、数字、布尔、对象、数组）交给 {@link ModernTable} 渲染，以便按类型着色。
 *
 * @author Memory
 * @since 2025/5/21
 */
public class JsonGridComponentProvider {

    private ModernTable table;
    private BorderLayoutPanel tableComponent;

    public JsonGridComponentProvider(JsonWrapper wrapper) {
        init(wrapper);
    }

    private void init(JsonWrapper wrapper) {
        table = new ModernTable(createTableModel(wrapper));
        table.setKeyColumnIndex(isObject(wrapper) ? 1 : -1);
        table.setEmptyText(JsonAssistantBundle.messageOnSystem("grid.empty.text"));

        JScrollPane scrollPane = ScrollPaneFactory.createScrollPane(table);
        scrollPane.setBorder(JBUI.Borders.empty());

        tableComponent = new BorderLayoutPanel();
        tableComponent.setBackground(UIUtil.getPanelBackground());
        tableComponent.setBorder(JBUI.Borders.empty(10, 12, 12, 12));
        tableComponent.addToCenter(scrollPane);
    }

    private DefaultTableModel createTableModel(JsonWrapper wrapper) {
        if (null == wrapper) return new DefaultTableModel();

        return wrapper.isObject()
                // 如果是单独的对象，那么 列 1 就是键，列 2 就是值
                ? createObjectTable((ObjectWrapper) wrapper)
                // 如果是数组，那么就是多列，第一行作为标题
                : createArrayTable((ArrayWrapper) wrapper);
    }

    public void rebuildTable(JsonWrapper wrapper) {
        table.setModel(createTableModel(wrapper));
        table.setKeyColumnIndex(isObject(wrapper) ? 1 : -1);
        table.resizeColumns();
        UIUtils.repaintComponent(table);
    }

    private DefaultTableModel createObjectTable(ObjectWrapper wrapper) {
        String[] columns = {
                JsonAssistantBundle.messageOnSystem("grid.column.index"),
                JsonAssistantBundle.messageOnSystem("grid.column.key"),
                JsonAssistantBundle.messageOnSystem("grid.column.value")
        };
        DefaultTableModel tableModel = createDefaultModel(columns);

        int i = 0;
        for (Map.Entry<String, Object> entry : wrapper.entrySet()) {
            // 保留原始值，交给表格按类型渲染
            tableModel.addRow(new Object[]{i, entry.getKey(), entry.getValue()});
            i++;
        }

        return tableModel;
    }

    private DefaultTableModel createArrayTable(ArrayWrapper wrapper) {
        if (CollUtil.isEmpty(wrapper)) {
            return new DefaultTableModel();
        }

        // 统计对象
        List<ObjectWrapper> objs = wrapper.stream()
                .filter(el -> el instanceof ObjectWrapper)
                .map(el -> (ObjectWrapper) el)
                .collect(Collectors.toList());

        String indexColumn = JsonAssistantBundle.messageOnSystem("grid.column.index");
        String[] columns;
        Object[][] data;
        // 如果数组中不全是对象，还存在普通类型，与对象平级，那么统一展示为一列值
        if (objs.size() < wrapper.size()) {
            columns = new String[]{indexColumn, JsonAssistantBundle.messageOnSystem("grid.column.value")};
            data = new Object[wrapper.size()][2];

            for (int i = 0; i < wrapper.size(); i++) {
                data[i] = new Object[]{i, wrapper.get(i)};
            }

        } else {
            // 如果数组中有多个对象，则选择首对象的字段作为表头，其余无此字段的显示为 null
            ObjectWrapper obj = (ObjectWrapper) wrapper.get(0);
            String[] originalColumns = obj.keySet().toArray(new String[0]);
            columns = new String[originalColumns.length + 1];
            columns[0] = indexColumn;
            System.arraycopy(originalColumns, 0, columns, 1, originalColumns.length);
            data = new Object[wrapper.size()][columns.length];

            for (int i = 0; i < wrapper.size(); i++) {
                ObjectWrapper objectWrapper = (ObjectWrapper) wrapper.get(i);
                Object[] row = new Object[columns.length];
                row[0] = i;

                for (int j = 1; j < columns.length; j++) {
                    row[j] = objectWrapper.get(columns[j]);
                }

                data[i] = row;
            }
        }

        DefaultTableModel tableModel = createDefaultModel();
        tableModel.setDataVector(data, columns);
        return tableModel;
    }

    private DefaultTableModel createDefaultModel(Object[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                // 禁止整行编辑
                return false;
            }
        };
    }

    private DefaultTableModel createDefaultModel() {
        return new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                // 禁止整行编辑
                return false;
            }
        };
    }

    private boolean isObject(JsonWrapper wrapper) {
        return null != wrapper && wrapper.isObject();
    }

    public JBTable getTable() {
        return table;
    }

    public JPanel getTableComponent() {
        return tableComponent;
    }

    public void requestFocusOnComponent() {
        IdeFocusManager.findInstance().requestFocus(table, true);
    }
}
