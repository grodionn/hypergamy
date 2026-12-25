package dev.hypergamy;

import dev.hypergamy.client.Showing;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** The leaflet. Using it turns the picture away from the player, towards whoever is in front. */
final class LeafletItem extends Item {
    LeafletItem(Properties properties) { super(properties); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) Showing.clicked();
        else if (player instanceof ServerPlayer shower) Heartbreak.show(shower);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }
}
