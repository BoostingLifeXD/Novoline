package cc.novoline.gui.group2;

import cc.novoline.gui.label.Label;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * @author xDelsy
 */
public final class BasicRoundedGroupWithTitle extends AbstractRoundedGroupWithTitle {

    public BasicRoundedGroupWithTitle(@Nullable Label title, int radius, int x, int y, int width, int height) {
        this(title, radius, 0x88FFFFFF, x, y, width, height);
    }

    public BasicRoundedGroupWithTitle(@Nullable Label title, int radius, int color, int x, int y, int width, int height) {
        super(title, radius, color, x, y, width, height);
    }

}
