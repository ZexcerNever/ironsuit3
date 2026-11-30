package com.ironsuits;

import net.minecraft.ChatFormatting;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

public class SuitArmorItem extends ArmorItem {
    public final Suit suit;

    public SuitArmorItem(Suit suit, ArmorItem.Type type) {
        super(suit, type, new Item.Properties().fireResistant());
        this.suit = suit;
    }

    /** Одна общая текстура-атлас на костюм (для всех 4 деталей). */
    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return IronMod.MODID + ":textures/models/armor/" + suit.id + ".png";
    }

    /** Своя 3D-модель брони (клиент). */
    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack,
                                                          EquipmentSlot slot, HumanoidModel<?> original) {
                return SuitModels.get(suit, slot);
            }
        });
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.translatable("tooltip.ironmod.fullset").withStyle(ChatFormatting.GRAY));
        String[] keys = {"R", "G", "V", "B"};
        String[] ids = {"r", "g", "v", "b"};
        ChatFormatting[] cols = {ChatFormatting.AQUA, ChatFormatting.GOLD, ChatFormatting.GREEN, ChatFormatting.LIGHT_PURPLE};
        for (int i = 0; i < 4; i++) {
            tips.add(Component.literal("[" + keys[i] + "] ").withStyle(cols[i])
                    .append(Component.translatable("ability.ironmod." + suit.id + "." + ids[i]).withStyle(ChatFormatting.WHITE)));
        }
    }
}
