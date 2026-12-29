package cc.novoline.auth;

import cc.novoline.auth.IrcAdminCommands.Type;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Shared between the poll worker, moderation workers and the chat thread. */
final class IrcMutes {
    private enum Change { CHECKING, MUTE, UNMUTE, PROTECTED }

    private final Set<String> muted = new HashSet<>();
    // One outstanding change per target. Remember promotions only for its lifetime.
    private final Map<String, Change> pending = new HashMap<>();

    synchronized boolean begin(String target) {
        return pending.putIfAbsent(IrcCodec.normalizeUsername(target), Change.CHECKING) == null;
    }

    /** Returns a denial message, or null if the fresh roster permits the request. */
    synchronized String checkRoles(Type type, String username, String target, Map<String, String> roles) {
        final String key = IrcCodec.normalizeUsername(target);
        final String role = roles.get(key);
        if (UserRole.ADMIN.equals(role)) {
            protect(key);
        }
        if ((type != Type.MUTE && type != Type.UNMUTE)
                || !IrcAdminCommands.canExecute(type, roles.get(IrcCodec.normalizeUsername(username)))) {
            return IrcAdminCommands.permissionDeniedMessage();
        }
        if (pending.get(key) == Change.PROTECTED) {
            return IrcAdminCommands.protectedTargetMessage();
        }
        if (pending.get(key) != Change.CHECKING || !IrcAdminCommands.canBeMuted(role)) {
            return IrcAdminCommands.unknownTargetMessage(target);
        }
        pending.put(key, type == Type.MUTE ? Change.MUTE : Change.UNMUTE);
        return null;
    }

    synchronized boolean finish(String target, boolean accepted) {
        final String key = IrcCodec.normalizeUsername(target);
        final Change change = pending.remove(key);
        if (!accepted || (change != Change.MUTE && change != Change.UNMUTE)) {
            return false;
        }
        if (change == Change.MUTE) {
            muted.add(key);
        } else {
            muted.remove(key);
        }
        return true;
    }

    private void protect(String key) {
        muted.remove(key);
        pending.replace(key, Change.PROTECTED);
    }

    synchronized boolean shouldHide(String username, String role) {
        final String key = IrcCodec.normalizeUsername(username);
        final String group = UserRole.canonical(role);
        if (UserRole.ADMIN.equals(group)) {
            protect(key);
            return false;
        }
        return group != null && muted.contains(key);
    }
}
