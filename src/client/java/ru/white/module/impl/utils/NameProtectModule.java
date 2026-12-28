package ru.white.module.impl.utils;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.ChatReplaceEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@ModuleInfoAnnotation(
   name = "Name Protect",
   category = ModuleCategory.OTHER,
   desc = "Скрывает ваш никнейм"
)
@Environment(EnvType.CLIENT)
public class NameProtectModule extends Module {
   public BoolSetting friends = new BoolSetting(this, "Скрывать друзей", true);
   public BoolSetting anarhy = new BoolSetting(this, "Анархию", false);

   @PriorityAnnotation
   public void onEvent(ChatReplaceEvent var1) {
      if (this.anarhy.getValue()) {
         var1.replaceRegex("(?ui)Анархия-(?:(?:1\\d{3})|(?:[1-9]\\d{0,2})|2000)", "SkuikDLC");
      }

      var1.replaceText(mc.getSession().getUsername(), "SkuikDLC >_<");
      var1.replaceRegex("funtime", "Skuik");
      var1.replaceRegex("FunTime.su", "Skuik.su");
      var1.replaceRegex("Анархия", "HVH");
      if (this.friends.getValue()) {
         this.replaceFriendNames(var1);
      }
   }

   private void replaceFriendNames(ChatReplaceEvent var1) {
      MoluchClient.get().friendManager().getFriends().forEach(var1x -> var1.replaceText(var1x, "Friend"));
   }
}

