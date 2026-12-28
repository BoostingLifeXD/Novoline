package cc.novoline.gui.group2;

import cc.novoline.gui.label.Label;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.Objects;

import static cc.novoline.utils.RenderUtils.drawRoundedRect;

/**
 * @author xDelsy
 */
public abstract class AbstractRoundedGroupWithTitle extends AbstractGroupWithTitle implements RoundedGroupWithTitle {

    /* fields */
    protected int radius;

    /* constructors */
    public AbstractRoundedGroupWithTitle(@Nullable Label title, int radius, int color, int x, int y, int width,
                                         int height) {
        super(title, color, x, y, width, height);
        this.radius = radius;
    }

    /* methods */
    @Override
    public void onDraw(int mouseX, int mouseY) {
        drawRoundedRect(this.x, this.y, this.width, this.height, this.radius, this.color);

        updateTitlePositionIfPresent();

        if (this.title != null) {
            this.title.draw(mouseX, mouseY);
        }
    }

    //region Lombok
    @Override
    public int getRadius() {
        return this.radius;
    }

    @Override
    public void setRadius(int radius) {
        this.radius = radius;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AbstractRoundedGroupWithTitle)) return false;
        if (!super.equals(o)) return false;
        final AbstractRoundedGroupWithTitle that = (AbstractRoundedGroupWithTitle) o;
        return this.radius == that.radius;
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), this.radius);
    }

    @Override
    public String toString() {
        return "AbstractRoundedGroupWithTitle{" + "title=" + this.title + ", radius=" + this.radius + ", color=" + this.color + ", width=" + this.width + ", height=" + this.height + ", visible=" + this.visible + ", x=" + this.x + ", y=" + this.y + '}';
    }
    //endregion

}
