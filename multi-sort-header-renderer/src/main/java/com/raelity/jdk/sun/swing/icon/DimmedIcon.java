/*
 * This code is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License version 2 only, as
 * published by the Free Software Foundation, with the Classpath exception
 * (see the LICENSE file that accompanied this code).
 */
package com.raelity.jdk.sun.swing.icon;

import java.awt.AlphaComposite;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.Objects;

import javax.swing.Icon;
import javax.swing.UIManager;

/**
 * An icon that paints another icon with reduced opacity.
 * The other icon is either given directly, or named by a {@link UIManager}
 * key that is looked up every time this icon is painted or measured;
 * with a key, a change to the UIManager value is picked up without
 * creating a new {@code DimmedIcon}.
 * <p>
 * A subclass may override {@link #getAlpha()}, for example to read the
 * alpha from the UIManager.
 *
 * @since 2.0.0
 */
public class DimmedIcon implements Icon {
    private final Icon icon;
    private final String iconKey;
    private final float alpha;

    /**
     * Creates an icon that paints {@code icon} with the given alpha.
     * @param icon the icon to dim, not null
     * @param alpha opacity, 0 (invisible) to 1 (unchanged)
     */
    public DimmedIcon(Icon icon, float alpha) {
        this.icon = Objects.requireNonNull(icon, "icon");
        this.iconKey = null;
        this.alpha = checkAlpha(alpha);
    }

    /**
     * Creates an icon that paints the UIManager icon {@code iconKey}
     * with the given alpha. The key is looked up when painted or measured;
     * if there is no such icon, nothing is painted and the size is 0.
     * @param iconKey the UIManager key of the icon to dim, not null
     * @param alpha opacity, 0 (invisible) to 1 (unchanged)
     */
    public DimmedIcon(String iconKey, float alpha) {
        this.icon = null;
        this.iconKey = Objects.requireNonNull(iconKey, "iconKey");
        this.alpha = checkAlpha(alpha);
    }

    private static float checkAlpha(float alpha) {
        if (!(alpha >= 0f && alpha <= 1f)) {
            throw new IllegalArgumentException("alpha " + alpha);
        }
        return alpha;
    }

    /**
     * Returns the icon that is dimmed: the icon given to the constructor,
     * or the current UIManager icon of the key given to the constructor.
     * @return the icon, null if the key has no icon
     */
    public Icon getIcon() {
        return icon != null ? icon : UIManager.getIcon(iconKey);
    }

    /**
     * Returns the UIManager key of the dimmed icon.
     * @return the key, null if the icon was given directly
     */
    public String getIconKey() {
        return iconKey;
    }

    /**
     * Returns the opacity used to paint the icon. The default returns
     * the alpha given to the constructor; it is called every time the
     * icon is painted.
     * @return the alpha, 0 (invisible) to 1 (unchanged)
     */
    public float getAlpha() {
        return alpha;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Icon base = getIcon();
        if (base == null) {
            return;
        }
        float a = Math.max(0f, Math.min(1f, getAlpha()));
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setComposite(AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER, a));
            base.paintIcon(c, g2, x, y);
        } finally {
            g2.dispose();
        }
    }

    @Override
    public int getIconWidth() {
        Icon base = getIcon();
        return base == null ? 0 : base.getIconWidth();
    }

    @Override
    public int getIconHeight() {
        Icon base = getIcon();
        return base == null ? 0 : base.getIconHeight();
    }
}
