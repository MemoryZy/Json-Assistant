package cn.memoryzy.json.ui.editor;

import cn.memoryzy.json.model.query.QuerySyntaxTemplate;
import com.intellij.ui.JBColor;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultHighlighter;
import javax.swing.text.Highlighter;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 为文本输入框提供 IDEA 实时模板式的占位符效果
 * <p>
 * 填入模板后，占位符部分会以背景色高亮并保持可编辑，按 Tab 可在多个占位符之间切换
 *
 * @author Memory
 * @since 2026/12/6
 */
public class TextFieldPlaceholderSupport {

    private static final String NEXT_PLACEHOLDER_ACTION = "JsonAssistant.NextQueryPlaceholder";

    private final JTextComponent textField;

    /**
     * 占位符区间（[start, end]）
     */
    private final List<int[]> ranges = new ArrayList<>();

    private final List<Object> highlightTags = new ArrayList<>();

    private final Highlighter.HighlightPainter painter = new DefaultHighlighter.DefaultHighlightPainter(
            new JBColor(new Color(0xCFE3F7), new Color(0x3B4E60)));

    public TextFieldPlaceholderSupport(JTextComponent textField) {
        this.textField = textField;
        initDocumentListener();
        initTabBinding();
    }

    /**
     * 应用模板：填入默认文本、高亮占位符并选中第一个
     */
    public void apply(QuerySyntaxTemplate template) {
        clear();

        textField.setText(template.getPlainText());
        for (QuerySyntaxTemplate.Placeholder placeholder : template.getPlaceholders()) {
            ranges.add(new int[]{placeholder.getStart(), placeholder.getEnd()});
        }

        refreshHighlights();
        selectFirst();
    }

    public boolean hasPlaceholders() {
        return !ranges.isEmpty();
    }

    /**
     * 清除占位符高亮
     */
    public void clear() {
        ranges.clear();
        removeHighlights();
    }

    private void initDocumentListener() {
        textField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                moveOnInsert(e.getOffset(), e.getLength());
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                moveOnRemove(e.getOffset(), e.getLength());
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                // 纯文本输入框不会触发
            }
        });
    }

    private void initTabBinding() {
        textField.getInputMap(JComponent.WHEN_FOCUSED)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_TAB, 0), NEXT_PLACEHOLDER_ACTION);
        textField.getActionMap().put(NEXT_PLACEHOLDER_ACTION, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                // 没有占位符（或已全部替换）时，保持输入框默认的 Tab 行为
                if (!selectNext()) {
                    textField.transferFocus();
                }
            }
        });
    }

    private void moveOnInsert(int offset, int length) {
        if (ranges.isEmpty()) return;

        for (int[] range : ranges) {
            if (offset <= range[0]) {
                range[0] += length;
                range[1] += length;
            } else if (offset < range[1]) {
                range[1] += length;
            }
        }

        refreshHighlights();
    }

    private void moveOnRemove(int offset, int length) {
        if (ranges.isEmpty()) return;

        int end = offset + length;
        Iterator<int[]> iterator = ranges.iterator();
        while (iterator.hasNext()) {
            int[] range = iterator.next();
            range[0] = range[0] >= end ? range[0] - length : Math.min(range[0], offset);
            range[1] = range[1] >= end ? range[1] - length : Math.min(range[1], offset);
            if (range[0] >= range[1]) {
                iterator.remove();
            }
        }

        refreshHighlights();
    }

    private void refreshHighlights() {
        removeHighlights();

        Highlighter highlighter = textField.getHighlighter();
        for (int[] range : ranges) {
            try {
                highlightTags.add(highlighter.addHighlight(range[0], range[1], painter));
            } catch (BadLocationException ignored) {
                // 区间已失效，忽略即可
            }
        }
    }

    private void removeHighlights() {
        Highlighter highlighter = textField.getHighlighter();
        for (Object tag : highlightTags) {
            highlighter.removeHighlight(tag);
        }
        highlightTags.clear();
    }

    private void selectFirst() {
        if (ranges.isEmpty()) return;

        int[] first = ranges.get(0);
        textField.select(first[0], first[1]);
    }

    private boolean selectNext() {
        if (ranges.isEmpty()) return false;

        int selectionStart = textField.getSelectionStart();
        int selectionEnd = textField.getSelectionEnd();
        for (int[] range : ranges) {
            if (range[0] >= selectionEnd) {
                textField.select(range[0], range[1]);
                return true;
            }
        }

        // 已经到最后一个占位符，回到第一个（若当前就是第一个，则视为没有下一个）
        int[] first = ranges.get(0);
        if (first[0] == selectionStart && first[1] == selectionEnd) {
            return false;
        }

        textField.select(first[0], first[1]);
        return true;
    }
}
