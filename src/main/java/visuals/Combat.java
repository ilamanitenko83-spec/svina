package visuals;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class Combat {
    static LivingEntity target;
    private static long seen, hitTime;
    private static LivingEntity lastHit;

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(Combat::tick);
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide && entity instanceof LivingEntity living) {
                lastHit = living;
                hitTime = System.currentTimeMillis();
                if (Visuals.on("HitSound")) play(switch (Visuals.option("HitSound", 0)) {
                    case "Orb" -> SoundEvents.EXPERIENCE_ORB_PICKUP;
                    case "Pling" -> SoundEvents.NOTE_BLOCK_PLING.value();
                    case "Chime" -> SoundEvents.AMETHYST_BLOCK_CHIME;
                    case "Anvil" -> SoundEvents.ANVIL_LAND;
                    case "Pig" -> SoundEvents.PIG_AMBIENT;
                    case "Villager" -> SoundEvents.VILLAGER_NO;
                    case "Cat" -> SoundEvents.CAT_AMBIENT;
                    case "Pop" -> SoundEvents.ITEM_PICKUP;
                    case "Chicken" -> SoundEvents.CHICKEN_EGG;
                    default -> SoundEvents.NOTE_BLOCK_BELL.value();
                });
                Extras.hit(living);
            }
            return InteractionResult.PASS;
        });
    }

    private static void play(SoundEvent sound) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound,
                Visuals.setting("HitSound", 3), Visuals.setting("HitSound", 2)));
    }

    private static void tick(Minecraft mc) {
        var p = mc.player;
        if (p == null || mc.level == null) { target = null; lastHit = null; return; }
        long now = System.currentTimeMillis();
        if (lastHit != null && lastHit.isDeadOrDying() && now - hitTime < 3000) {
            if (Visuals.on("HitSound")) switch (Visuals.option("HitSound", 1)) {
                case "LevelUp" -> play(SoundEvents.PLAYER_LEVELUP);
                case "Thunder" -> play(SoundEvents.LIGHTNING_BOLT_THUNDER);
                case "Totem" -> play(SoundEvents.TOTEM_USE);
                default -> { }
            }
            Extras.kill(lastHit);
            lastHit = null;
        }

        // цель под прицелом, только в прямой видимости (не через стены)
        Vec3 from = p.getEyePosition(), to = from.add(p.getViewVector(1).scale(4));
        HitResult wall = mc.level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p));
        double reach = Math.max(Visuals.m("TargetESP").get("Range"), Visuals.m("TargetHUD").get("Range"));
        double best = wall.getType() == HitResult.Type.MISS ? reach * reach : Math.min(reach * reach, from.distanceToSqr(wall.getLocation()));
        LivingEntity found = null;
        for (var e : mc.level.getEntities(p, p.getBoundingBox().inflate(6))) {
            if (e == p || !(e instanceof LivingEntity living) || e instanceof ArmorStand || !living.isAlive() || e.isInvisible()) continue;
            var point = e.getBoundingBox().inflate(0.1).clip(from, to);
            if (point.isPresent() && from.distanceToSqr(point.get()) < best) {
                best = from.distanceToSqr(point.get());
                found = living;
            }
        }
        if (found != null) { target = found; seen = now; }
        else if (target != null && (now - seen > 1000 || !target.isAlive() || target.isInvisible())) target = null;
    }

    static void swapTotem(Minecraft mc) {
        var inv = mc.player.getInventory();
        if (mc.player.getMainHandItem().is(Items.TOTEM_OF_UNDYING)) return;
        for (int i = 0; i < 36; i++) {
            if (!inv.items.get(i).is(Items.TOTEM_OF_UNDYING)) continue;
            int slot = i < 9 ? 36 + i : i; // номер слота в меню инвентаря
            mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, slot, inv.selected, ClickType.SWAP, mc.player);
            return;
        }
    }
}
