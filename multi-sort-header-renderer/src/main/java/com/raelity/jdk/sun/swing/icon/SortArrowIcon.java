/*
 * Copyright (c) 2005, 2014, Oracle and/or its affiliates. All rights reserved.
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
//package sun.swing.icon;
package com.raelity.jdk.sun.swing.icon;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.io.Serializable;
import javax.swing.Icon;
import javax.swing.UIManager;
import javax.swing.plaf.UIResource;

/**
 * Sorting icon: a small triangle, 17 x 7 pixels including padding.
 * The triangle is filled, or, since 2.0.0, drawn as an outline (hollow).
 * From jdk-21/java.desktop/sun/swing/icon/SortArrowIcon 
 */
@SuppressWarnings("serial") // JDK-implementation class
public class SortArrowIcon implements Icon, UIResource, Serializable {
    // Height of the arrow, the width is ARROW_HEIGHT
    private static final int ARROW_HEIGHT = 5;

    // Amount of pad to left of arrow
    private static final int X_PADDING = 7;

    // Sort direction
    private boolean ascending;

    // The Color to use, may be null indicating colorKey should be used
    private Color color;

    // If non-null indicates the color should come from the UIManager with
    // this key.
    private String colorKey;

    // Draw only the outline of the arrow
    private boolean hollow;

    /**
     * Creates a <code>SortArrowIcon</code>.
     *
     * @param ascending if true, icon respresenting ascending sort, otherwise
     *        descending
     * @param color the color to render the icon
     */
    public SortArrowIcon(boolean ascending, Color color) {
        this(ascending, color, false);
    }

    /**
     * Creates a <code>SortArrowIcon</code>.
     *
     * @param ascending if true, icon respresenting ascending sort, otherwise
     *        descending
     * @param color the color to render the icon
     * @param hollow if true, draw only the outline of the arrow
     * @since 2.0.0
     */
    public SortArrowIcon(boolean ascending, Color color, boolean hollow) {
        this.ascending = ascending;
        this.hollow = hollow;
        this.color = color;
        if (color == null) {
            throw new IllegalArgumentException();
        }
    }

    /**
     * Creates a <code>SortArrowIcon</code>.
     *
     * @param ascending if true, icon respresenting ascending sort, otherwise
     *        descending
     * @param colorKey the key used to find color in UIManager
     */
    public SortArrowIcon(boolean ascending, String colorKey) {
        this(ascending, colorKey, false);
    }

    /**
     * Creates a <code>SortArrowIcon</code>.
     *
     * @param ascending if true, icon respresenting ascending sort, otherwise
     *        descending
     * @param colorKey the key used to find color in UIManager,
     *        looked up each time the icon is painted
     * @param hollow if true, draw only the outline of the arrow
     * @since 2.0.0
     */
    public SortArrowIcon(boolean ascending, String colorKey, boolean hollow) {
        this.ascending = ascending;
        this.hollow = hollow;
        this.colorKey = colorKey;
        if (colorKey == null) {
            throw new IllegalArgumentException();
        }
    }

    /**
     * Is the arrow drawn as an outline.
     * @return true if hollow
     * @since 2.0.0
     */
    public boolean isHollow() {
        return hollow;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Color color = getColor();
        if (color == null) {
            return;
        }
        g.setColor(color);
        int startX = X_PADDING + x + ARROW_HEIGHT / 2;
        // Apex at startY, each following line one pixel wider on each side;
        // the last line is the base of the triangle.
        int startY = ascending ? y : y + ARROW_HEIGHT - 1;
        int dir = ascending ? 1 : -1;
        g.fillRect(startX, startY, 1, 1);
        for (int line = 1; line < ARROW_HEIGHT; line++) {
            int lineY = startY + dir * line;
            if (hollow && line < ARROW_HEIGHT - 1) {
                g.fillRect(startX - line, lineY, 1, 1);
                g.fillRect(startX + line, lineY, 1, 1);
            } else {
                g.fillRect(startX - line, lineY, line + line + 1, 1);
            }
        }
    }

    @Override
    public int getIconWidth() {
        return X_PADDING + ARROW_HEIGHT * 2;
    }

    @Override
    public int getIconHeight() {
        return ARROW_HEIGHT + 2;
    }

    private Color getColor() {
        if (color != null) {
            return color;
        }
        return UIManager.getColor(colorKey);
    }
}
