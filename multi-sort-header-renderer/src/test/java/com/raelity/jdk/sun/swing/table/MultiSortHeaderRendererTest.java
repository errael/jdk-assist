package com.raelity.jdk.sun.swing.table;

import java.awt.Color;
import java.awt.Component;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Locale;

import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.RowSorter.SortKey;
import javax.swing.SortOrder;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.raelity.jdk.sun.swing.icon.DimmedIcon;
import com.raelity.jdk.sun.swing.icon.SortArrowIcon;

import static com.raelity.jdk.sun.swing.table.MultiSortHeaderRenderer.*;
import static org.junit.jupiter.api.Assertions.*;

class MultiSortHeaderRendererTest {
    private JTable table;
    private MultiSortHeaderRenderer renderer;
    private int headerRepaints;

    @BeforeEach
    void setUp() throws Exception {
        UIManager.setLookAndFeel("javax.swing.plaf.metal.MetalLookAndFeel");
        MultiSortHeaderRenderer.installDefaults();
        DefaultTableModel model = new DefaultTableModel(
                new Object[][] { { 1, "b", 3, 4, 5 }, { 2, "a", 1, 2, 3 } },
                new Object[] { "c0", "c1", "c2", "c3", "c4" });
        renderer = new MultiSortHeaderRenderer();
        table = new JTable(model);
        table.setTableHeader(new JTableHeader(table.getColumnModel()) {
            @Override
            public void repaint() {
                headerRepaints++;
                super.repaint();
            }
        });
        table.getTableHeader().setDefaultRenderer(renderer);
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
        sorter.setMaxSortKeys(5);
        table.setRowSorter(sorter);
        sorter.setSortKeys(List.of(new SortKey(0, SortOrder.ASCENDING),
                                   new SortKey(1, SortOrder.DESCENDING),
                                   new SortKey(2, SortOrder.ASCENDING),
                                   new SortKey(3, SortOrder.ASCENDING)));
        headerRepaints = 0;
    }

    @AfterEach
    void tearDown() {
        for (String key : List.of("MultiSortHeader.ascendingIcon.mine",
                                  "MultiSortHeader.sortKeyToolTip-1",
                                  "MultiSortHeader.dimmedAlpha")) {
            UIManager.put(key, null);
        }
        MultiSortHeaderRenderer.installDefaults();
    }

    private JLabel render(int column) {
        Component c = renderer.getTableCellRendererComponent(
                table, "x", false, false, -1, column);
        return (JLabel) c;
    }

    @Test
    void testKeys() {
        assertEquals("MultiSortHeader.ascendingIcon",
                     getSortIconKey(SortOrder.ASCENDING, 0, null));
        assertEquals("MultiSortHeader.descendingIcon-1",
                     getSortIconKey(SortOrder.DESCENDING, 1, null));
        assertEquals("MultiSortHeader.naturalIcon-2.hollow",
                     getSortIconKey(SortOrder.UNSORTED, 2, HOLLOW));
        assertEquals("MultiSortHeader.ascendingIcon-2.dimmed",
                     getSortIconKey(SortOrder.ASCENDING, 2, DIMMED));
        assertEquals("MultiSortHeader.ascendingIcon-3.dimmed",
                     getSortIconKey(SortOrder.ASCENDING, 3, DIMMED));
        assertEquals("MultiSortHeader.ascendingIcon-1.mine",
                     getSortIconKey(SortOrder.ASCENDING, 1, "mine"));
    }

    @Test
    void testDefaultsAllSameSize() {
        for (SortOrder order : SortOrder.values()) {
            for (int i = 0; i < 3; i++) {
                for (String set : new String[] { null, DIMMED, HOLLOW }) {
                    String key = getSortIconKey(order, i, set);
                    Icon icon = UIManager.getIcon(key);
                    assertNotNull(icon, key);
                    assertEquals(17, icon.getIconWidth(), key);
                    assertEquals(7, icon.getIconHeight(), key);
                }
            }
        }
        assertInstanceOf(DimmedIcon.class,
                         UIManager.getIcon("MultiSortHeader.ascendingIcon-1.dimmed"));
        assertTrue(((SortArrowIcon) UIManager.getIcon(
                "MultiSortHeader.descendingIcon.hollow")).isHollow());
    }

    @Test
    void testIconForEachKey() {
        assertSame(UIManager.getIcon("MultiSortHeader.ascendingIcon"), render(0).getIcon());
        assertSame(UIManager.getIcon("MultiSortHeader.descendingIcon-1"), render(1).getIcon());
        assertSame(UIManager.getIcon("MultiSortHeader.ascendingIcon-2"), render(2).getIcon());
        assertNull(render(3).getIcon(), "no default icon for a fourth key");
        assertNull(render(4).getIcon(), "not a sort key");
    }

    @Test
    void testSetIconSet() {
        assertNull(getIconSet(table));
        setIconSet(table, DIMMED);
        assertEquals(DIMMED, getIconSet(table));
        assertEquals(DIMMED, table.getClientProperty(ICON_SET));
        assertEquals(1, headerRepaints);
        setIconSet(table, DIMMED);
        assertEquals(1, headerRepaints, "no repaint without a change");
        assertSame(UIManager.getIcon("MultiSortHeader.descendingIcon-1.dimmed"),
                   render(1).getIcon());
        setIconSet(table, HOLLOW);
        assertEquals(2, headerRepaints);
        assertSame(UIManager.getIcon("MultiSortHeader.ascendingIcon.hollow"),
                   render(0).getIcon());
        setIconSet(table, null);
        assertEquals(3, headerRepaints);
        assertSame(UIManager.getIcon("MultiSortHeader.ascendingIcon"), render(0).getIcon());
    }

    @Test
    void testCustomSetFallsBackToBase() {
        Icon mine = new SortArrowIcon(true, Color.red);
        UIManager.put("MultiSortHeader.ascendingIcon.mine", mine);
        setIconSet(table, "mine");
        assertSame(mine, render(0).getIcon());
        assertSame(UIManager.getIcon("MultiSortHeader.descendingIcon-1"),
                   render(1).getIcon(), "missing in set, base icon");
    }

    @Test
    void testPerColumnSet() {
        renderer = new MultiSortHeaderRenderer() {
            @Override
            protected String getSortIconSet(JTable t, int column) {
                return column == 1 ? HOLLOW : null;
            }
        };
        assertSame(UIManager.getIcon("MultiSortHeader.ascendingIcon"), render(0).getIcon());
        assertSame(UIManager.getIcon("MultiSortHeader.descendingIcon-1.hollow"),
                   render(1).getIcon());
    }

    @Test
    void testToolTips() {
        assertEquals("primary sort key", render(0).getToolTipText());
        assertEquals("secondary sort key", render(1).getToolTipText());
        assertEquals("tertiary sort key", render(2).getToolTipText());
        assertEquals("sort key 4", render(3).getToolTipText());
        assertNull(render(4).getToolTipText());
        UIManager.put("MultiSortHeader.sortKeyToolTip-1", "second");
        assertEquals("second", render(1).getToolTipText());
    }

    @Test
    void testToolTipHook() {
        setIconSet(table, DIMMED);
        renderer = new MultiSortHeaderRenderer() {
            @Override
            protected String generateToolTip(JTable t, Integer sortKeyIndex,
                                             int column, SortOrder sortOrder,
                                             String iconSet) {
                String tip = super.generateToolTip(t, sortKeyIndex, column,
                                                   sortOrder, iconSet);
                return tip == null ? null : tip + "; " + iconSet;
            }
        };
        assertEquals("primary sort key; dimmed", render(0).getToolTipText());
        assertNull(render(4).getToolTipText());
    }

    @Test
    void testToolTipUsesTableLocale() {
        // src/test/resources has a French bundle for the test
        table.setLocale(Locale.FRANCE);
        assertEquals("clé de tri secondaire", render(1).getToolTipText());
        assertEquals("clé de tri 4", render(3).getToolTipText());
        table.setLocale(Locale.US);
        assertEquals("secondary sort key", render(1).getToolTipText());
    }

    @Test
    void testDimmedAlpha() {
        DimmedIcon icon = (DimmedIcon) UIManager.getIcon("MultiSortHeader.ascendingIcon.dimmed");
        assertEquals(0.35f, icon.getAlpha());
        UIManager.put("MultiSortHeader.dimmedAlpha", 0.5f);
        assertEquals(0.5f, icon.getAlpha());
        assertEquals("MultiSortHeader.ascendingIcon", icon.getIconKey());
    }

    @Test
    void testHollowAndFilledPixels() {
        Color c = Color.red;
        boolean[][] filled = pixels(new SortArrowIcon(true, c, false));
        boolean[][] hollow = pixels(new SortArrowIcon(true, c, true));
        // apex and base are the same; inside is empty only in hollow
        int apexX = 7 + 2;
        assertTrue(filled[0][apexX] && hollow[0][apexX]);
        for (int x = apexX - 4; x <= apexX + 4; x++) {
            assertTrue(filled[4][x] && hollow[4][x], "base " + x);
        }
        assertTrue(filled[2][apexX]);
        assertFalse(hollow[2][apexX], "hollow inside");
        assertTrue(hollow[2][apexX - 2] && hollow[2][apexX + 2], "hollow sides");
        // descending: base on top
        boolean[][] down = pixels(new SortArrowIcon(false, c, true));
        assertTrue(down[0][apexX - 4] && down[0][apexX + 4] && down[4][apexX]);
        assertFalse(down[2][apexX]);
    }

    private static boolean[][] pixels(Icon icon) {
        BufferedImage img = new BufferedImage(icon.getIconWidth(), icon.getIconHeight(),
                                              BufferedImage.TYPE_INT_ARGB);
        var g = img.createGraphics();
        icon.paintIcon(null, g, 0, 0);
        g.dispose();
        boolean[][] p = new boolean[img.getHeight()][img.getWidth()];
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                p[y][x] = (img.getRGB(x, y) >>> 24) != 0;
            }
        }
        return p;
    }

    @Test
    void testPrimaryColorFollowsHeaderBackground() {
        assertEquals(Color.decode("#2f4d61"), UIManager.getColor("MultiSortHeader.color"));
        Object bg = UIManager.get("TableHeader.background");
        try {
            UIManager.put("TableHeader.background", Color.darkGray);
            assertEquals(Color.decode("#a9c1d6"), UIManager.getColor("MultiSortHeader.color"));
        } finally {
            UIManager.put("TableHeader.background", null);
        }
        assertEquals(bg, UIManager.get("TableHeader.background"));
    }

    @Test
    void testNimbusKeepsRenderer() throws Exception {
        UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
        try {
            JTable t = new JTable(2, 2);
            t.getTableHeader().setDefaultRenderer(renderer);
            t.updateUI();
            assertSame(renderer, t.getTableHeader().getDefaultRenderer());
        } finally {
            UIManager.setLookAndFeel("javax.swing.plaf.metal.MetalLookAndFeel");
        }
    }

    @Test
    void testApplicationValueKept() {
        Icon mine = new SortArrowIcon(true, Color.red);
        Object old = UIManager.get("MultiSortHeader.ascendingIcon-1");
        UIManager.put("MultiSortHeader.ascendingIcon-1", mine);
        try {
            MultiSortHeaderRenderer.installDefaults();
            assertSame(mine, UIManager.getIcon("MultiSortHeader.ascendingIcon-1"));
            // dimmed refers to the base key, so the application's icon is dimmed
            assertSame(mine, ((DimmedIcon) UIManager.getIcon(
                    "MultiSortHeader.ascendingIcon-1.dimmed")).getIcon());
        } finally {
            UIManager.put("MultiSortHeader.ascendingIcon-1", old);
        }
    }
}
