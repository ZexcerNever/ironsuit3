package com.ironsuits;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public final class Abilities {

    // ---------- простой планировщик задач (серверные тики) ----------
    private static final class Task {
        int delay; final Runnable r;
        Task(int d, Runnable r) { this.delay = d; this.r = r; }
    }
    private static final List<Task> TASKS = new ArrayList<>();

    static void later(int ticks, Runnable r) { TASKS.add(new Task(Math.max(1, ticks), r)); }

    public static void tickTasks() {
        if (TASKS.isEmpty()) return;
        List<Task> due = new ArrayList<>();
        for (Task t : TASKS) if (--t.delay <= 0) due.add(t);
        TASKS.removeAll(due);
        for (Task t : due) {
            try { t.r.run(); } catch (Exception ex) { ex.printStackTrace(); }
        }
    }

    // ---------- вход: 0=R 1=G 2=V 3=B ----------
    public static void use(ServerPlayer p, int id) {
        Suit s = Suit.worn(p);
        if (s == null) return;
        EquipmentSlot slot = switch (id) {
            case 0 -> EquipmentSlot.HEAD;
            case 1 -> EquipmentSlot.CHEST;
            case 2 -> EquipmentSlot.LEGS;
            case 3 -> EquipmentSlot.FEET;
            default -> null;
        };
        if (slot == null) return;
        Item cd = p.getItemBySlot(slot).getItem();
        if (p.getCooldowns().isOnCooldown(cd)) return;
        boolean ok = switch (id) {
            case 0 -> primary(p, s);
            case 1 -> special(p, s);
            case 2 -> utility(p, s);
            default -> ultimate(p, s);
        };
        if (ok) p.getCooldowns().addCooldown(cd, s.cooldown(id));
    }

    // ================= R: основное оружие =================
    private static boolean primary(ServerPlayer p, Suit s) {
        switch (s) {
            case MARK3 -> beam(p, s, s.repRange, s.repDmg, false, 0f, false, SoundEvents.FIRECHARGE_USE, null);
            case MARK85 -> beam(p, s, s.repRange, s.repDmg, true, 0f, false, SoundEvents.FIRECHARGE_USE, null);
            case WARMACHINE -> beam(p, s, s.repRange, s.repDmg, false, 1.3f, false, SoundEvents.BLAZE_SHOOT, null);
            case STEALTH -> beam(p, s, s.repRange, s.repDmg, true, 0f, false, null, null);
            case ARCTIC -> beam(p, s, s.repRange, s.repDmg, false, 0f, false, SoundEvents.AMETHYST_BLOCK_CHIME, e -> {
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
                e.setTicksFrozen(200);
            });
            case INFERNO -> beam(p, s, s.repRange, s.repDmg, false, 0f, true, SoundEvents.BLAZE_SHOOT, null);
        }
        return true;
    }

    // ================= G: спец-способность =================
    private static boolean special(ServerPlayer p, Suit s) {
        ServerLevel lv = p.serverLevel();
        switch (s) {
            case MARK3 -> beam(p, s, 80, 24f, true, 2.0f, true, SoundEvents.WARDEN_SONIC_BOOM, null);
            case MARK85 -> {
                lv.sendParticles(ParticleTypes.EXPLOSION_EMITTER, p.getX(), p.getY() + 1, p.getZ(), 1, 0, 0, 0, 0);
                nova(p, 9, 14f, 2.2, null, ParticleTypes.CLOUD, SoundEvents.GENERIC_EXPLODE);
                p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 300, 2));
            }
            case WARMACHINE -> missiles(p);
            case STEALTH -> cloak(p);
            case ARCTIC -> nova(p, 10, 8f, 0.8, e -> {
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 3));
                e.setTicksFrozen(400);
            }, ParticleTypes.SNOWFLAKE, SoundEvents.GLASS_BREAK);
            case INFERNO -> {
                lv.sendParticles(ParticleTypes.LAVA, p.getX(), p.getY() + 1, p.getZ(), 40, 2, 0.5, 2, 0.1);
                nova(p, 8, 10f, 1.2, e -> e.setSecondsOnFire(8), ParticleTypes.FLAME, SoundEvents.BLAZE_SHOOT);
            }
        }
        return true;
    }

    // ================= V: утилита / мобильность =================
    private static boolean utility(ServerPlayer p, Suit s) {
        return switch (s) {
            case MARK3 -> overdrive(p, s);
            case MARK85 -> nanoRepair(p);
            case WARMACHINE -> smoke(p);
            case STEALTH -> blink(p, s);
            case ARCTIC -> iceWall(p);
            case INFERNO -> flameDash(p);
        };
    }

    // ================= B: ультимейт =================
    private static boolean ultimate(ServerPlayer p, Suit s) {
        return switch (s) {
            case MARK3 -> orbital(p, s);
            case MARK85 -> swarm(p, s);
            case WARMACHINE -> carpet(p);
            case STEALTH -> assassinate(p, s);
            case ARCTIC -> blizzard(p, s);
            case INFERNO -> meteors(p);
        };
    }

    // ---------- вспомогательное ----------
    private static Vec3 aim(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition();
        Vec3 far = eye.add(p.getLookAngle().scale(range));
        BlockHitResult r = p.serverLevel().clip(new ClipContext(eye, far,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return r.getType() == HitResult.Type.MISS ? far : r.getLocation();
    }

    private static void snd(ServerPlayer p, SoundEvent e, float vol, float pitch) {
        p.serverLevel().playSound(null, p.getX(), p.getY(), p.getZ(), e, SoundSource.PLAYERS, vol, pitch);
    }

    // ---------- луч ----------
    private static void beam(ServerPlayer p, Suit s, double range, float dmg, boolean pierce,
                             float explosion, boolean fire, SoundEvent sound, Consumer<LivingEntity> onHit) {
        ServerLevel lv = p.serverLevel();
        Vec3 eye = p.getEyePosition();
        Vec3 dir = p.getLookAngle();
        BlockHitResult r = lv.clip(new ClipContext(eye, eye.add(dir.scale(range)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        double max = r.getType() == HitResult.Type.MISS ? range : r.getLocation().distanceTo(eye);

        Set<LivingEntity> hit = new HashSet<>();
        Vec3 end = eye.add(dir.scale(max));
        boolean stop = false;

        for (double d = 0.8; d <= max && !stop; d += 0.5) {
            Vec3 pos = eye.add(dir.scale(d));
            lv.sendParticles(s.dust(), pos.x, pos.y, pos.z, 2, 0.03, 0.03, 0.03, 0);
            if (((int) (d * 2)) % 4 == 0)
                lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y, pos.z, 1, 0.1, 0.1, 0.1, 0.02);
            for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(0.7),
                    x -> x != p && x.isAlive())) {
                if (hit.add(e)) {
                    e.hurt(lv.damageSources().playerAttack(p), dmg);
                    if (fire) e.setSecondsOnFire(5);
                    if (onHit != null) onHit.accept(e);
                    end = pos;
                    if (!pierce) stop = true;
                }
            }
        }

        lv.sendParticles(ParticleTypes.FLASH, end.x, end.y, end.z, 1, 0, 0, 0, 0);
        if (explosion > 0) lv.explode(p, end.x, end.y, end.z, explosion, Level.ExplosionInteraction.MOB);
        if (sound != null) snd(p, sound, 1.2f, 1.4f);
    }

    // ---------- круговая волна ----------
    private static void nova(ServerPlayer p, double radius, float dmg, double kb,
                             Consumer<LivingEntity> onHit, ParticleOptions part, SoundEvent sound) {
        ServerLevel lv = p.serverLevel();
        for (int i = 0; i < 60; i++) {
            double a = i * Math.PI * 2 / 60;
            for (int k = 1; k <= 3; k++) {
                double r = radius * k / 3.0;
                lv.sendParticles(part, p.getX() + Math.cos(a) * r, p.getY() + 0.4, p.getZ() + Math.sin(a) * r,
                        1, 0.05, 0.05, 0.05, 0.02);
            }
        }
        snd(p, sound, 1.5f, 0.8f);
        for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(radius),
                x -> x != p && x.isAlive())) {
            Vec3 d = e.position().subtract(p.position()).multiply(1, 0, 1).normalize();
            e.hurt(lv.damageSources().playerAttack(p), dmg);
            e.push(d.x * kb, 0.5, d.z * kb);
            e.hurtMarked = true;
            if (onHit != null) onHit.accept(e);
        }
    }

    /** Жёсткая посадка с большой высоты. */
    public static void landing(ServerPlayer p, float dist) {
        ServerLevel lv = p.serverLevel();
        lv.sendParticles(ParticleTypes.EXPLOSION_EMITTER, p.getX(), p.getY() + 0.3, p.getZ(), 1, 0, 0, 0, 0);
        nova(p, 6, Math.min(30f, dist * 0.9f), 1.5, null, ParticleTypes.CLOUD, SoundEvents.GENERIC_EXPLODE);
    }

    // ---------- G ----------
    private static void missiles(ServerPlayer p) {
        ServerLevel lv = p.serverLevel();
        Vec3 look = p.getLookAngle();
        for (int i = 0; i < 5; i++) {
            Vec3 d = look.add((p.getRandom().nextDouble() - 0.5) * 0.18,
                              (p.getRandom().nextDouble() - 0.5) * 0.18,
                              (p.getRandom().nextDouble() - 0.5) * 0.18).normalize();
            LargeFireball f = new LargeFireball(lv, p, d.x, d.y, d.z, 2);
            f.setPos(p.getX() + d.x * 1.5, p.getEyeY() - 0.3, p.getZ() + d.z * 1.5);
            f.setDeltaMovement(d.scale(1.2));
            lv.addFreshEntity(f);
        }
        snd(p, SoundEvents.FIREWORK_ROCKET_LAUNCH, 2f, 0.7f);
    }

    private static void cloak(ServerPlayer p) {
        ServerLevel lv = p.serverLevel();
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 200, 0, true, false, true));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 2, true, false, true));
        for (Mob m : lv.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(32), x -> x.getTarget() == p)) {
            m.setTarget(null);
        }
        lv.sendParticles(ParticleTypes.LARGE_SMOKE, p.getX(), p.getY() + 1, p.getZ(), 30, 0.5, 0.8, 0.5, 0.02);
        snd(p, SoundEvents.ENDERMAN_TELEPORT, 1f, 0.6f);
    }

    // ---------- V ----------
    private static boolean overdrive(ServerPlayer p, Suit s) {
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 1));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 160, 1));
        p.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1, p.getZ(), 50, 0.5, 0.8, 0.5, 0.2);
        snd(p, SoundEvents.BEACON_POWER_SELECT, 1.2f, 1.2f);
        return true;
    }

    private static boolean nanoRepair(ServerPlayer p) {
        p.heal(12f);
        MobEffect[] bad = {MobEffects.POISON, MobEffects.WITHER, MobEffects.WEAKNESS, MobEffects.BLINDNESS,
                MobEffects.MOVEMENT_SLOWDOWN, MobEffects.HUNGER, MobEffects.DIG_SLOWDOWN, MobEffects.CONFUSION};
        for (MobEffect e : bad) p.removeEffect(e);
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (EquipmentSlot sl : slots) {
            ItemStack st = p.getItemBySlot(sl);
            st.setDamageValue(Math.max(0, st.getDamageValue() - 80));
        }
        p.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 40, 0.6, 0.9, 0.6, 0.05);
        snd(p, SoundEvents.BEACON_ACTIVATE, 1f, 1.5f);
        return true;
    }

    private static boolean smoke(ServerPlayer p) {
        ServerLevel lv = p.serverLevel();
        lv.sendParticles(ParticleTypes.LARGE_SMOKE, p.getX(), p.getY() + 1, p.getZ(), 200, 3, 1.5, 3, 0.02);
        for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(10),
                x -> x != p && x.isAlive())) {
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
            if (e instanceof Mob m) m.setTarget(null);
        }
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 2));
        snd(p, SoundEvents.FIRE_EXTINGUISH, 1.5f, 0.6f);
        return true;
    }

    private static boolean blink(ServerPlayer p, Suit s) {
        ServerLevel lv = p.serverLevel();
        Vec3 eye = p.getEyePosition();
        Vec3 dir = p.getLookAngle();
        Vec3 far = eye.add(dir.scale(14));
        BlockHitResult r = lv.clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 dest = r.getType() == HitResult.Type.MISS ? far : r.getLocation().subtract(dir.scale(0.8));
        lv.sendParticles(ParticleTypes.PORTAL, p.getX(), p.getY() + 1, p.getZ(), 40, 0.3, 0.8, 0.3, 0.5);
        p.teleportTo(dest.x, dest.y - p.getEyeHeight(), dest.z);
        p.resetFallDistance();
        lv.sendParticles(ParticleTypes.PORTAL, dest.x, dest.y - 0.8, dest.z, 40, 0.3, 0.8, 0.3, 0.5);
        snd(p, SoundEvents.ENDERMAN_TELEPORT, 1f, 1.3f);
        return true;
    }

    private static boolean iceWall(ServerPlayer p) {
        ServerLevel lv = p.serverLevel();
        Vec3 fwd = Vec3.directionFromRotation(0, p.getYRot());
        Vec3 right = new Vec3(-fwd.z, 0, fwd.x);
        for (int w = -2; w <= 2; w++) {
            for (int h = 0; h < 3; h++) {
                final BlockPos bp = BlockPos.containing(p.getX() + fwd.x * 3 + right.x * w,
                        p.getY() + h, p.getZ() + fwd.z * 3 + right.z * w);
                if (lv.getBlockState(bp).isAir()) {
                    lv.setBlock(bp, Blocks.PACKED_ICE.defaultBlockState(), 3);
                    later(200, () -> {
                        if (lv.getBlockState(bp).is(Blocks.PACKED_ICE)) lv.removeBlock(bp, false);
                    });
                }
            }
        }
        lv.sendParticles(ParticleTypes.SNOWFLAKE, p.getX() + fwd.x * 3, p.getY() + 1, p.getZ() + fwd.z * 3, 60, 2, 1, 2, 0.05);
        snd(p, SoundEvents.GLASS_PLACE, 1.5f, 0.7f);
        return true;
    }

    private static boolean flameDash(ServerPlayer p) {
        ServerLevel lv = p.serverLevel();
        Vec3 look = p.getLookAngle();
        AABB box = p.getBoundingBox().expandTowards(look.scale(5)).inflate(1);
        for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, box, x -> x != p && x.isAlive())) {
            e.hurt(lv.damageSources().playerAttack(p), 6f);
            e.setSecondsOnFire(5);
        }
        p.setDeltaMovement(look.scale(2.4));
        p.hurtMarked = true;
        lv.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 1, p.getZ(), 60, 0.4, 0.6, 0.4, 0.15);
        snd(p, SoundEvents.BLAZE_SHOOT, 1.5f, 0.6f);
        return true;
    }

    // ---------- B ----------
    private static boolean orbital(ServerPlayer p, Suit s) {
        ServerLevel lv = p.serverLevel();
        final Vec3 t = aim(p, 100);
        for (int i = 0; i < 10; i++) {
            final int k = i;
            later(i * 4 + 1, () -> {
                double rad = 6 - k * 0.5;
                for (int a = 0; a < 24; a++) {
                    double an = a * Math.PI / 12;
                    lv.sendParticles(s.dust(), t.x + Math.cos(an) * rad, t.y + 0.2, t.z + Math.sin(an) * rad, 1, 0, 0, 0, 0);
                }
            });
        }
        later(42, () -> {
            for (double y = 0; y < 50; y += 1.0)
                lv.sendParticles(ParticleTypes.END_ROD, t.x, t.y + y, t.z, 2, 0.1, 0, 0.1, 0.01);
            lv.explode(p, t.x, t.y, t.z, 4.5f, Level.ExplosionInteraction.MOB);
            for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, new AABB(t, t).inflate(7),
                    x -> x != p && x.isAlive())) {
                e.hurt(lv.damageSources().playerAttack(p), 25f);
                e.setSecondsOnFire(5);
            }
            lv.playSound(null, t.x, t.y, t.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 3f, 1f);
        });
        snd(p, SoundEvents.BEACON_ACTIVATE, 1.5f, 0.5f);
        return true;
    }

    private static boolean swarm(ServerPlayer p, Suit s) {
        ServerLevel lv = p.serverLevel();
        for (int i = 0; i < 12; i++) {
            later(i * 10 + 1, () -> {
                if (p.isRemoved() || !p.isAlive()) return;
                List<LivingEntity> list = lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(16),
                        x -> x != p && x instanceof Enemy && x.isAlive());
                list.sort((a, b) -> Double.compare(a.distanceToSqr(p), b.distanceToSqr(p)));
                int n = 0;
                for (LivingEntity e : list) {
                    if (n++ >= 4) break;
                    e.hurt(lv.damageSources().playerAttack(p), 6f);
                    for (double f = 0; f <= 1.0; f += 0.1) {
                        Vec3 pt = p.getEyePosition().lerp(e.getEyePosition(), f);
                        lv.sendParticles(s.dust(), pt.x, pt.y, pt.z, 1, 0, 0, 0, 0);
                    }
                }
                p.heal(1f);
            });
        }
        snd(p, SoundEvents.BEACON_POWER_SELECT, 1.5f, 0.8f);
        return true;
    }

    private static boolean carpet(ServerPlayer p) {
        ServerLevel lv = p.serverLevel();
        final Vec3 dir = Vec3.directionFromRotation(0, p.getYRot());
        final Vec3 o = p.position();
        for (int i = 0; i < 14; i++) {
            final int k = i;
            later(i * 3 + 1, () -> {
                double d = 4 + k * 3.2;
                double x = o.x + dir.x * d;
                double z = o.z + dir.z * d;
                int y = lv.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
                lv.explode(p, x, y, z, 2.2f, Level.ExplosionInteraction.MOB);
                lv.sendParticles(ParticleTypes.FLAME, x, y + 0.5, z, 20, 0.5, 0.5, 0.5, 0.1);
            });
        }
        snd(p, SoundEvents.FIREWORK_ROCKET_LAUNCH, 2f, 0.5f);
        return true;
    }

    private static boolean assassinate(ServerPlayer p, Suit s) {
        ServerLevel lv = p.serverLevel();
        Vec3 eye = p.getEyePosition();
        Vec3 dir = p.getLookAngle();
        LivingEntity found = null;
        for (double d = 1; d <= 30 && found == null; d += 0.5) {
            Vec3 pos = eye.add(dir.scale(d));
            List<LivingEntity> l = lv.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(1.0),
                    x -> x != p && x.isAlive());
            if (!l.isEmpty()) found = l.get(0);
        }
        if (found == null) return false;
        final LivingEntity t = found;
        Vec3 behind = Vec3.directionFromRotation(0, t.getYRot());
        double x = t.getX() - behind.x * 1.4;
        double z = t.getZ() - behind.z * 1.4;
        float yaw = (float) (Mth.atan2(t.getZ() - z, t.getX() - x) * 57.29578) - 90f;
        lv.sendParticles(ParticleTypes.PORTAL, p.getX(), p.getY() + 1, p.getZ(), 40, 0.3, 0.8, 0.3, 0.5);
        p.teleportTo(lv, x, t.getY(), z, yaw, 0f);
        t.hurt(lv.damageSources().playerAttack(p), 30f);
        lv.sendParticles(ParticleTypes.CRIT, t.getX(), t.getY() + 1, t.getZ(), 40, 0.4, 0.6, 0.4, 0.3);
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 0, true, false, true));
        snd(p, SoundEvents.PLAYER_ATTACK_CRIT, 1.5f, 0.7f);
        return true;
    }

    private static boolean blizzard(ServerPlayer p, Suit s) {
        ServerLevel lv = p.serverLevel();
        for (int i = 0; i < 32; i++) {
            later(i * 5 + 1, () -> {
                if (p.isRemoved() || !p.isAlive()) return;
                lv.sendParticles(ParticleTypes.SNOWFLAKE, p.getX(), p.getY() + 3, p.getZ(), 150, 8, 3, 8, 0.1);
                for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(12),
                        x -> x != p && x.isAlive())) {
                    e.hurt(lv.damageSources().playerAttack(p), 2f);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
                    e.setTicksFrozen(260);
                }
            });
        }
        snd(p, SoundEvents.GLASS_BREAK, 2f, 0.5f);
        return true;
    }

    private static boolean meteors(ServerPlayer p) {
        ServerLevel lv = p.serverLevel();
        final Vec3 t = aim(p, 70);
        for (int i = 0; i < 10; i++) {
            later(i * 6 + 1, () -> {
                double x = t.x + (p.getRandom().nextDouble() - 0.5) * 8;
                double z = t.z + (p.getRandom().nextDouble() - 0.5) * 8;
                LargeFireball f = new LargeFireball(lv, p, 0, -1, 0, 2);
                f.setPos(x, t.y + 35, z);
                f.setDeltaMovement(0, -1.4, 0);
                lv.addFreshEntity(f);
            });
        }
        snd(p, SoundEvents.FIRECHARGE_USE, 2f, 0.5f);
        return true;
    }
}
