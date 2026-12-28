package cc.novoline.gui.screen.alt.login;

import cc.novoline.gui.screen.alt.login.exception.AltLoginException;
import net.minecraft.util.Session;

/**
 * @author xDelsy
 */
public interface AltLoginListener {

    void onLoginSuccess(AltType altType, Session session);

    void onLoginFailed(AltLoginException exception);

}
