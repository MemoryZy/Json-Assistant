package cn.memoryzy.json.ui.component;

import cn.memoryzy.json.bundle.JsonAssistantBundle;
import cn.memoryzy.json.model.wrapper.JsonWrapper;
import cn.memoryzy.json.util.JsonUtil;
import com.intellij.openapi.ide.CopyPasteManager;
import com.intellij.ui.JBColor;
import com.intellij.ui.table.JBTable;
import com.intellij.util.ui.JBUI;
import com.intellij.util.ui.UIUtil;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * 表格化 JSON 所使用的表格组件。
 * <p>
 * 视觉上做了现代化处理：去掉单元格网格与圆角小方块，改为细分割线 + 斑马纹 + 悬停高亮 +
 * 柔和的行选中底纹（左侧带强调色竖条）；值按 JSON 类型着色，键加粗，序号弱化。
 * 配色全部基于当前主题推导，切换浅色/深色主题时会重新计算。
 * <p>
 * 交互上：单元格可单独选中，点击序号列会选中整行（鼠标悬停序号列时显示横向箭头），
 * 选中内容可通过右键菜单或 Ctrl+C 复制。
 *
 * @author Memory
 * @since 2025/5/26
 */
public class ModernTable extends JBTable {

    /**
     * 序号列最小宽度（逻辑像素，会自动缩放）
     */
    private static final int INDEX_COLUMN_MIN_WIDTH = 24;

    /**
     * 序号列左右内边距（序号列尽量窄，故比其他列小）
     */
    private static final int INDEX_CELL_HORIZONTAL_PADDING = 6;

    /**
     * 数据列最小宽度
     */
    private static final int DATA_COLUMN_MIN_WIDTH = 80;

    /**
     * 数据列最大宽度，超出部分由提示气泡展示完整内容，避免单列占满整个表格
     */
    private static final int DATA_COLUMN_MAX_WIDTH = 420;

    /**
     * 计算列宽时参与测量的最大行数，避免大表格测量耗时过长
     */
    private static final int MEASURE_ROW_COUNT = 24;

    /**
     * 行高与表头高度
     */
    private static final int ROW_HEIGHT = 38;
    private static final int HEADER_HEIGHT = 40;

    /**
     * 单元格左右内边距
     */
    private static final int CELL_HORIZONTAL_PADDING = 12;

    /**
     * 字符串值
     */
    private static final JBColor STRING_COLOR = new JBColor(new Color(0x0B7A3B), new Color(0x6AAB73));

    /**
     * 数字值
     */
    private static final JBColor NUMBER_COLOR = new JBColor(new Color(0x1B4FBF), new Color(0x6897BB));

    /**
     * 布尔值
     */
    private static final JBColor BOOLEAN_COLOR = new JBColor(new Color(0xA1620A), new Color(0xCF8E6D));

    /**
     * 对象、数组（表格中展示为压缩后的 JSON）
     */
    private static final JBColor STRUCTURE_COLOR = new JBColor(new Color(0x6F42C1), new Color(0xB3AEFF));

    /**
     * null 值
     */
    private static final JBColor NULL_COLOR = new JBColor(new Color(0x9AA0A6), new Color(0x8A8F94));

    /**
     * 序号列上使用的横向箭头光标
     */
    private static final Cursor ROW_SELECTION_CURSOR = Cursor.getPredefinedCursor(Cursor.E_RESIZE_CURSOR);

    /**
     * 当前悬停的行，-1 表示没有
     */
    private int hoverRow = -1;

    /**
     * 键所在列，-1 表示当前表格没有“键”列（例如数组展开的表格）
     */
    private int keyColumnIndex = 1;

    /**
     * 主题推导出的配色
     */
    private Palette palette;

    private Font plainFont;
    private Font boldFont;
    private Font italicFont;

    /**
     * 表格自身的光标，用于从序号列移出后恢复
     */
    private Cursor defaultCursor;

    /**
     * 是否正在执行“全选”，全选时序号列不做整行选中的特殊处理
     */
    private boolean selectingAll;

    /**
     * 右键菜单
     */
    private JPopupMenu popupMenu;

    /**
     * 空表格时展示的占位文本
     */
    @Nullable
    private String emptyText;

    /**
     * 各列按内容计算出的基准宽度，用于在窗口尺寸变化时重新分配剩余空间
     */
    private int[] baseColumnWidths;

    /**
     * 是否已监听视口尺寸变化
     */
    private boolean viewportListenerInstalled;

    public ModernTable(TableModel model) {
        super(model);
        init();
    }

    private void init() {
        this.defaultCursor = getCursor();
        installHoverListener();
        installPopupMenu();
        installCopyShortcut();
        updateUI();
        resizeColumns();
    }

    @Override
    public void updateUI() {
        super.updateUI();

        palette = createPalette();
        Font baseFont = null != getFont() ? getFont() : UIUtil.getLabelFont();
        plainFont = baseFont;
        boldFont = baseFont.deriveFont(Font.BOLD);
        italicFont = baseFont.deriveFont(Font.ITALIC);

        setRowHeight(JBUI.scale(ROW_HEIGHT));
        setIntercellSpacing(new Dimension(0, 0));
        setShowGrid(false);
        setFillsViewportHeight(true);
        // 关闭自动拉伸，表格宽度由列宽决定：列少时补满视口，列多时出现横向滚动条
        setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        // 单元格可独立选中，整行选中通过点击序号列完成
        setCellSelectionEnabled(true);
        setDefaultRenderer(Object.class, new ModernCellRenderer());

        JTableHeader header = getTableHeader();
        if (null != header) {
            header.setDefaultRenderer(new ModernHeaderRenderer());
            header.setPreferredSize(new Dimension(0, JBUI.scale(HEADER_HEIGHT)));
            header.setBorder(JBUI.Borders.empty());
        }

        if (getColumnCount() > 0) {
            resizeColumns();
        }
    }

    /**
     * 调整列宽：先按内容计算各列基准宽度（序号列取最小宽度），再把视口剩余空间给最后一列。
     * <p>
     * 关闭自动拉伸后，表格宽度由列宽之和决定：列少时补满视口，列多时自然出现横向滚动条。
     */
    public void resizeColumns() {
        TableColumnModel columnModel = getColumnModel();
        if (columnModel.getColumnCount() == 0) {
            this.baseColumnWidths = null;
            return;
        }

        this.baseColumnWidths = measureColumnWidths();
        applyColumnWidths();
        revalidate();
        repaint();
    }

    /**
     * 按内容测量各列宽度：序号列只需容纳最大序号，其余列取表头与样本单元格文本的最大宽度
     */
    private int[] measureColumnWidths() {
        TableColumnModel columnModel = getColumnModel();
        int columnCount = columnModel.getColumnCount();
        int[] widths = new int[columnCount];
        widths[0] = getIndexColumnWidth();
        if (columnCount <= 1) {
            return widths;
        }

        Font plain = null != plainFont ? plainFont : getFont();
        Font bold = null != boldFont ? boldFont : plain;
        if (null == plain) {
            return widths;
        }

        FontMetrics valueMetrics = getFontMetrics(plain);
        FontMetrics headerMetrics = getFontMetrics(bold);
        int minWidth = JBUI.scale(DATA_COLUMN_MIN_WIDTH);
        int maxWidth = JBUI.scale(DATA_COLUMN_MAX_WIDTH);
        int padding = JBUI.scale(CELL_HORIZONTAL_PADDING * 2 + 8);
        int measureRows = Math.min(getRowCount(), MEASURE_ROW_COUNT);

        for (int column = 1; column < columnCount; column++) {
            int width = headerMetrics.stringWidth(String.valueOf(columnModel.getColumn(column).getHeaderValue()));
            for (int row = 0; row < measureRows; row++) {
                width = Math.max(width, valueMetrics.stringWidth(formatValue(getValueAt(row, column))));
            }

            widths[column] = Math.max(minWidth, Math.min(maxWidth, width + padding));
        }

        return widths;
    }

    /**
     * 应用基准宽度：视口有富余时把剩余空间给最后一列，不足时保持基准宽度以出现横向滚动条
     */
    private void applyColumnWidths() {
        TableColumnModel columnModel = getColumnModel();
        if (null == baseColumnWidths || columnModel.getColumnCount() != baseColumnWidths.length) {
            return;
        }

        int available = getViewportWidth();
        int total = 0;
        for (int width : baseColumnWidths) {
            total += width;
        }
        int extra = Math.max(0, available - total);
        int minDataWidth = JBUI.scale(DATA_COLUMN_MIN_WIDTH);

        for (int i = 0; i < columnModel.getColumnCount(); i++) {
            TableColumn column = columnModel.getColumn(i);
            int width = baseColumnWidths[i] + (i == columnModel.getColumnCount() - 1 ? extra : 0);

            if (0 == i) {
                // 序号列固定宽度，不参与拉伸
                if (column.getMinWidth() != width) column.setMinWidth(width);
                if (column.getMaxWidth() != width) column.setMaxWidth(width);
            } else if (column.getMinWidth() != minDataWidth) {
                column.setMinWidth(minDataWidth);
            }

            if (column.getPreferredWidth() != width) {
                column.setPreferredWidth(width);
            }
        }
    }

    /**
     * 表格所在视口的宽度，未放入滚动面板时返回 0
     */
    private int getViewportWidth() {
        Container parent = getParent();
        return parent instanceof JViewport ? parent.getWidth() : 0;
    }

    @Override
    public void addNotify() {
        super.addNotify();
        installViewportResizeListener();
    }

    /**
     * 视口尺寸变化时重新分配剩余空间（表格被移出视口后监听自动失效，无需手动注销）
     */
    private void installViewportResizeListener() {
        if (viewportListenerInstalled || !(getParent() instanceof JViewport)) {
            return;
        }

        ((JViewport) getParent()).addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                applyColumnWidths();
            }
        });
        viewportListenerInstalled = true;

        // 首次显示时视口可能还没有尺寸，等布局完成后再补一次
        SwingUtilities.invokeLater(this::applyColumnWidths);
    }

    /**
     * 序号列宽度：只保证能完整展示最大序号与内边距，尽量窄
     */
    private int getIndexColumnWidth() {
        Font font = null != plainFont ? plainFont : getFont();
        int digits = String.valueOf(Math.max(0, getRowCount() - 1)).length();
        String sample = "9".repeat(Math.max(1, digits));

        int textWidth = null != font ? getFontMetrics(font).stringWidth(sample) : JBUI.scale(8);
        return Math.max(JBUI.scale(INDEX_COLUMN_MIN_WIDTH),
                textWidth + JBUI.scale(INDEX_CELL_HORIZONTAL_PADDING * 2) + JBUI.scale(4));
    }

    /**
     * 设置键所在列；数组展开的表格没有键列，传入 -1
     */
    public void setKeyColumnIndex(int keyColumnIndex) {
        this.keyColumnIndex = keyColumnIndex;
        repaint();
    }

    /**
     * 设置空表格时的占位文本
     */
    public void setEmptyText(@Nullable String emptyText) {
        this.emptyText = emptyText;
        repaint();
    }

    /**
     * 点击序号列时选中整行，其余列按单元格选中
     */
    @Override
    public void changeSelection(int rowIndex, int columnIndex, boolean toggle, boolean extend) {
        if (!selectingAll && rowIndex >= 0 && 0 == columnIndex) {
            selectWholeRow(rowIndex, toggle, extend);
            return;
        }

        super.changeSelection(rowIndex, columnIndex, toggle, extend);
    }

    /**
     * 全选时需要按“整个表格”处理，不能被序号列的特殊逻辑打断
     */
    @Override
    public void selectAll() {
        selectingAll = true;
        try {
            super.selectAll();
        } finally {
            selectingAll = false;
        }
    }

    /**
     * 选中整行：行区间 + 全部列，从而让整行的单元格都处于选中状态
     */
    private void selectWholeRow(int rowIndex, boolean toggle, boolean extend) {
        ListSelectionModel rowSelectionModel = getSelectionModel();

        if (toggle) {
            if (rowSelectionModel.isSelectedIndex(rowIndex)) {
                rowSelectionModel.removeSelectionInterval(rowIndex, rowIndex);
            } else {
                rowSelectionModel.addSelectionInterval(rowIndex, rowIndex);
            }

        } else if (extend) {
            int anchor = rowSelectionModel.getAnchorSelectionIndex();
            if (anchor < 0) {
                anchor = rowIndex;
            }
            rowSelectionModel.setSelectionInterval(Math.min(anchor, rowIndex), Math.max(anchor, rowIndex));

        } else {
            clearSelection();
            rowSelectionModel.setSelectionInterval(rowIndex, rowIndex);
        }

        if (getColumnCount() > 0) {
            setColumnSelectionInterval(0, getColumnCount() - 1);
        }
    }

    /**
     * 悬停行高亮：鼠标移动时记录当前行，并重绘新旧两行；悬停在序号列时显示横向箭头
     */
    private void installHoverListener() {
        MouseAdapter listener = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                updateHover(e);
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                updateHover(e);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                updateHoverRow(-1);
                updateCursor(false);
            }
        };
        addMouseMotionListener(listener);
        addMouseListener(listener);
    }

    private void updateHover(MouseEvent e) {
        int row = rowAtPoint(e.getPoint());
        int column = columnAtPoint(e.getPoint());
        updateHoverRow(row);
        updateCursor(row >= 0 && 0 == column);
    }

    private void updateCursor(boolean rowSelectionArea) {
        Cursor target = rowSelectionArea ? ROW_SELECTION_CURSOR : defaultCursor;
        if (getCursor() != target) {
            setCursor(target);
        }
    }

    private void updateHoverRow(int row) {
        if (hoverRow == row) return;

        int oldRow = hoverRow;
        hoverRow = row;
        if (oldRow >= 0) repaintRow(oldRow);
        if (hoverRow >= 0) repaintRow(hoverRow);
    }

    private void repaintRow(int row) {
        if (row >= getRowCount()) return;

        Rectangle rect = getCellRect(row, 0, true);
        repaint(0, rect.y, getWidth(), rect.height);
    }

    /**
     * 右键菜单：复制选中的单元格或整行
     */
    private void installPopupMenu() {
        popupMenu = new JPopupMenu();
        JMenuItem copyItem = new JMenuItem(JsonAssistantBundle.messageOnSystem("table.copy.text"));
        copyItem.addActionListener(e -> copySelection());
        popupMenu.add(copyItem);

        MouseAdapter listener = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                showPopupIfNeeded(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                showPopupIfNeeded(e);
            }
        };
        addMouseListener(listener);
    }

    private void showPopupIfNeeded(MouseEvent e) {
        if (!e.isPopupTrigger()) return;

        int row = rowAtPoint(e.getPoint());
        int column = columnAtPoint(e.getPoint());
        if (row < 0 || column < 0) return;

        // 右键点击的位置不在当前选中范围内时，先选中该位置
        if (!isCellSelected(row, column)) {
            changeSelection(row, column, false, false);
        }

        requestFocusInWindow();
        popupMenu.show(this, e.getX(), e.getY());
    }

    /**
     * Ctrl+C 复制
     */
    private void installCopyShortcut() {
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke("ctrl C"), "copySelection");
        getActionMap().put("copySelection", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                copySelection();
            }
        });
    }

    /**
     * 复制当前选中的内容：单元格复制其文本，整行复制为以 Tab 分隔的一行，多行之间以换行分隔
     */
    private void copySelection() {
        String text = buildSelectionText();
        if (null == text || text.isEmpty()) return;

        CopyPasteManager.getInstance().setContents(new StringSelection(text));
    }

    private String buildSelectionText() {
        ListSelectionModel rowSelectionModel = getSelectionModel();
        ListSelectionModel columnSelectionModel = getColumnModel().getSelectionModel();
        if (rowSelectionModel.isSelectionEmpty() || columnSelectionModel.isSelectionEmpty()) {
            return null;
        }

        StringBuilder builder = new StringBuilder();
        for (int row = 0; row < getRowCount(); row++) {
            if (!rowSelectionModel.isSelectedIndex(row)) continue;

            if (builder.length() > 0) {
                builder.append('\n');
            }

            boolean first = true;
            // 序号列不参与复制
            for (int column = 1; column < getColumnCount(); column++) {
                if (!columnSelectionModel.isSelectedIndex(column)) continue;

                if (!first) {
                    builder.append('\t');
                }
                builder.append(formatValue(getValueAt(row, column)));
                first = false;
            }
        }

        return builder.toString();
    }

    @Override
    public void paintComponent(Graphics g) {
        super.paintComponent(g);

        // 空数据时展示占位文本
        if (getRowCount() > 0 || null == emptyText || emptyText.isEmpty()) {
            return;
        }

        Graphics2D g2d = (Graphics2D) g.create();
        try {
            g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2d.setFont(plainFont);
            g2d.setColor(palette.secondaryForeground);

            int headerHeight = null != getTableHeader() ? getTableHeader().getHeight() : 0;
            int centerY = headerHeight + Math.max(0, (getHeight() - headerHeight) / 2);
            FontMetrics metrics = g2d.getFontMetrics();
            int textWidth = metrics.stringWidth(emptyText);
            int x = Math.max(JBUI.scale(CELL_HORIZONTAL_PADDING), (getWidth() - textWidth) / 2);
            g2d.drawString(emptyText, x, centerY + (metrics.getAscent() - metrics.getDescent()) / 2);
        } finally {
            g2d.dispose();
        }
    }

    /**
     * 根据当前主题推导配色
     */
    private static Palette createPalette() {
        Color tableBackground = UIUtil.getTableBackground();
        boolean dark = isDark(tableBackground);
        Color ink = dark ? Color.WHITE : Color.BLACK;
        Color accent = UIUtil.getTableSelectionBackground(true);

        Palette palette = new Palette();
        palette.foreground = UIUtil.getTableForeground();
        palette.secondaryForeground = UIUtil.getLabelDisabledForeground();
        palette.rowEven = tableBackground;
        palette.rowOdd = blend(tableBackground, ink, dark ? 0.045 : 0.025);
        palette.hover = blend(tableBackground, ink, dark ? 0.09 : 0.05);
        palette.separator = blend(tableBackground, ink, dark ? 0.12 : 0.07);
        palette.columnSeparator = blend(tableBackground, ink, dark ? 0.16 : 0.09);
        palette.selectionFill = blend(tableBackground, accent, 0.18);
        palette.accent = accent;
        palette.headerBackground = blend(tableBackground, ink, dark ? 0.05 : 0.03);
        palette.headerSeparator = blend(tableBackground, ink, dark ? 0.18 : 0.10);
        // 键列、值列使用轻微的强调色调，与普通数据列区分
        palette.keyEven = blend(palette.rowEven, accent, dark ? 0.14 : 0.07);
        palette.keyOdd = blend(palette.rowOdd, accent, dark ? 0.14 : 0.07);
        palette.valueEven = blend(palette.rowEven, accent, dark ? 0.07 : 0.035);
        palette.valueOdd = blend(palette.rowOdd, accent, dark ? 0.07 : 0.035);
        return palette;
    }

    private static boolean isDark(Color color) {
        return (0.299 * color.getRed() + 0.587 * color.getGreen() + 0.114 * color.getBlue()) < 128;
    }

    /**
     * 把 ink 按比例混入 base
     *
     * @param base  底色
     * @param ink   混入色
     * @param ratio 混入比例（0~1）
     */
    private static Color blend(Color base, Color ink, double ratio) {
        int red = (int) Math.round(base.getRed() * (1 - ratio) + ink.getRed() * ratio);
        int green = (int) Math.round(base.getGreen() * (1 - ratio) + ink.getGreen() * ratio);
        int blue = (int) Math.round(base.getBlue() * (1 - ratio) + ink.getBlue() * ratio);
        return new Color(clamp(red), clamp(green), clamp(blue));
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(255, value));
    }

    /**
     * 值列文本：对象/数组展示压缩后的 JSON，其余按字符串展示
     */
    private static String formatValue(Object value) {
        if (null == value) {
            return "null";
        }
        if (value instanceof JsonWrapper) {
            return JsonUtil.compressJson(value);
        }
        return String.valueOf(value);
    }

    /**
     * 值列颜色：按 JSON 值类型着色
     */
    private static Color colorOf(Object value) {
        if (null == value) {
            return NULL_COLOR;
        }
        if (value instanceof JsonWrapper) {
            return STRUCTURE_COLOR;
        }
        if (value instanceof Number) {
            return NUMBER_COLOR;
        }
        if (value instanceof Boolean) {
            return BOOLEAN_COLOR;
        }
        return STRING_COLOR;
    }

    /**
     * 单元格背景：键列、值列与普通数据列区分，其余保持斑马纹
     */
    private Color backgroundFor(int row, int column) {
        boolean even = row % 2 == 0;
        if (keyColumnIndex >= 0 && column == keyColumnIndex) {
            return even ? palette.keyEven : palette.keyOdd;
        }
        if (keyColumnIndex >= 0 && column == keyColumnIndex + 1) {
            return even ? palette.valueEven : palette.valueOdd;
        }
        return even ? palette.rowEven : palette.rowOdd;
    }

    /**
     * 主题推导出的配色集合
     */
    private static class Palette {
        private Color foreground;
        private Color secondaryForeground;
        private Color rowEven;
        private Color rowOdd;
        private Color hover;
        private Color separator;
        private Color columnSeparator;
        private Color accent;
        private Color selectionFill;
        private Color headerBackground;
        private Color headerSeparator;
        private Color keyEven;
        private Color keyOdd;
        private Color valueEven;
        private Color valueOdd;
    }

    /**
     * 单元格渲染：斑马纹、悬停、柔和选中底纹、左侧强调条、类型着色与行列分割线
     */
    private class ModernCellRenderer extends DefaultTableCellRenderer {

        /**
         * 当前绘制的单元格是否处在整行选中的行中（用于绘制左侧强调条）
         */
        private boolean wholeRowSelected;

        /**
         * 当前绘制的单元格是否为首列（强调条只在首列绘制）
         */
        private boolean firstColumn;

        /**
         * 当前绘制的单元格是否为最后一列（最后一列不画右侧分割线）
         */
        private boolean lastColumn;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);

            firstColumn = column == 0;
            lastColumn = column == table.getColumnCount() - 1;

            // 背景：选中 > 悬停 > 列角色（键列/值列）与斑马纹
            if (isSelected) {
                setBackground(palette.selectionFill);
            } else if (row == hoverRow) {
                setBackground(palette.hover);
            } else {
                setBackground(backgroundFor(row, column));
            }

            int padding = firstColumn ? INDEX_CELL_HORIZONTAL_PADDING : CELL_HORIZONTAL_PADDING;
            setBorder(JBUI.Borders.empty(0, padding));
            setHorizontalAlignment(firstColumn ? SwingConstants.CENTER : SwingConstants.LEFT);
            setToolTipText(null);

            if (firstColumn) {
                // 序号列：弱化
                setFont(plainFont);
                setForeground(palette.secondaryForeground);
            } else if (column == keyColumnIndex) {
                // 键列：加粗
                setFont(boldFont);
                setForeground(palette.foreground);
            } else if (null == value) {
                // null 值：斜体 + 灰色
                setFont(italicFont);
                setForeground(NULL_COLOR);
            } else {
                // 值列：按类型着色
                setFont(plainFont);
                setForeground(colorOf(value));
            }

            setText(firstColumn ? String.valueOf(value) : formatValue(value));

            // 长文本给出完整内容的提示
            String text = getText();
            if (!firstColumn && null != text && text.length() > 60) {
                setToolTipText(text);
            }

            wholeRowSelected = firstColumn && isSelected && isWholeRowSelected(row);
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);

            Graphics2D g2d = (Graphics2D) g.create();
            try {
                // 行分割线（细线，避免网格带来的粗糙感）
                g2d.setColor(palette.separator);
                g2d.fillRect(0, getHeight() - 1, getWidth(), 1);

                // 列分割线
                if (!lastColumn) {
                    g2d.setColor(palette.columnSeparator);
                    g2d.fillRect(getWidth() - 1, 0, 1, getHeight());
                }

                // 整行选中时，在首列绘制强调色竖条
                if (wholeRowSelected) {
                    g2d.setColor(palette.accent);
                    g2d.fillRect(0, 0, JBUI.scale(3), getHeight());
                }
            } finally {
                g2d.dispose();
            }
        }
    }

    /**
     * 表头渲染：轻微底色、加粗文本、行/列分割线
     */
    private class ModernHeaderRenderer extends DefaultTableCellRenderer {

        private boolean lastColumn;

        ModernHeaderRenderer() {
            setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);

            lastColumn = column == table.getColumnCount() - 1;
            int padding = 0 == column ? INDEX_CELL_HORIZONTAL_PADDING : CELL_HORIZONTAL_PADDING;

            setBackground(palette.headerBackground);
            setForeground(palette.foreground);
            setFont(boldFont);
            setBorder(JBUI.Borders.empty(0, padding));
            setHorizontalAlignment(0 == column ? SwingConstants.CENTER : SwingConstants.LEFT);
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);

            Graphics2D g2d = (Graphics2D) g.create();
            try {
                g2d.setColor(palette.headerSeparator);
                g2d.fillRect(0, getHeight() - 1, getWidth(), 1);

                if (!lastColumn) {
                    g2d.fillRect(getWidth() - 1, 0, 1, getHeight());
                }
            } finally {
                g2d.dispose();
            }
        }
    }

    /**
     * 判断某行是否为整行选中（所有列都被选中）
     */
    private boolean isWholeRowSelected(int row) {
        if (!isRowSelected(row)) {
            return false;
        }

        int columnCount = getColumnCount();
        if (columnCount <= 0) {
            return false;
        }

        for (int column = 0; column < columnCount; column++) {
            if (!isCellSelected(row, column)) {
                return false;
            }
        }
        return true;
    }
}
