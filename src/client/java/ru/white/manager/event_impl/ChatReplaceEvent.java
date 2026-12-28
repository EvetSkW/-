package ru.white.manager.event_impl;

import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class ChatReplaceEvent extends BaseEvent {
   private String text;

   public void replaceText(String var1, String var2) {
      if (this.text != null && !this.text.isEmpty() && var1 != null && !var1.isEmpty()) {
         if (this.text.toLowerCase().contains(var1.toLowerCase())) {
            this.text = this.text.replaceAll("(?ui)" + Pattern.quote(var1), var2);
         }
      }
   }

   public void replaceRegex(String var1, String var2) {
      if (this.text != null && !this.text.isEmpty()) {
         this.text = this.text.replaceAll(var1, var2);
      }
   }

      public void setText(String var1) {
      this.text = var1;
   }

      public String getText() {
      return this.text;
   }

      public ChatReplaceEvent(String var1) {
      this.text = var1;
   }
}
