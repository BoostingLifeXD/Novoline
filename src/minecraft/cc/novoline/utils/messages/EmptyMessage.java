package cc.novoline.utils.messages;

import net.minecraft.util.ChatStyle;
import net.minecraft.util.IChatComponent;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Collections;
import java.util.Iterator;
import java.util.Spliterator;
import java.util.Spliterators;

/**
 * @author xDelsy
 */
final class EmptyMessage extends Message {

    private EmptyMessage(ChatStyle style) {
        super.setChatStyle(style);
        siblings = Collections.emptyList();
    }

    static EmptyMessage get() {
        return new EmptyMessage(new ChatStyle());
    }

    @Override
    public EmptyMessage createCopy() {
        return new EmptyMessage(getChatStyle().createShallowCopy());
    }

    @Override
    public IChatComponent appendSibling(IChatComponent component) {
        throw new UnsupportedOperationException();
    }

    @Override
    public IChatComponent appendText(String text) {
        throw new UnsupportedOperationException();
    }

    @Override
    public IChatComponent setChatStyle(ChatStyle style) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Spliterator<IChatComponent> spliterator() {
        return Spliterators.emptySpliterator();
    }

    @Override
    @NonNull
    public Iterator<IChatComponent> iterator() {
        return Collections.emptyIterator();
    }

    @Override
    public @NonNull String toString() {
        return "Message{}";
    }

}
