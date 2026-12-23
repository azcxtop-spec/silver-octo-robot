package pl.thyron;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.*;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.item.*;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import java.util.function.Predicate;

public class Modules {
    public static final String[] NAMES = {"Jedzenie", "Farma", "Spawner", "AutoFish", "Komenda", "Kopacz", "Podążanie", "Schemat", "Anty-AFK", "Wyrzuć all"};
    public static final boolean[] ON = new boolean[NAMES.length];
    public static String command = "/sell all";
    public static String target = "";
    private static int afkTicks;
    private static int ticks, farmWait, fishWait, commandTicks;
    private static boolean eating;

    public static boolean baritone() { return FabricLoader.getInstance().isModLoaded("baritone"); }

    /** Komendy z # przechwytuje Baritone, więc bez niego nic nie wysyłamy. */
    private static void bari(MinecraftClient mc, String cmd) {
        if (baritone() && mc.player != null) mc.player.networkHandler.sendChatMessage("#" + cmd);
    }

    private static void say(MinecraftClient mc, String text) {
        if (mc.player != null) mc.player.sendMessage(Text.literal("[ThyronBots] " + text), false);
    }

    static void toggle(MinecraftClient mc, int i) {
        if (i == 9) { dropAll(mc); return; }
        boolean walking = i == 1 || i == 5 || i == 6 || i == 7;
        if (!ON[i]) {
            if (i >= 5 && i <= 7 && !baritone()) { say(mc, "Do tego potrzebny jest Baritone w folderze mods."); return; }
            if ((i == 5 || i == 6) && !target.trim().matches("[A-Za-z0-9_:]+")) { say(mc, i == 5 ? "Wpisz nazwę bloku, np. stone." : "Wpisz nick gracza."); return; }
            if (walking) { // naraz chodzi tylko jeden moduł
                for (int w : new int[]{1, 5, 6, 7}) ON[w] = false;
                bari(mc, "stop");
                if (i == 1) bari(mc, "farm 100");
                if (i == 5) bari(mc, "mine " + target.trim());
                if (i == 6) bari(mc, "follow player " + target.trim());
                if (i == 7) bari(mc, "litematica");
            }
        } else if (walking) bari(mc, "stop");
        ON[i] = !ON[i];
    }

    private static void dropAll(MinecraftClient mc) {
        if (mc.player == null || mc.interactionManager == null) return;
        // sloty 9-44 ekwipunku gracza: plecak i pasek, bez zbroi
        for (int slot = 9; slot <= 44; slot++)
            mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, slot, 1, SlotActionType.THROW, mc.player);
    }

    static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) {
            stopEating(mc);
            for (int w : new int[]{1, 5, 6, 7}) ON[w] = false;
            return;
        }
        ticks++;
        if (ON[4] && ++commandTicks >= 1200) { commandTicks = 0; send(mc); }
        if (ON[8] && ++afkTicks >= 400) {
            afkTicks = 0;
            mc.player.setYaw(mc.player.getYaw() + 45f);
            mc.player.swingHand(Hand.MAIN_HAND);
        }
        if (mc.currentScreen != null) { stopEating(mc); return; }
        if (ON[0] && eat(mc)) return;
        stopEating(mc);
        if (ON[2]) attack(mc);
        if (ON[1] && !baritone() && ticks % 4 == 0) farm(mc);
        if (ON[3]) fish(mc);
    }

    private static void send(MinecraftClient mc) {
        if (command.isBlank()) return;
        if (command.startsWith("/")) mc.player.networkHandler.sendChatCommand(command.substring(1));
        else mc.player.networkHandler.sendChatMessage(command);
    }

    /** Wybiera przedmiot z paska szybkiego wyboru. */
    private static boolean select(MinecraftClient mc, Predicate<ItemStack> wanted) {
        for (int i = 0; i < 9; i++) {
            if (wanted.test(mc.player.getInventory().getStack(i))) {
                mc.player.getInventory().selectedSlot = i;
                return true;
            }
        }
        return false;
    }

    private static boolean eat(MinecraftClient mc) {
        if (mc.player.getHungerManager().getFoodLevel() >= (eating ? 18 : 15)) return false;
        if (!select(mc, s -> s.contains(DataComponentTypes.FOOD) && !s.isOf(Items.ROTTEN_FLESH) && !s.isOf(Items.SPIDER_EYE)
                && !s.isOf(Items.PUFFERFISH) && !s.isOf(Items.POISONOUS_POTATO) && !s.isOf(Items.GOLDEN_APPLE)
                && !s.isOf(Items.ENCHANTED_GOLDEN_APPLE))) return false;
        eating = true;
        mc.options.useKey.setPressed(true);
        if (!mc.player.isUsingItem()) mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
        return true;
    }

    private static void stopEating(MinecraftClient mc) {
        if (!eating) return;
        eating = false;
        mc.options.useKey.setPressed(false);
    }

    private static void attack(MinecraftClient mc) {
        if (mc.player.getAttackCooldownProgress(0.5f) < 1f) return;
        for (Entity e : mc.world.getEntities()) {
            if (e instanceof Monster && e.isAlive() && mc.player.distanceTo(e) <= 3f && mc.player.canSee(e)) {
                select(mc, s -> s.getItem() instanceof SwordItem);
                mc.interactionManager.attackEntity(mc.player, e);
                mc.player.swingHand(Hand.MAIN_HAND);
                return;
            }
        }
    }

    /** Zbiera dojrzałe uprawy i sadzi w zasięgu ręki; postać się nie porusza. */
    private static void farm(MinecraftClient mc) {
        if (farmWait > 0) { farmWait--; return; }
        BlockPos center = mc.player.getBlockPos();
        for (BlockPos p : BlockPos.iterate(center.add(-3, -1, -3), center.add(3, 1, 3))) {
            if (mc.player.getEyePos().distanceTo(Vec3d.ofCenter(p)) > 4.2) continue;
            BlockState state = mc.world.getBlockState(p);
            boolean ripe = state.getBlock() instanceof CropBlock crop && crop.isMature(state)
                    || state.isOf(Blocks.NETHER_WART) && state.get(NetherWartBlock.AGE) >= 3;
            if (ripe) {
                mc.interactionManager.attackBlock(p.toImmutable(), Direction.UP);
                mc.player.swingHand(Hand.MAIN_HAND);
                farmWait = 1;
                return;
            }
            if (!state.isAir()) continue;
            BlockState soil = mc.world.getBlockState(p.down());
            boolean planted = soil.isOf(Blocks.FARMLAND) && select(mc, s -> s.isOf(Items.WHEAT_SEEDS) || s.isOf(Items.CARROT)
                    || s.isOf(Items.POTATO) || s.isOf(Items.BEETROOT_SEEDS))
                    || soil.isOf(Blocks.SOUL_SAND) && select(mc, s -> s.isOf(Items.NETHER_WART));
            if (planted) {
                BlockPos base = p.down().toImmutable();
                Vec3d top = Vec3d.ofCenter(base).add(0, 0.4, 0);
                mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, new BlockHitResult(top, Direction.UP, base, false));
                return;
            }
        }
    }

    private static void fish(MinecraftClient mc) {
        if (fishWait > 0) { fishWait--; return; }
        if (!mc.player.getMainHandStack().isOf(Items.FISHING_ROD) && !select(mc, s -> s.isOf(Items.FISHING_ROD))) return;
        var hook = mc.player.fishHook;
        boolean bite = hook != null && hook.isTouchingWater() && hook.getVelocity().y < -0.1;
        if (hook == null || bite) {
            mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
            fishWait = bite ? 20 : 40;
        }
    }
}
