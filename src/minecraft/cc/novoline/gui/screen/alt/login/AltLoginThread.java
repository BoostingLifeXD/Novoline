package cc.novoline.gui.screen.alt.login;

import cc.novoline.gui.screen.alt.login.exception.AltLoginException;
import cc.novoline.gui.screen.alt.repository.credential.AltCredential;
import cc.novoline.utils.thealtening.TheAlteningAuthentication;
import cc.novoline.utils.thealtening.service.AlteningServiceType;
import com.mojang.authlib.Agent;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.exceptions.AuthenticationException;
import com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService;
import com.mojang.authlib.yggdrasil.YggdrasilUserAuthentication;
import net.minecraft.util.Session;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.net.Proxy;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

public final class AltLoginThread {

    private static final TheAlteningAuthentication MOJANG = TheAlteningAuthentication.mojang();
    private static final Object AUTHENTICATION_LOCK = new Object();

    /* fields */
    @NonNull
    public final AltCredential credentials;
    @NonNull
    private final AltLoginListener handler;
    private final AtomicBoolean started = new AtomicBoolean();

    // constructors
    public AltLoginThread(@NonNull AltCredential credential, @NonNull AltLoginListener handler) {
        this.credentials = Objects.requireNonNull(credential, "credential");
        this.handler = Objects.requireNonNull(handler, "handler");
    }

    /* methods */
    @NonNull
    public Session run() throws AltLoginException {
        startOnce();
        return executeLogin();
    }

    @NonNull
    public CompletableFuture<Session> start() {
        startOnce();

        final CompletableFuture<Session> future = new CompletableFuture<>();
        final Thread loginThread = new Thread(() -> {
            try {
                future.complete(executeLogin());
            } catch (AltLoginException exception) {
                future.completeExceptionally(exception);
            } catch (RuntimeException exception) {
                future.completeExceptionally(exception);
            }
        }, "novoline-alt-login");

        loginThread.setDaemon(true);
        future.whenComplete((session, throwable) -> {
            if (future.isCancelled()) {
                loginThread.interrupt();
            }
        });
        loginThread.start();
        return future;
    }

    private void startOnce() {
        if (!this.started.compareAndSet(false, true)) {
            throw new IllegalStateException("An alt login can only be started once");
        }
    }

    @NonNull
    private Session executeLogin() throws AltLoginException {
        try {
            checkInterrupted();

            final String password = !this.credentials.getLogin().endsWith("@alt.com") ?
                    this.credentials.getPassword() :
                    "1";

            if (password == null) {
                final Session crackedSession = new Session(this.credentials.getLogin(), "", "", "mojang");

                this.handler.onLoginSuccess(AltType.CRACKED, crackedSession);
                return crackedSession;
            }

            final Session session = createSession(this.credentials.getLogin(), password);

            checkInterrupted();

            this.handler.onLoginSuccess(AltType.PREMIUM, session);
            return session;
        } catch (AltLoginException exception) {
            notifyLoginFailed(exception);
            throw exception;
        }
    }

    private void checkInterrupted() throws AltLoginException {
        if (Thread.currentThread().isInterrupted()) {
            throw new AltLoginException("Alt login was interrupted", new InterruptedException());
        }
    }

    private void notifyLoginFailed(AltLoginException exception) {
        try {
            this.handler.onLoginFailed(exception);
        } catch (RuntimeException callbackException) {
            exception.addSuppressed(callbackException);
        }
    }

    @NonNull
    public static Session createSession(String username, String password) throws AltLoginException {
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(password, "password");

        try {
            synchronized (AUTHENTICATION_LOCK) {
                if (Thread.currentThread().isInterrupted()) {
                    throw new AltLoginException("Alt login was interrupted", new InterruptedException());
                }

                MOJANG.updateService(username.endsWith("@alt.com") ?
                        AlteningServiceType.THEALTENING : AlteningServiceType.MOJANG);

                final YggdrasilAuthenticationService service = new YggdrasilAuthenticationService(Proxy.NO_PROXY, "");
                final YggdrasilUserAuthentication auth = (YggdrasilUserAuthentication) service
                        .createUserAuthentication(Agent.MINECRAFT);

                auth.setUsername(username);
                auth.setPassword(password);
                auth.logIn();
                final GameProfile selectedProfile = auth.getSelectedProfile();
                if (selectedProfile == null || selectedProfile.getName() == null || selectedProfile.getId() == null) {
                    throw new AltLoginException("Authentication returned no usable profile");
                }

                return new Session(selectedProfile.getName(), selectedProfile.getId().toString(),
                        auth.getAuthenticatedToken(), "mojang");
            }
        } catch (AuthenticationException e) {
            if (Thread.currentThread().isInterrupted()) {
                throw new AltLoginException("Alt login was interrupted", new InterruptedException());
            }
            throw new AltLoginException("Authentication failed", e);
        } catch (RuntimeException e) {
            if (Thread.currentThread().isInterrupted()) {
                throw new AltLoginException("Alt login was interrupted", new InterruptedException());
            }
            throw new AltLoginException("Authentication failed", e);
        }
    }

}
