/*
 * Copyright (c) 2005, 2021, Oracle and/or its affiliates. All rights reserved.
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 * This code is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License version 2 only, as
 * published by the Free Software Foundation.  Oracle designates this
 * particular file as subject to the "Classpath" exception as provided
 * by Oracle in the LICENSE file that accompanied this code.
 *
 * This code is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License
 * version 2 for more details (a copy is included in the LICENSE file that
 * accompanied this code).
 *
 * You should have received a copy of the GNU General Public License version
 * 2 along with this work; if not, write to the Free Software Foundation,
 * Inc., 51 Franklin St, Fifth Floor, Boston, MA 02110-1301 USA.
 *
 * Please contact Oracle, 500 Oracle Parkway, Redwood Shores, CA 94065 USA
 * or visit www.oracle.com if you need additional information or have any
 * questions.
 */
//package sun.swing.table;
package com.raelity.jdk.sun.swing.table;

//import sun.swing.DefaultLookup;

import java.awt.Component;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.io.Serializable;
import java.text.MessageFormat;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.Objects;
import java.util.ResourceBundle;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.table.*;

import com.raelity.jdk.sun.swing.icon.DimmedIcon;
import com.raelity.jdk.sun.swing.icon.SortArrowIcon;

/**
 * A table header renderer that shows an arrow for every sort key:
 * the primary, secondary and tertiary keys have their own colors,
 * and an application may add icons for more keys.
 * Derived from jdk-21/java.desktop/sun/swing/table/DefaultTableCellHeaderRenderer.
 *
 * <h2>Icons</h2>
 * The icons come from the {@link UIManager}, with keys of the form
 * {@code MultiSortHeader.<order>Icon[-<n>][.<set>]}; see
 * {@link #getSortIconKey(SortOrder, int, String)}. Defaults for the first
 * three sort keys are installed when this class is loaded, without
 * replacing a value the application has already set; see
 * {@link #installDefaults()}. All the default icons are the same size,
 * so header text does not move when the icon set changes.
 *
 * <h2>Icon sets</h2>
 * Besides the base set there are two alternate sets, named for how they
 * look: {@link #DIMMED}, the base icons painted with reduced opacity, and
 * {@link #HOLLOW}, outline arrows. The renderer does not know why a set is
 * used; the application chooses one with
 * {@link #setIconSet(JTable, String)}, for example the dimmed set while it
 * knows the rows are out of order. A subclass can choose the set per column
 * by overriding {@link #getSortIconSet(JTable, int)}. An application may
 * define its own sets, by putting icons under keys with its own set name.
 *
 * <h2>ToolTips</h2>
 * A sort key column's ToolTip is a message such as "primary sort key",
 * found first with {@link UIManager#getString(Object, Locale)} and then in
 * the resource bundle {@code com.raelity.jdk.sun.swing.table.MultiSortHeaderRenderer},
 * using the table's locale.
 *
 * @since 2.0.0 (renamed from TableSortHeaderRenderer)
 */
@SuppressWarnings("serial") // JDK-implementation class
public class MultiSortHeaderRenderer extends DefaultTableCellRenderer {
    /**
     * The client property of a {@link JTable} that names its icon set.
     * Use {@link #setIconSet(JTable, String)} to change it, so that the
     * header is repainted.
     */
    public static final String ICON_SET = "MultiSortHeader.iconSet";
    /** The icon set that paints the base icons with reduced opacity. */
    public static final String DIMMED = "dimmed";
    /** The icon set of outline arrows. */
    public static final String HOLLOW = "hollow";

    private static final String PREFIX = "MultiSortHeader.";
    private static final String BUNDLE =
            "com.raelity.jdk.sun.swing.table.MultiSortHeaderRenderer";
    /** Number of sort keys that have default icons and messages. */
    private static final int N_DEFAULT_KEYS = 3;
    private static final String[] ORDER_NAMES = { "ascending", "descending", "natural" };
    private static final String[] SET_NAMES = { null, DIMMED, HOLLOW };
    /** [order][sortKeyIndex][set], precomputed for the common keys */
    private static final String[][][] KEYS =
            new String[ORDER_NAMES.length][N_DEFAULT_KEYS][SET_NAMES.length];
    private static final String DEFAULT_PRIMARY_LIGHT = "#2f4d61";
    private static final String DEFAULT_PRIMARY_DARK = "#a9c1d6";
    private static final float DEFAULT_DIMMED_ALPHA = 0.35f;

    static {
        for (int o = 0; o < ORDER_NAMES.length; o++) {
            for (int i = 0; i < N_DEFAULT_KEYS; i++) {
                for (int st = 0; st < SET_NAMES.length; st++) {
                    KEYS[o][i][st] = buildKey(ORDER_NAMES[o], i, SET_NAMES[st]);
                }
            }
        }
        installDefaults();
    }

    private boolean horizontalTextPositionSet;
    private Icon sortArrow;
    private EmptyIcon emptyIcon = new EmptyIcon();
    private transient Locale toolTipLocale;

    /**
     * Creates a table cell renderer handling multi key sort.
     */
    public MultiSortHeaderRenderer() {
        setHorizontalAlignment(JLabel.CENTER);
    }

    /**
     * Installs the default icons, colors and alpha into the
     * {@link UIManager}. A key that already has a value is not changed, so
     * an application's values are kept, whether put before or after this
     * class is loaded. This is called when the class is loaded; calling it
     * again does nothing unless a key was removed.
     * <p>
     * The defaults are
     * <ul>
     * <li>{@code MultiSortHeader.color}, {@code .color-1}, {@code .color-2}:
     *     the arrow colors of the first three keys. The primary color
     *     depends on {@code TableHeader.background}: a dark slate on a light
     *     header, a light slate on a dark header.
     * <li>{@code MultiSortHeader.ascendingIcon[-n]},
     *     {@code .descendingIcon[-n]}: filled arrows in those colors.
     * <li>{@code ...Icon[-n].dimmed}: a {@link DimmedIcon} of the same key
     *     without {@code .dimmed}, looked up when painted, so an
     *     application's own base icon is dimmed too.
     * <li>{@code ...Icon[-n].hollow}: outline arrows in those colors.
     * <li>{@code MultiSortHeader.naturalIcon[-n][.set]}: an empty icon.
     * <li>{@code MultiSortHeader.dimmedAlpha}: the opacity of the dimmed
     *     set, a {@code Float}, 0.35.
     * </ul>
     * All default icons are 17 x 7 pixels.
     */
    public static void installDefaults() {
        putIfAbsent(PREFIX + "color", (UIDefaults.ActiveValue) t -> primaryColor());
        putIfAbsent(PREFIX + "color-1", Color.green);
        putIfAbsent(PREFIX + "color-2", Color.orange);
        putIfAbsent(PREFIX + "dimmedAlpha", DEFAULT_DIMMED_ALPHA);
        Icon natural = new EmptyIcon(17, 7);
        for (int i = 0; i < N_DEFAULT_KEYS; i++) {
            String colorKey = PREFIX + (i == 0 ? "color" : "color-" + i);
            for (int o = 0; o < 2; o++) {
                boolean ascending = o == 0;
                String base = KEYS[o][i][0];
                putIfAbsent(base, (UIDefaults.LazyValue)
                        t -> new SortArrowIcon(ascending, colorKey));
                putIfAbsent(KEYS[o][i][1], (UIDefaults.LazyValue)
                        t -> new SettingsDimmedIcon(base));
                putIfAbsent(KEYS[o][i][2], (UIDefaults.LazyValue)
                        t -> new SortArrowIcon(ascending, colorKey, true));
            }
            for (int st = 0; st < SET_NAMES.length; st++) {
                putIfAbsent(KEYS[2][i][st], natural);
            }
        }
    }

    private static void putIfAbsent(String key, Object value) {
        if (UIManager.get(key) == null) {
            UIManager.put(key, value);
        }
    }

    /** A dark or a light slate, to contrast with the header background. */
    private static Color primaryColor() {
        Color bg = UIManager.getColor("TableHeader.background");
        boolean dark = bg != null
                && (0.299 * bg.getRed() + 0.587 * bg.getGreen()
                    + 0.114 * bg.getBlue()) < 128;
        return Color.decode(dark ? DEFAULT_PRIMARY_DARK : DEFAULT_PRIMARY_LIGHT);
    }

    /** Dims a UIManager icon with the alpha from MultiSortHeader.dimmedAlpha. */
    private static class SettingsDimmedIcon extends DimmedIcon {
        SettingsDimmedIcon(String iconKey) {
            super(iconKey, DEFAULT_DIMMED_ALPHA);
        }

        @Override
        public float getAlpha() {
            return UIManager.get(PREFIX + "dimmedAlpha") instanceof Number n
                   ? n.floatValue() : super.getAlpha();
        }
    }

    /**
     * Selects the icon set used in the table's header and repaints the
     * header if the set changed. The set is kept in the table's
     * {@link #ICON_SET} client property.
     * @param table the table, not null
     * @param set {@link #DIMMED}, {@link #HOLLOW}, an application's own set,
     *        or null for the base set
     */
    public static void setIconSet(JTable table, String set) {
        if (Objects.equals(getIconSet(table), set)) {
            return;
        }
        table.putClientProperty(ICON_SET, set);
        JTableHeader header = table.getTableHeader();
        if (header != null) {
            header.repaint();
        }
    }

    /**
     * Returns the icon set selected for the table.
     * @param table the table, not null
     * @return the table's {@link #ICON_SET} client property if it is a
     *         String, otherwise null (the base set)
     */
    public static String getIconSet(JTable table) {
        return table.getClientProperty(ICON_SET) instanceof String set
               ? set : null;
    }

    /**
     * Returns the {@link UIManager} key of an icon: the pattern is
     * {@code MultiSortHeader.<order>Icon[-<n>][.<set>]}, for example
     * {@code "MultiSortHeader.ascendingIcon"} for the primary key,
     * {@code "MultiSortHeader.descendingIcon-1"} for the secondary key,
     * {@code "MultiSortHeader.ascendingIcon-2.dimmed"} for the tertiary key
     * in the dimmed set.
     * @param sortOrder the sort order, not null
     * @param sortKeyIndex zero based index of the sort key
     * @param set the icon set, null for the base set
     * @return the UIManager key
     */
    public static String getSortIconKey(SortOrder sortOrder, int sortKeyIndex,
                                        String set) {
        int o = switch(sortOrder) {
        case ASCENDING -> 0;
        case DESCENDING -> 1;
        case UNSORTED -> 2;
        };
        if (sortKeyIndex >= 0 && sortKeyIndex < N_DEFAULT_KEYS) {
            for (int st = 0; st < SET_NAMES.length; st++) {
                if (Objects.equals(SET_NAMES[st], set)) {
                    return KEYS[o][sortKeyIndex][st];
                }
            }
        }
        return buildKey(ORDER_NAMES[o], sortKeyIndex, set);
    }

    private static String buildKey(String order, int sortKeyIndex, String set) {
        StringBuilder sb = new StringBuilder(PREFIX).append(order).append("Icon");
        if (sortKeyIndex != 0) {
            sb.append('-').append(sortKeyIndex);
        }
        if (set != null) {
            sb.append('.').append(set);
        }
        return sb.toString();
    }

    /** {@inheritDoc} */
    @Override
    public void setHorizontalTextPosition(int textPosition) {
        horizontalTextPositionSet = true;
        super.setHorizontalTextPosition(textPosition);
    }

    private record ColumnSortOrder(SortOrder sortOrder, Integer keyIndex) {};

    /** {@inheritDoc} */
    @Override
    public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column)
    {
        Icon sortIcon = null;
        
        boolean isPaintingForPrint = false;
        
        Integer keyIndex = null;
        SortOrder sortOrder = null;
        if (table != null) {
            JTableHeader header = table.getTableHeader();
            if (header != null) {
                Color fgColor = null;
                Color bgColor = null;
                if (hasFocus) {
                    fgColor = DefaultLookup.getColor(this, ui, "TableHeader.focusCellForeground");
                    bgColor = DefaultLookup.getColor(this, ui, "TableHeader.focusCellBackground");
                }
                if (fgColor == null) {
                    fgColor = header.getForeground();
                }
                if (bgColor == null) {
                    bgColor = header.getBackground();
                }
                setForeground(fgColor);
                setBackground(bgColor);
                
                setFont(header.getFont());
                
                isPaintingForPrint = header.isPaintingForPrint();
            }
            
            if (!isPaintingForPrint && table.getRowSorter() != null) {
                if (!horizontalTextPositionSet) {
                    // There is a row sorter, and the developer hasn't
                    // set a text position, change to leading.
                    setHorizontalTextPosition(JLabel.LEADING);
                }
                ColumnSortOrder result = getColumnSortOrder(table, column);
                sortOrder = result.sortOrder();
                keyIndex = result.keyIndex();
                if (sortOrder != null) {
                    sortIcon = getSortIcon(table, column, sortOrder, keyIndex);
                }
            }
        }
        
        toolTipLocale = table != null ? table.getLocale() : null;
        String iconSet = table != null && keyIndex != null
                         ? getSortIconSet(table, column) : null;
        setToolTipText(table != null
                       ? generateToolTip(table, keyIndex, column, sortOrder, iconSet)
                       : generateToolTip(keyIndex, column, sortOrder));
        setText(value == null ? "" : value.toString());
        setIcon(sortIcon);
        sortArrow = sortIcon;
        
        Border border = null;
        if (hasFocus) {
            border = DefaultLookup.getBorder(this, ui, "TableHeader.focusCellBorder");
        }
        if (border == null) {
            border = DefaultLookup.getBorder(this, ui, "TableHeader.cellBorder");
        }
        setBorder(border);
        
        return this;
    }

    /**
     * Returns the icon set used for a column's sort icon.
     * The default returns {@link #getIconSet(JTable)}, the same set for
     * every column; override this to choose the set per column.
     * <p>
     * If this method uses the column parameter, the method
     * {@link JTable#convertColumnIndexToModel(int)} may be useful.
     * @param table the table, not null
     * @param column table (view) column
     * @return the set, null for the base set
     */
    protected String getSortIconSet(JTable table, int column) {
        return getIconSet(table);
    }

    /**
     * Returns the icon drawn in the header of a column that is a sort key.
     * Called for each such column every time its header is rendered;
     * columns that are not sort keys get no icon and are not passed here.
     * <p>
     * By default the icon is looked up in the {@link UIManager} with
     * {@link #getSortIconKey(SortOrder, int, String)} and the set from
     * {@link #getSortIconSet(JTable, int)}. If the set has no icon for the
     * key, the base set's icon is used; if that is missing too, no icon.
     * Override this to draw a different icon for some columns;
     * return {@code null} for no icon.
     * <p>
     * If this method uses the column parameter, the method
     * {@link JTable#convertColumnIndexToModel(int)} may be useful.
     * @param table the table, not null
     * @param column table (view) column
     * @param sortOrder the column's sort order, not null
     * @param sortKeyIndex zero based index of the column's sort key
     * @return the icon, null if none
     */
    protected Icon getSortIcon(JTable table, int column,
                               SortOrder sortOrder, int sortKeyIndex) {
        String set = getSortIconSet(table, column);
        Icon icon = DefaultLookup.getIcon(this, ui,
                getSortIconKey(sortOrder, sortKeyIndex, set));
        if (icon == null && set != null) {
            icon = DefaultLookup.getIcon(this, ui,
                    getSortIconKey(sortOrder, sortKeyIndex, null));
        }
        return icon;
    }

    /**
     * Generates a column header's ToolTip. This is the method the renderer
     * calls; by default it returns
     * {@link #generateToolTip(Integer, Integer, SortOrder)}. Override it to
     * add text, for example about why an icon set is shown; the renderer
     * never changes the text based on the set.
     * <p>
     * If this method uses the column parameter, the method
     * {@link JTable#convertColumnIndexToModel(int)} may be useful.
     * @param table the table, not null
     * @param sortKeyIndex zero based, null if the column is not a sort key
     * @param column table (view) column
     * @param sortOrder the column's sort order, null if not a sort key
     * @param iconSet the column's icon set, null for the base set or
     *        if the column is not a sort key
     * @return the ToolTip, null if no ToolTip
     */
    protected String generateToolTip(JTable table, Integer sortKeyIndex,
                                     int column, SortOrder sortOrder,
                                     String iconSet) {
        return generateToolTip(sortKeyIndex, column, sortOrder);
    }

    /**
     * Method to generate a column header's toolTip.
     * When sortKeyIndex is null, the column is not part of sort.
     * Note that even if keyIndex is null, column is valid.
     * When the column is part of the sort, a message like
     * "secondary sort key" is returned, in the table's locale;
     * returns null by default, unless the column is part of a sort.
     * <p>
     * The messages have the keys {@code MultiSortHeader.sortKeyToolTip},
     * {@code MultiSortHeader.sortKeyToolTip-1},
     * {@code MultiSortHeader.sortKeyToolTip-2}, and for later keys the
     * {@link java.text.MessageFormat} {@code MultiSortHeader.sortKeyToolTipN}
     * whose argument is the one based key number. Each is looked up with
     * {@link UIManager#getString(Object, Locale)} first, then in the
     * resource bundle.
     * <p>
     * If this method is overriden and the column parameter is used by the function,
     * the method {@link JTable#convertColumnIndexToModel(int)} may be useful.
     * @param sortKeyIndex zero based, may be null
     * @param column table column
     * @param sortOrder columns sort order, may be null
     * @return the ToolTip, null if no ToolTip
     */
    protected String generateToolTip(Integer sortKeyIndex, Integer column, SortOrder sortOrder) {
        if (sortKeyIndex == null) {
            return null;
        }
        Locale locale = toolTipLocale != null ? toolTipLocale : Locale.getDefault();
        int i = sortKeyIndex;
        if (i < N_DEFAULT_KEYS) {
            return getMessage(PREFIX + "sortKeyToolTip" + (i == 0 ? "" : "-" + i),
                              locale);
        }
        String pattern = getMessage(PREFIX + "sortKeyToolTipN", locale);
        return pattern == null ? null
               : new MessageFormat(pattern, locale).format(new Object[] { i + 1 });
    }

    private static String getMessage(String key, Locale locale) {
        String msg = UIManager.getString(key, locale);
        if (msg != null) {
            return msg;
        }
        try {
            return ResourceBundle.getBundle(BUNDLE, locale).getString(key);
        } catch (MissingResourceException ex) {
            return null;
        }
    }

    /** return array { sortOrder, keyIndex } or null if none. */
    private static ColumnSortOrder getColumnSortOrder(JTable table, int column) {
        ColumnSortOrder rv = new ColumnSortOrder(null, null);
        if (table == null || table.getRowSorter() == null) {
            return rv;
        }
        java.util.List<? extends RowSorter.SortKey> sortKeys =
                table.getRowSorter().getSortKeys();
        for (int i = 0; i < sortKeys.size(); i++) {
            RowSorter.SortKey sortKey = sortKeys.get(i);
            if (i == 0 && sortKey.getSortOrder() == SortOrder.UNSORTED)
                return rv; // If first key is unsorted, then there's no sort.
            if (sortKey.getColumn() == table.convertColumnIndexToModel(column))
                return new ColumnSortOrder(sortKey.getSortOrder(), i);
        }
        return rv;
    }

    @Override
    public void paintComponent(Graphics g) {
        boolean b = DefaultLookup.getBoolean(this, ui,
                "TableHeader.rightAlignSortArrow", false);
        if (b && sortArrow != null) {
            //emptyIcon is used so that if the text in the header is right
            //aligned, or if the column is too narrow, then the text will
            //be sized appropriately to make room for the icon that is about
            //to be painted manually here.
            emptyIcon.width = sortArrow.getIconWidth();
            emptyIcon.height = sortArrow.getIconHeight();
            setIcon(emptyIcon);
            super.paintComponent(g);
            Point position = computeIconPosition(g);
            sortArrow.paintIcon(this, g, position.x, position.y);
        } else {
            super.paintComponent(g);
        }
    }

    private Point computeIconPosition(Graphics g) {
        FontMetrics fontMetrics = g.getFontMetrics();
        Rectangle viewR = new Rectangle();
        Rectangle textR = new Rectangle();
        Rectangle iconR = new Rectangle();
        Insets i = getInsets();
        viewR.x = i.left;
        viewR.y = i.top;
        viewR.width = getWidth() - (i.left + i.right);
        viewR.height = getHeight() - (i.top + i.bottom);
        SwingUtilities.layoutCompoundLabel(
            this,
            fontMetrics,
            getText(),
            sortArrow,
            getVerticalAlignment(),
            getHorizontalAlignment(),
            getVerticalTextPosition(),
            getHorizontalTextPosition(),
            viewR,
            iconR,
            textR,
            getIconTextGap());
        int x = getWidth() - i.right - sortArrow.getIconWidth();
        int y = iconR.y;
        return new Point(x, y);
    }

    @SuppressWarnings("serial") // JDK-implementation class
    private static class EmptyIcon implements Icon, Serializable {
        int width = 0;
        int height = 0;
        EmptyIcon() { }
        EmptyIcon(int width, int height) {
            this.width = width;
            this.height = height;
        }
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {}
        @Override public int getIconWidth() { return width; }
        @Override public int getIconHeight() { return height; }
    }

    /** Using this avoids some source code modifications source code */
    private static class DefaultLookup {
        private DefaultLookup() { }
        
        static Color getColor(JComponent c, Object ui, String key)
        {
            Color color = UIManager.getColor(key);
            return color;
        }
        static Icon getIcon(JComponent c, Object ui, String key)
        {
            Icon icon = UIManager.getIcon(key);
            return icon;
        }
        static Border getBorder(JComponent c, Object ui, String key)
        {
            Border border = UIManager.getBorder(key);
            return border;
        }
        static boolean getBoolean(JComponent c, Object ui, String key, boolean defaultValue)
        {
            boolean flag = UIManager.getBoolean(key);
            return flag;
        }

    }
}
