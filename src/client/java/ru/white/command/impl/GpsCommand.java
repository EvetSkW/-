package ru.white.command.impl;

import ru.white.MoluchClient;
import ru.white.command.AbstractCommand;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.impl.utils.UnHookModule;
import ru.white.utils.ChatMessageUtils;
import ru.white.utils.MinecraftAccessor;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.render.font.FontRegistry;

import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.CameraType;
import net.minecraft.resources.Identifier;
import org.joml.Vector2f;

@Environment(EnvType.CLIENT)
public class GpsCommand extends AbstractCommand implements MinecraftAccessor {
   private static final Identifier ARROW_TEX = Identifier.fromNamespaceAndPath("client", "textures/arrow.png");
   private static final float SIZE = 20.0F;
   private static final float RADIUS = 30.0F;
   private Vector2f target = null;

   public GpsCommand() {
      super("gps", ".gps <set|off> <x> <z>", "Стрелка на экране ведущая к координатам");
      MoluchClient.eventHandler().subscribe(this);
   }

   @Override
   public void execute(String[] var1) {
      if (var1.length == 0) {
         this.showHelp();
      } else {
         String var2 = var1[0].toLowerCase();
         switch (var2) {
            case "set":
               if (var1.length < 3) {
                  ChatMessageUtils.addChatMessage("§7Использование: §f.gps set <x> <z>");
                  return;
               }

               try {
                  float var4 = Float.parseFloat(var1[1]);
                  float var5 = Float.parseFloat(var1[2]);
                  this.target = new Vector2f(var4, var5);
                  ChatMessageUtils.addChatMessage("§aGPS §7→ §f" + (int)var4 + "§7, §f" + (int)var5);
               } catch (NumberFormatException var6) {
                  ChatMessageUtils.addChatMessage("§cОшибка: неверные координаты");
               }
               break;
            case "off":
               this.target = null;
               ChatMessageUtils.addChatMessage("§7GPS сброшен");
               break;
            default:
               this.showHelp();
         }
      }
   }

   @Override
   public List<String> getSuggestions(String var1) {
      String[] var2 = var1.split(" ", -1);
      String var3 = var2[0].toLowerCase();
      if (var2.length <= 1) {
         return List.of("set", "off").stream().filter(var1x -> var1x.startsWith(var3)).toList();
      } else {
         if (var3.equals("set") && mc.player != null) {
            int var4 = (int)mc.player.position().x;
            int var5 = (int)mc.player.position().z;
            if (var2.length == 2) {
               return String.valueOf(var4).startsWith(var2[1]) ? List.of("set " + var4) : List.of();
            }

            if (var2.length == 3 && String.valueOf(var5).startsWith(var2[2])) {
               return List.of("set " + var4 + " " + var5);
            }
         }

         return List.of();
      }
   }

   @PriorityAnnotation(
           priority = -500
   )
   public void onDisplay(RenderContextEvent var1) {
      if (UnHookModule.unhooked) return;

      if (mc.player != null && mc.level != null) {
         if (this.target != null) {
            if (!mc.gui.hud.isHidden()) {
               if (mc.options.getCameraType().equals(CameraType.FIRST_PERSON)) {
                  double var2 = (double)this.target.x + 0.5 - mc.player.getX();
                  double var4 = (double)this.target.y + 0.5 - mc.player.getZ();
                  int var6 = (int)Math.sqrt(var2 * var2 + var4 * var4);
                  float var7 = 2.0F;
                  float var8 = (float)mc.getWindow().getGuiScale();
                  float var9 = var7 / var8;
                  int var10 = (int)((float)mc.getWindow().getGuiScaledWidth() / var9);
                  int var11 = (int)((float)mc.getWindow().getGuiScaledHeight() / var9);
                  float var12 = (float)var10 / 2.0F;
                  float var13 = (float)var11 / 2.0F - 90.0F;
                  float var14 = (float)(-(Math.atan2(var2, var4) * (180.0 / Math.PI)));
                  float var15 = var14 - mc.gameRenderer.mainCamera().yRot();
                  float var16 = (float)Math.toRadians((double)var15);
                  float var17 = var13 - 30.0F;
                  float var18 = var17 + 10.0F - var13;
                  float var19 = var12 - var18 * (float)Math.sin((double)var16);
                  float var20 = var13 + var18 * (float)Math.cos((double)var16);
                  int var21 = ColorUtils.fade(1);
                  MoluchClient.get()
                          .render2D()
                          .getTexturePipeline()
                          .drawGlowTexture(
                                  ARROW_TEX,
                                  var19 - 10.0F,
                                  var20 - 10.0F,
                                  20.0F,
                                  20.0F,
                                  0.0F,
                                  0.0F,
                                  1.0F,
                                  1.0F,
                                  new int[]{var21, var21, var21, var21},
                                  new float[]{0.0F, 0.0F, 0.0F, 0.0F},
                                  1.0F,
                                  var15
                          );
                  FontRegistry.sf_regular
                          .drawCentered(var6 + "м", var19, var20 + 10.0F + 4.0F, 6.0F, ColorUtils.getColor(255, 0.85F));
               }
            }
         }
      }
   }

   public void setTarget(float var1, float var2) {
      this.target = new Vector2f(var1, var2);
   }

   public void clearTarget() {
      this.target = null;
   }

   private void showHelp() {
      ChatMessageUtils.addChatMessage("§7.gps §fset §7<x> <z> §8| §7.gps §foff");
   }
}