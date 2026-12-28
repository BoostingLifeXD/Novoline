package cc.novoline.modules.visual;

import cc.novoline.Novoline;
import cc.novoline.events.EventTarget;
import cc.novoline.events.events.Render2DEvent;
import cc.novoline.events.events.Render3DEvent;
import cc.novoline.events.events.RenderNameTagEvent;
import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.gui.screen.setting.SettingType;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.PlayerManager;
import cc.novoline.modules.combat.KillAura;
import cc.novoline.modules.configurations.annotation.Property;
import cc.novoline.modules.configurations.property.object.BooleanProperty;
import cc.novoline.modules.configurations.property.object.IntProperty;
import cc.novoline.modules.configurations.property.object.ListProperty;
import cc.novoline.modules.configurations.property.object.StringProperty;
import cc.novoline.modules.player.Freecam;
import cc.novoline.utils.RenderUtils;
import cc.novoline.utils.Timer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemTool;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.lwjgl.BufferUtils;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.glu.GLU;

import java.awt.*;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;

import static cc.novoline.gui.screen.setting.SettingType.COMBOBOX;
import static cc.novoline.modules.PlayerManager.EnumPlayerType.FRIEND;
import static cc.novoline.modules.PlayerManager.EnumPlayerType.TARGET;
import static cc.novoline.modules.configurations.property.object.PropertyFactory.*;
import static cc.novoline.utils.PlayerUtils.inTeamWithMinecraftPlayer;
import static cc.novoline.utils.fonts.impl.Fonts.SFBOLD.SFBOLD_18.SFBOLD_18;
import static cc.novoline.utils.fonts.impl.Fonts.SFBOLD.SFBOLD_20.SFBOLD_20;
import static net.minecraft.util.EnumChatFormatting.*;

public final class Nametags extends AbstractModule {

    /* fields */
    private final List<Player> validEntities = new ArrayList<>();

    /* properties @off */
    @Property("render-distance")
    private final IntProperty renderDistance = createInt(192).minimum(4).maximum(256);
    @Property("tag-font")
    private final StringProperty tagFont = createString("Client").acceptableValues("Client", "Vanilla");
    @Property("content")
    private final ListProperty<String> content = createList("Distance").acceptableValues("Distance", "Armor");
    @Property("additions")
    private final ListProperty<String> additions = createList("Background").acceptableValues("Background", "Health");
    @Property("health-type")
    private final StringProperty healthType = createString("Bar").acceptableValues("Bar", "Value");
    @Property("background-alpha")
    private final IntProperty backgroundAlpha = createInt(100).minimum(50).maximum(255);
    @Property("only-targets")
    private final BooleanProperty onlyTargets = booleanFalse();

    /* constructors @on */
    public Nametags(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "Nametags", "Nametags", Keyboard.KEY_NONE, EnumModuleType.VISUALS);
        Manager.put(new Setting("NAMETAGS_FONT", "Nametags Font", COMBOBOX, this, tagFont));
        Manager.put(new Setting("NAMETAGS_RENDER_DIST", "Render distance", SettingType.SLIDER, this, this.renderDistance, 4));
        Manager.put(new Setting("NAMETAGS_CONTENT", "Content", SettingType.SELECTBOX, this, this.content));
        Manager.put(new Setting("NAMETAGS_ADDITIONS", "Additions", SettingType.SELECTBOX, this, this.additions));
        Manager.put(new Setting("NAMETAGS_BG_ALPHA", "Background Alpha", SettingType.SLIDER, this, this.backgroundAlpha, 5, () -> additions.get().contains("Background")));
        Manager.put(new Setting("NAMETAGS_HEALTH", "Health Type", SettingType.COMBOBOX, this, this.healthType, () -> additions.get().contains("Health")));
        Manager.put(new Setting("ONLY_TAR", "Only targets", SettingType.CHECKBOX, this, this.onlyTargets));
    }

    /* methods */
    @Override
    public void onDisable() {
        this.validEntities.clear();
    }

    private boolean shouldRender(Entity entity) {
        if (!(entity instanceof EntityPlayer) || mc.player == null || entity == mc.player
                || entity == getModule(Freecam.class).getFreecamEntity() || !entity.isEntityAlive()
                || entity.isInvisible() || entity.getName() == null || entity.getName().trim().isEmpty()) return false;

        if (novoline.getPlayerManager().getType(entity.getName()) != TARGET
                && (onlyTargets.get() || mc.player.getDistanceToEntity(entity) > renderDistance.get())) return false;

        return !entity.getDisplayName().getFormattedText().contains("NPC")
                && !entity.getDisplayName().getUnformattedText().equalsIgnoreCase(entity.getName());
    }

    /* events */
    @EventTarget
    public void onNameTagRender(RenderNameTagEvent event) {
        if (shouldRender(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventTarget
    public void onRender2D(Render2DEvent render2DEvent) {
        if (mc.player != null && mc.world != null) validEntities.forEach(Player::render);
    }

    @EventTarget
    private void onRender(Render3DEvent event) {
        validEntities.clear();
        if (mc.world == null || mc.player == null) return;
        for (EntityPlayer entity : mc.world.getPlayerEntities()) {
            if (!shouldRender(entity)) continue;
            Player player = new Player(entity);
            final float x = (float) (player.entity.lastTickPosX + (player.entity.posX - player.entity.lastTickPosX) * event.getPartialTicks() - this.mc.getRenderManager().renderPosX), //
                    y = (float) (player.entity.lastTickPosY + 2.3 + (player.entity.posY + 2.3 - (player.entity.lastTickPosY + 2.3)) * event.getPartialTicks() - this.mc.getRenderManager().renderPosY), //
                    z = (float) (player.entity.lastTickPosZ + (player.entity.posZ - player.entity.lastTickPosZ) * event.getPartialTicks() - this.mc.getRenderManager().renderPosZ);
            player.positions = player.convertTo2D(x, y, z);
            if (player.positions != null && player.positions[2] >= 0 && player.positions[2] < 1) {
                validEntities.add(player);
            }
        }
    }

    private Timer tpTimer = new Timer();

    private class Player {

        private final EntityPlayer entity;
        private double[] positions;

        public Player(EntityPlayer entity) {
            this.entity = entity;
        }

        void render() {
            GL11.glPushMatrix();
            try {
                drawTag();
            } finally {
                GlStateManager.enableDepth();
                GL11.glPopMatrix();
            }
        }

        private void drawTag() {
            final ScaledResolution scaledResolution = new ScaledResolution(Minecraft.getInstance());
            final PlayerManager.EnumPlayerType type = Novoline.getInstance().getPlayerManager().getType(this.entity.getName());
            final float x = (float) (this.positions[0] / scaledResolution.getScaleFactor()), //
                    y = (float) (this.positions[1] / scaledResolution.getScaleFactor()), //
                    z = (float) (this.positions[2] / scaledResolution.getScaleFactor());

            final List<String> contentA = getModule(Nametags.class).getContent().get(), //
                    additions = getModule(Nametags.class).getAdditions().get();
            final String health = additions.contains("Health") ? getModule(Nametags.class).getHealthType().equalsIgnoreCase("Value") ? " " + (int) (this.entity.getHealth() + this.entity.getAbsorptionAmount()) : "" : "";//
            final String distance = contentA.contains("Distance") ? " " + (int) Minecraft.getInstance().player.getDistanceToEntity(this.entity) + "m" : "";
            String formattedName = this.entity.getDisplayName().getFormattedText();
//            UserEntity user = novoline.getIRC().getUserManager().findByNickname(this.entity.getName());
//
//            if (!this.entity.getName().isEmpty() && user != null) {
//                formattedName += " \u00A77(\u00A7b" + user.getUsername() + "\u00A77)\u00A7r";
//            }

            GL11.glTranslatef(x, y, z);

            float amp = 1;
            switch (Minecraft.getInstance().gameSettings.guiScale) {
                case 0:
                    amp = 0.5F;
                    break;
                case 1:
                    amp = 2.0F;
                    break;
                case 3:
                    amp = 0.6666666666666667F;
            }


            ScaledResolution res = new ScaledResolution(mc);
            double scale2 = res.getScaleFactor() / Math.pow(res.getScaleFactor(), 2.0);
            GL11.glScaled(scale2, scale2, scale2);

            GlStateManager.disableDepth();
            String content = (type == FRIEND ? AQUA + "[FRIEND] " : getModule(KillAura.class).isEnabled() && getModule(KillAura.class).getFilters().contains("Teams") && inTeamWithMinecraftPlayer(this.entity) ? GREEN + "[TEAM] " : type == TARGET ? RED + "[TARGET] " : "") + RESET + formattedName + GRAY + distance;
            int n = additions.contains("Health") && getModule(Nametags.class).getHealthType().equalsIgnoreCase("Value") ? 5 : 0;
            final float contentWidth = getStringWidth(content) / 2F;

            final ScaledResolution resolution = new ScaledResolution(Minecraft.getInstance());

            float width = resolution.getScaledWidth() / 2F;
            float height = resolution.getScaledHeight() / 2F;

            float sizePerPixelX = SFBOLD_20.stringWidth(content) / 2F * 0.5F;
            float sizePerPixelY = 15 * 0.45F;

            float xBnd1 = width / amp + sizePerPixelX;
            float xBnd2 = width / amp - sizePerPixelX;
            float yBnd1 = height / amp - sizePerPixelY;
            float yBnd2 = height / amp + sizePerPixelY;

/*            if (mc.gameSettings.thirdPersonView == 0 && this.positions[0] >= xBnd2 * 2 && this.positions[0] <= xBnd1 * 2 && this.positions[1] >= yBnd1 * 2 && this.positions[1] <= yBnd2 * 2) {
                SFBOLD_20.drawString("Middle click to teleport!", -(SFBOLD_20.stringWidth("Middle click to teleport") / 2F), -getYOffset() - 18, new Color(255,255,255).getRGB(), true);

                if (Mouse.isButtonDown(2)) {
                    if (tpTimer.delay(1000)) {
                        String command = mc.isSingleplayer() ? "/tp" : ".tp";
                        mc.player.sendChatMessage(command + " " + entity.getName());
                        tpTimer.reset();
                    }
                }
            }*/

            if (additions.contains("Background")) {
                RenderUtils.drawRect(-contentWidth - 2 - n, -8.0F - getYOffset(), getStringWidth(content + health) / 2F + //
                                (getModule(Nametags.class).getHealthType().equalsIgnoreCase("Bar") ? 2 : getStringWidth(health) - 3 - n), //
                        (additions.contains("Health") ? getModule(Nametags.class).getHealthType().equalsIgnoreCase("Bar") ? 6 : 5 : 5) - getYOffset(), //
                        new Color(type == TARGET ? 100 : 0, type == FRIEND || getModule(KillAura.class).isEnabled() //
                                && getModule(KillAura.class).getFilters().contains("Teams") && inTeamWithMinecraftPlayer(this.entity) ? 90 : 0, type == FRIEND ? 120 : //
                                inTeamWithMinecraftPlayer(this.entity) ? 15 : 0, getModule(Nametags.class).getBackgroundAlpha().get()).getRGB());
            }

            if (contentA.contains("Armor")) {
                renderArmor(this.entity);
            }

            drawString(content, -contentWidth - n, -getYOffset() - 5, new Color(255,255,255).getRGB());
            drawString(health, contentWidth - n, -getYOffset() - 5, getHealthColor());

            if (additions.contains("Health") && getModule(Nametags.class).getHealthType().equalsIgnoreCase("Bar")) {
                float absorption = entity.getAbsorptionAmount();
                float fraction = healthFraction(entity.getHealth() + absorption, entity.getMaxHealth() + absorption);
                float left = -contentWidth - 2;
                Gui.drawRect(left, 5 - getYOffset(), left + (2 * contentWidth + 4) * fraction, 6 - getYOffset(), getHealthColor());
            }

        }

        private void drawString(String string, float x, float y, int color) {
            if (tagFont.get().equalsIgnoreCase("Client")) {
                SFBOLD_20.drawString(string, x, y, color);
            } else {
                mc.fontRendererObj.drawString(string, x, y, color);
            }
        }

        private float getStringWidth(String string) {
            if (tagFont.get().equalsIgnoreCase("Client")) {
                return SFBOLD_20.stringWidth(string);
            } else {
                return mc.fontRendererObj.getStringWidth(string);
            }
        }

        private float getYOffset() {
            final float distanceToEntity = Minecraft.getInstance().player.getDistanceToEntity(this.entity);

            boolean bar = healthType.equalsIgnoreCase("Bar");
            return distanceToEntity >= 110 ? distanceToEntity * (bar ? 0.058F : 0.046F)
                    : distanceToEntity * (bar ? 0.032F : 0.02F) + 4;
        }

        private int getHealthColor() {
            float fraction = healthFraction(entity.getHealth(), entity.getMaxHealth());
            return Color.HSBtoRGB(fraction / 3.0F, 1, 1) | 0xFF000000;
        }

        private double[] convertTo2D(double x, double y, double z) {
            final FloatBuffer screenCoords = BufferUtils.createFloatBuffer(3);
            final IntBuffer viewport = BufferUtils.createIntBuffer(16);
            final FloatBuffer modelView = BufferUtils.createFloatBuffer(16);
            final FloatBuffer projection = BufferUtils.createFloatBuffer(16);

            GL11.glGetFloat(2982, modelView);
            GL11.glGetFloat(2983, projection);
            GL11.glGetInteger(2978, viewport);

            final boolean result = GLU.gluProject((float) x, (float) y, (float) z, modelView, projection, viewport, screenCoords);
            return result ? new double[]{(double) screenCoords.get(0), (double) ((float) Display.getHeight() - screenCoords.get(1)), (double) screenCoords.get(2)} : null;
        }

        private void renderArmor(EntityPlayer player) {
            ItemStack[] renderStack = player.inventory.armorInventory;
            ItemStack armourStack;
            int xOffset = 0;

            for (ItemStack aRenderStack : renderStack) {
                armourStack = aRenderStack;

                if (armourStack != null) xOffset -= 8;
            }

            if (player.getCurrentEquippedItem() != null) {
                xOffset -= 8;

                final ItemStack stock = player.getCurrentEquippedItem().copy();

                if (stock.hasEffect() && (stock.getItem() instanceof ItemTool || stock.getItem() instanceof ItemArmor))
                    stock.stackSize = 1;

                renderItemStack(stock, xOffset, -25 - getYOffset() * 1.5f);
                xOffset += 16;
            }

            renderStack = player.inventory.armorInventory;

            for (int index = 3; index >= 0; index--) {
                armourStack = renderStack[index];

                if (armourStack != null) {
                    renderItemStack(armourStack, xOffset, -25 - getYOffset() * 1.5f);
                    xOffset += 16;
                }
            }

            GlStateManager.color(1, 1, 1, 1);
        }

        private void renderItemStack(final ItemStack stack, int x, float y) {
            float previousZ = mc.getRenderItem().zLevel;
            GlStateManager.pushMatrix();
            try {
                GlStateManager.depthMask(true);
                GlStateManager.clear(256);
                RenderHelper.enableStandardItemLighting();
                mc.getRenderItem().zLevel = -150.0F;
                GlStateManager.enableBlend();
                GlStateManager.enableAlpha();
                GlStateManager.enableTexture2D();
                GlStateManager.enableDepth();
                GlStateManager.scale(0.7, 0.7, 0.7);
                mc.getRenderItem().renderItemAndEffectIntoGUI(stack, x, y);
                mc.getRenderItem().renderItemOverlaysCR(SFBOLD_18, stack, x, (int) y);
            } finally {
                mc.getRenderItem().zLevel = previousZ;
                RenderHelper.disableStandardItemLighting();
                GlStateManager.enableAlpha();
                GlStateManager.disableBlend();
                GlStateManager.disableDepth();
                GlStateManager.popMatrix();
            }
        }
    }

    static float healthFraction(float health, float maximum) {
        if (!Float.isFinite(health) || !Float.isFinite(maximum) || maximum <= 0) return 0;
        return Math.max(0, Math.min(health / maximum, 1));
    }

    //region Lombok
    public List<Player> getValidEntities() {
        return this.validEntities;
    }

    public IntProperty getRenderDistance() {
        return this.renderDistance;
    }

    public ListProperty<String> getContent() {
        return this.content;
    }

    public ListProperty<String> getAdditions() {
        return this.additions;
    }

    public StringProperty getHealthType() {
        return this.healthType;
    }

    public IntProperty getBackgroundAlpha() {
        return this.backgroundAlpha;
    }

    public BooleanProperty getOnlyTargets() {
        return this.onlyTargets;
    }
    //endregion

}
