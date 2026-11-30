package com.ironsuits;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

public class ClientEvents {

    public static final KeyMapping REPULSOR = key("key.ironmod.repulsor", GLFW.GLFW_KEY_R);
    public static final KeyMapping SPECIAL = key("key.ironmod.special", GLFW.GLFW_KEY_G);
    public static final KeyMapping UTILITY = key("key.ironmod.utility", GLFW.GLFW_KEY_V);
    public static final KeyMapping ULTIMATE = key("key.ironmod.ultimate", GLFW.GLFW_KEY_B);

    private static KeyMapping key(String name, int code) {
        return new KeyMapping(name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, code, "key.categories.ironmod");
    }

    /** состояние полёта локального игрока */
    static boolean flying = false;
    static int hiss = 0;
    /** наклон тела вперёд: [предыдущий, текущий] по id игрока */
    static final Map<Integer, float[]> LEAN = new HashMap<>();

    @Mod.EventBusSubscriber(modid = IronMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ModBus {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent e) {
            e.register(REPULSOR);
            e.register(SPECIAL);
            e.register(UTILITY);
            e.register(ULTIMATE);
        }

        @SubscribeEvent
        public static void overlays(RegisterGuiOverlaysEvent e) {
            e.registerAboveAll("suit_hud", (gui, g, pt, sw, sh) -> {
                Minecraft mc = Minecraft.getInstance();
                LocalPlayer p = mc.player;
                if (p == null || mc.options.hideGui) return;
                Suit s = Suit.worn(p);
                if (s == null) return;

                Font f = mc.font;
                int x = 8, y = 8, w = 170, h = 94;
                g.fill(x, y, x + w, y + h, 0x99000000);
                g.fill(x, y, x + 2, y + h, s.hud);

                String title = Component.translatable("suit.ironmod." + s.id).getString() + "  ONLINE";
                g.drawString(f, title, x + 7, y + 4, s.hud, false);

                String[] keys = {"R", "G", "V", "B"};
                String[] ids = {"r", "g", "v", "b"};
                EquipmentSlot[] sl = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
                for (int i = 0; i < 4; i++) {
                    int ry = y + 16 + i * 15;
                    float ready = 1f - p.getCooldowns().getCooldownPercent(p.getItemBySlot(sl[i]).getItem(), pt);
                    String name = Component.translatable("ability.ironmod." + s.id + "." + ids[i]).getString();
                    g.drawString(f, "[" + keys[i] + "] " + name, x + 7, ry,
                            ready >= 0.99f ? 0xFFFFFFFF : 0xFF888888, false);
                    bar(g, x + 7, ry + 10, w - 14, ready, s.hud);
                }
                String info = "ALT " + (int) p.getY() + "   SPD " + (int) (p.getDeltaMovement().length() * 20) + " m/s";
                g.drawString(f, info, x + 7, y + 79, 0xFFAAAAAA, false);
            });
        }

        private static void bar(GuiGraphics g, int x, int y, int w, float v, int col) {
            g.fill(x, y, x + w, y + 3, 0xFF222222);
            g.fill(x, y, x + (int) (w * v), y + 3, col);
        }
    }

    @Mod.EventBusSubscriber(modid = IronMod.MODID, value = Dist.CLIENT)
    public static class ForgeBus {

        private static boolean pushed = false;

        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer p = mc.player;
            if (p == null || mc.level == null) { LEAN.clear(); flying = false; return; }
            if (mc.isPaused()) return;

            while (REPULSOR.consumeClick()) Network.CH.sendToServer(new Network.AbilityPacket(0));
            while (SPECIAL.consumeClick()) Network.CH.sendToServer(new Network.AbilityPacket(1));
            while (UTILITY.consumeClick()) Network.CH.sendToServer(new Network.AbilityPacket(2));
            while (ULTIMATE.consumeClick()) Network.CH.sendToServer(new Network.AbilityPacket(3));

            updatePlayers(mc);

            Suit s = Suit.worn(p);
            if (s == null) { flying = false; return; }
            flight(mc, p, s);
        }

        // ---------- полёт ----------
        private static void flight(Minecraft mc, LocalPlayer p, Suit s) {
            if (p.getAbilities().flying || p.isInWater() || p.isInLava() || p.isPassenger()
                    || p.onClimbable() || p.isFallFlying()) { flying = false; return; }

            var o = mc.options;
            boolean jump = o.keyJump.isDown(), fwd = o.keyUp.isDown(), back = o.keyDown.isDown();
            boolean left = o.keyLeft.isDown(), right = o.keyRight.isDown();
            boolean brake = o.keyShift.isDown(), boost = o.keySprint.isDown();

            if (jump) flying = true;
            if (p.onGround() && !jump) flying = false;
            if (!flying) return;

            Vec3 m = p.getDeltaMovement();
            Vec3 look = p.getLookAngle();
            Vec3 rightV = new Vec3(-look.z, 0, look.x);
            if (rightV.lengthSqr() > 1.0E-4) rightV = rightV.normalize();

            Vec3 a = Vec3.ZERO;
            if (fwd) a = a.add(look);
            if (back) a = a.add(look.scale(-0.6));
            if (left) a = a.add(rightV.scale(-0.7));
            if (right) a = a.add(rightV.scale(0.7));
            if (jump) a = a.add(0, 1, 0);
            boolean thrust = a.lengthSqr() > 1.0E-6;
            double f = s.flightSpeed;

            if (thrust) m = m.add(a.normalize().scale(0.07 * f * (boost ? 2.2 : 1.0)));

            // компенсация гравитации: на тяге зависаем, без тяги медленно планируем
            m = m.add(0, (thrust || brake) ? 0.0784 : 0.0745, 0);

            if (brake) {
                m = m.scale(0.8);
            } else if (!thrust && Math.hypot(m.x, m.z) > 0.1) {
                m = new Vec3(m.x * 1.05, m.y, m.z * 1.05); // инерция при планировании
            }

            double cap = (boost ? 1.7 : 0.9) * f;
            double sph = Math.hypot(m.x, m.z);
            if (sph > cap) { double k = cap / sph; m = new Vec3(m.x * k, m.y, m.z * k); }
            double capY = (boost ? 1.4 : 0.8) * f;
            m = new Vec3(m.x, Mth.clamp(m.y, -capY, capY), m.z);

            p.setDeltaMovement(m);
            p.fallDistance = 0;

            if (thrust) {
                hiss++;
                if (hiss % 5 == 0) {
                    p.level().playLocalSound(p.getX(), p.getY(), p.getZ(), SoundEvents.FIRE_AMBIENT,
                            SoundSource.PLAYERS, 0.5f, boost ? 1.8f : 1.3f, false);
                }
                if (boost && hiss % 10 == 0) {
                    p.level().playLocalSound(p.getX(), p.getY(), p.getZ(), SoundEvents.FIRECHARGE_USE,
                            SoundSource.PLAYERS, 0.4f, 0.8f, false);
                }
            }
        }

        // ---------- наклон и струи у ВСЕХ игроков в костюмах ----------
        private static void updatePlayers(Minecraft mc) {
            for (AbstractClientPlayer o : mc.level.players()) {
                Suit os = Suit.worn(o);
                float[] l = LEAN.computeIfAbsent(o.getId(), k -> new float[2]);
                l[0] = l[1];
                float target = 0f;
                if (os != null && !o.onGround() && !o.isInWater() && !o.isFallFlying()) {
                    Vec3 mv = new Vec3(o.getX() - o.xo, o.getY() - o.yo, o.getZ() - o.zo);
                    double sph = Math.hypot(mv.x, mv.z);
                    double sp = mv.length();
                    if (sph > 0.2) target = (float) Math.min(80.0, 20.0 + sph * 55.0);
                    if (sp > 0.12) jet(o, os, l[1], sp, mv);
                }
                l[1] += (target - l[1]) * 0.25f;
            }
        }

        /** точка в системе координат тела игрока с учётом наклона */
        private static Vec3 bodyPoint(Player o, float lean, double lx, double ly, double lz) {
            double yaw = Math.toRadians(o.yBodyRot);
            double beta = Math.toRadians(lean);
            double ry = ly - 0.8;
            double y2 = ry * Math.cos(beta) - lz * Math.sin(beta);
            double z2 = ry * Math.sin(beta) + lz * Math.cos(beta);
            Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
            Vec3 rgt = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
            return o.position().add(0, 0.8 + y2, 0).add(fwd.scale(z2)).add(rgt.scale(lx));
        }

        private static void jet(Player o, Suit s, float lean, double sp, Vec3 mv) {
            Vec3 back = mv.normalize().scale(-1);
            ParticleOptions flame = switch (s) {
                case STEALTH -> ParticleTypes.SOUL_FIRE_FLAME;
                case ARCTIC -> ParticleTypes.SNOWFLAKE;
                default -> ParticleTypes.FLAME;
            };
            double[][] emit = {
                    {-0.15, 0.05, 0.0}, {0.15, 0.05, 0.0},      // ступни
                    {-0.20, 1.10, -0.30}, {0.20, 1.10, -0.30},  // ранец
                    {-0.40, 0.35, 0.0}, {0.40, 0.35, 0.0}       // ладони
            };
            for (int i = 0; i < emit.length; i++) {
                Vec3 pt = bodyPoint(o, lean, emit[i][0], emit[i][1], emit[i][2]);
                int n = (i < 4) ? 2 : 1;
                for (int k = 0; k < n; k++) {
                    o.level().addParticle(flame, pt.x, pt.y, pt.z,
                            back.x * 0.15 + (o.getRandom().nextDouble() - 0.5) * 0.04,
                            back.y * 0.15 + (o.getRandom().nextDouble() - 0.5) * 0.04,
                            back.z * 0.15 + (o.getRandom().nextDouble() - 0.5) * 0.04);
                }
                if (i < 2) o.level().addParticle(ParticleTypes.SMOKE, pt.x, pt.y, pt.z,
                        back.x * 0.05, back.y * 0.05, back.z * 0.05);
            }
            if (sp > 1.3) {
                Vec3 c = bodyPoint(o, lean, 0, 0.9, 0);
                o.level().addParticle(ParticleTypes.CLOUD, c.x, c.y, c.z, back.x * 0.1, back.y * 0.1, back.z * 0.1);
            }
        }

        // ---------- эффекты камеры и рендера ----------
        @SubscribeEvent
        public static void fov(ComputeFovModifierEvent e) {
            if (!flying) return;
            double sp = e.getPlayer().getDeltaMovement().length();
            float add = (float) Math.min(0.3, Math.max(0.0, sp - 0.5) * 0.3);
            e.setNewFovModifier(e.getNewFovModifier() * (1f + add));
        }

        @SubscribeEvent
        public static void renderPre(RenderPlayerEvent.Pre e) {
            pushed = false;
            Player pl = e.getEntity();
            float[] l = LEAN.get(pl.getId());
            if (l == null) return;
            float lean = Mth.lerp(e.getPartialTick(), l[0], l[1]);
            if (lean < 1f) return;
            PoseStack ps = e.getPoseStack();
            float yaw = Mth.rotLerp(e.getPartialTick(), pl.yBodyRotO, pl.yBodyRot);
            ps.pushPose();
            ps.translate(0, 0.8, 0);
            ps.mulPose(Axis.YP.rotationDegrees(-yaw));
            ps.mulPose(Axis.XP.rotationDegrees(lean));
            ps.mulPose(Axis.YP.rotationDegrees(yaw));
            ps.translate(0, -0.8, 0);
            pushed = true;
            // ноги не «бегут» в воздухе
            pl.animationSpeed = 0f;
            pl.animationSpeedOld = 0f;
        }

        @SubscribeEvent
        public static void renderPost(RenderPlayerEvent.Post e) {
            if (pushed) {
                e.getPoseStack().popPose();
                pushed = false;
            }
        }
    }
}
