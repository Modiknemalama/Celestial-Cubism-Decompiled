package dev.cubism.seam;

import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public record TurnedContainer(WorldlyContainer container, int[] motion) implements WorldlyContainer {
   private Direction turn(Direction var1) {
      return SeamInteraction.rotate(this.motion, var1);
   }

   public int[] getSlotsForFace(Direction var1) {
      return this.container.getSlotsForFace(this.turn(var1));
   }

   public boolean canPlaceItemThroughFace(int var1, ItemStack var2, @Nullable Direction var3) {
      return this.container.canPlaceItemThroughFace(var1, var2, var3 == null ? null : this.turn(var3));
   }

   public boolean canTakeItemThroughFace(int var1, ItemStack var2, Direction var3) {
      return this.container.canTakeItemThroughFace(var1, var2, this.turn(var3));
   }

   public int getContainerSize() {
      return this.container.getContainerSize();
   }

   public boolean isEmpty() {
      return this.container.isEmpty();
   }

   public ItemStack getItem(int var1) {
      return this.container.getItem(var1);
   }

   public ItemStack removeItem(int var1, int var2) {
      return this.container.removeItem(var1, var2);
   }

   public ItemStack removeItemNoUpdate(int var1) {
      return this.container.removeItemNoUpdate(var1);
   }

   public void setItem(int var1, ItemStack var2) {
      this.container.setItem(var1, var2);
   }

   public int getMaxStackSize() {
      return this.container.getMaxStackSize();
   }

   public int getMaxStackSize(ItemStack var1) {
      return this.container.getMaxStackSize(var1);
   }

   public void setChanged() {
      this.container.setChanged();
   }

   public boolean stillValid(Player var1) {
      return this.container.stillValid(var1);
   }

   public void startOpen(Player var1) {
      this.container.startOpen(var1);
   }

   public void stopOpen(Player var1) {
      this.container.stopOpen(var1);
   }

   public boolean canPlaceItem(int var1, ItemStack var2) {
      return this.container.canPlaceItem(var1, var2);
   }

   public boolean canTakeItem(Container var1, int var2, ItemStack var3) {
      return this.container.canTakeItem(var1, var2, var3);
   }

   public void clearContent() {
      this.container.clearContent();
   }
}
