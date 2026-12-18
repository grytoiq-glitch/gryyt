package quarry.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.text.Text;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

@Environment(EnvType.CLIENT)
public class MenuScreen extends Screen {
   private static final String[] CATS = new String[]{"New", "Visuals", "Interface", "Helper"};
   private static final String[] CAT_NAMES = new String[]{"New", "Visuals", "Interface", "Helper"};
   private static final String[] CAT_ICONS = new String[]{"new", "visuals", "interface", "helper"};
   private static final int W = 500;
   private static final int H = 310;
   private static final int SIDE_W = 136;
   private static final int CARD_W = 168;
   private static final int PANEL_TINT = 0x8C8FA6CC;
   private static final int DROP_W = 108;
   private static final int DROP_ROW = 18;
   private String dropKey = null;
   private int dropX;
   private int dropY;
   private int dropScroll = 0;
   private long dropAt = 0L;
   private static int tab = 0;
   private static boolean themes = false;
   private int scroll = 0;
   private int maxScroll = 0;
   private int setScroll = 0;
   private int setMaxScroll = 0;
   private String query = "";
   private boolean searching = false;
   private String settingsFor = null;
   private int sx;
   private int sy;
   private int sw;
   private int sh;
   private float fit = 1.0F;
   private String tip = null;
   private MenuScreen.Row dragRow = null;
   private final long opened = System.currentTimeMillis();
   private boolean closing = false;
   private long closeStart = 0L;
   private final Smooth settingsAnim = new Smooth();
   private final Smooth scrollAnim = new Smooth();
   private final Smooth pageAnim = new Smooth();
   private final Smooth navAnim = new Smooth(-1.0F);
   private final Map<String, Smooth> smooths = new HashMap<>();
   private String page = "";
   private final List<MenuScreen.Hit> hits = new ArrayList<>();
   private final List<MenuScreen.Row> rows = new ArrayList<>();

   public MenuScreen() {
      super(Text.literal("Quarry"));
   }

   public boolean shouldPause() {
      return false;
   }

   public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
   }

   public boolean isClosing() {
      return this.closing;
   }

   /** Мышь в координатах меню (меню уменьшается, если не помещается на экран). */
   private double localX(double mx) {
      return (mx - this.width / 2.0) / this.fit + this.width / 2.0;
   }

   private double localY(double my) {
      return (my - this.height / 2.0) / this.fit + this.height / 2.0;
   }

   public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
      long now = System.currentTimeMillis();
      float p;
      if (this.closing) {
         float c = Math.min(1.0F, (float)(now - this.closeStart) / 190.0F);
         p = 1.0F - c * c;
      } else {
         float o = Math.min(1.0F, (float)(now - this.opened) / 320.0F);
         p = 1.0F - (1.0F - o) * (1.0F - o) * (1.0F - o);
      }

      if (!this.closing) {
         this.applyBlur();
      }

      Ui.GA = p;

      try {
         this.renderMenu(ctx, mouseX, mouseY, delta, p);
      } finally {
         Ui.GA = 1.0F;
      }
   }

   private float ease(String key, boolean on, float speed) {
      return this.smooths.computeIfAbsent(key, k -> new Smooth(on && k.startsWith("t_") ? 1.0F : 0.0F)).to(on ? 1.0F : 0.0F, speed);
   }

   private static void frost(DrawContext ctx, int x, int y, int w, int h, int r) {
      Ui.rrectLow(ctx, x - 2, y + 4, w + 4, h + 1, r + 2, 0x30000000);
      Ui.rrect(ctx, x, y, w, h, r, Config.get("glassgui") ? 0x9A7E8798 : PANEL_TINT);
      Ui.cracks(ctx, x, y, w, h, r, 0x60);
      Ui.ring(ctx, x, y, w, h, r, 0x30FFFFFF);
   }

   private void renderMenu(DrawContext ctx, int mouseX, int mouseY, float delta, float prog) {
      this.hits.clear();
      this.rows.clear();
      if (this.settingsFor == null) {
         this.dropKey = null;
      }

      this.tip = null;
      int acc = Config.uiAccent();
      Ui.fill(ctx, 0, 0, this.width, this.height, 0x40000000);
      boolean xmas = Config.get("christmas");
      if (xmas && Config.setting("christmas", "menu_snow") == 1) {
         Snow.render(ctx, this.width, this.height, Config.setting("christmas", "density"));
      }

      this.fit = Math.min(1.0F, Math.min((this.width - 8.0F) / W, (this.height - 8.0F) / H));
      int mx = (int)this.localX(mouseX);
      int my = (int)this.localY(mouseY);
      float sc = this.fit * (0.92F + 0.08F * prog);
      ctx.getMatrices().push();
      ctx.getMatrices().translate((float)this.width / 2.0F, (float)this.height / 2.0F + (1.0F - prog) * 14.0F, 0.0F);
      ctx.getMatrices().scale(sc, sc, 1.0F);
      ctx.getMatrices().translate((float)(-this.width) / 2.0F, (float)(-this.height) / 2.0F, 0.0F);
      int px = (this.width - W) / 2;
      int py = (this.height - H) / 2;
      frost(ctx, px, py, W, H, 24);
      this.sidebar(ctx, px, py, acc);
      if (themes && this.query.isEmpty()) {
         this.themeGrid(ctx, px + SIDE_W + 12, py + 14);
      } else {
         this.featureList(ctx, px + SIDE_W + 12, py + 12, H - 24, mx, my, delta, acc);
      }

      float sa = this.settingsAnim.to(this.settingsFor != null ? 1.0F : 0.0F, 16.0F);
      if (this.settingsFor != null) {
         float save = Ui.GA;
         Ui.GA = save * sa;
         this.drawSettings(ctx, px, py, acc);
         this.drawDrop(ctx, mx, my, acc);
         Ui.GA = save;
      }

      if (this.tip != null && this.settingsFor == null) {
         int tw = Ui.w(this.textRenderer, this.tip) + 14;
         int tipX = Math.max(4, Math.min(this.width - tw - 4, mx + 12));
         int tipY = my + 14;
         Ui.glass(ctx, tipX, tipY, tw, 18, 8);
         Ui.draw(ctx, this.textRenderer, this.tip, tipX + 7, tipY + 5, -594716, false);
      }

      ctx.getMatrices().pop();
      super.render(ctx, mouseX, mouseY, delta);
   }

   private void sidebar(DrawContext ctx, int px, int py, int acc) {
      int x = px + 7;
      int w = SIDE_W - 6;
      Ui.rrect(ctx, x, py + 7, w, H - 14, 20, 0x407089B4);
      Ui.ring(ctx, x, py + 7, w, H - 14, 20, 0x40FFFFFF);
      Ui.text(ctx, this.textRenderer, "Quarry", x + w / 2 - (int)(Ui.width(this.textRenderer, "Quarry", true) * 0.75F), py + 19, -1, 1.5F, true, true);
      String ver = "v" + Config.VERSION;
      Ui.draw(ctx, this.textRenderer, ver, x + w / 2 - Ui.w(this.textRenderer, ver) / 2, py + 36, 0xB0FFFFFF, false);
      Ui.rrect(ctx, x + 8, py + 52, w - 16, 22, 8, 0x80283044);
      Ui.ring(ctx, x + 8, py + 52, w - 16, 22, 8, this.searching ? acc : 0x22FFFFFF);
      Ui.glyph(ctx, "search", x + 15, py + 58, 10, 0xC0FFFFFF);
      boolean caret = this.searching && System.currentTimeMillis() / 500L % 2L == 0L;
      String shown = this.query.isEmpty() && !this.searching ? "Search" : this.query + (caret ? "|" : "");
      Ui.draw(ctx, this.textRenderer, Ui.trim(this.textRenderer, shown, w - 46), x + 30, py + 59, this.query.isEmpty() ? 0x90FFFFFF : -1, false);
      this.hits.add(new MenuScreen.Hit(x + 8, py + 52, w - 16, 22, () -> this.searching = true, null));
      int y = py + 86;
      int selected = !this.query.isEmpty() ? -1 : (themes ? CATS.length : tab);
      if (selected >= 0) {
         float target = py + 86 + selected * 28 + (selected == CATS.length ? 8 : 0);
         if (this.navAnim.v < 0.0F) {
            this.navAnim.snap(target);
         }

         Ui.rrect(ctx, x + 7, Math.round(this.navAnim.to(target, 16.0F)), w - 14, 24, 8, acc | 0xFF000000);
      }

      for (int i = 0; i < CATS.length; i++) {
         this.navItem(ctx, x + 7, y, w - 14, CAT_NAMES[i], CAT_ICONS[i], !themes && this.query.isEmpty() && tab == i, acc);
         int idx = i;
         this.hits.add(new MenuScreen.Hit(x + 7, y, w - 14, 24, () -> {
            tab = idx;
            themes = false;
            this.query = "";
            this.scroll = 0;
            this.settingsFor = null;
         }, null));
         y += 28;
      }

      y += 8;
      this.navItem(ctx, x + 7, y, w - 14, "Themes", "themes", themes && this.query.isEmpty(), acc);
      this.hits.add(new MenuScreen.Hit(x + 7, y, w - 14, 24, () -> {
         themes = true;
         this.query = "";
         this.settingsFor = null;
      }, null));
      Ui.draw(ctx, this.textRenderer, "RMB: settings", x + 14, py + H - 26, 0x90FFFFFF, false);
   }

   private void navItem(DrawContext ctx, int x, int y, int w, String name, String icon, boolean selected, int acc) {
      Ui.tex(ctx, "cat_" + icon, x + 7.0F, y + 6.0F, 12.0F, 12.0F, 64, -1);
      Ui.draw(ctx, this.textRenderer, name, x + 24, y + 8, -1, false);
   }

   private void themeGrid(DrawContext ctx, int x, int y) {
      Ui.text(ctx, this.textRenderer, "Themes", x, y, -1, 1.3F, true, true);
      int cardW = 80;

      for (int i = 0; i < Config.THEME_COLORS.length; i++) {
         int bx = x + i % 4 * (cardW + 6);
         int by = y + 24 + i / 4 * 72;
         boolean sel = i == Config.theme();
         int c1 = Config.THEME_COLORS[i];
         int c2 = Config.THEME_COLORS2[i];
         Ui.rrect(ctx, bx, by, cardW, 64, 14, sel ? 0x90404C66 : 0x55404C66);
         Ui.ring(ctx, bx, by, cardW, 64, 14, sel ? c1 : 0x33FFFFFF);
         Ui.rrect(ctx, bx + cardW / 2 - 13, by + 8, 26, 26, 13, c1);
         Ui.rrect(ctx, bx + 18, by + 39, cardW - 36, 4, 2, c2);
         String nm = Config.THEME_NAMES[i];
         Ui.draw(ctx, this.textRenderer, nm, bx + cardW / 2 - Ui.w(this.textRenderer, nm) / 2, by + 49, -1, false);
         int idx = i;
         this.hits.add(new MenuScreen.Hit(bx, by, cardW, 64, () -> Config.setTheme(idx), null));
      }

      this.maxScroll = 0;
   }

   /** Список по строкам: заголовок категории или пара карточек. Прокрутка по строкам. */
   private void featureList(DrawContext ctx, int x, int y, int h, int mx, int my, float delta, int acc) {
      String q = this.query.toLowerCase();
      List<Object> lines = new ArrayList<>();

      for (int c = 0; c < CATS.length; c++) {
         if (q.isEmpty() && c != tab) {
            continue;
         }

         List<String[]> found = new ArrayList<>();

         for (String[] f : Config.FEATURES) {
            if (f[0].equals(CATS[c]) && (q.isEmpty() || f[2].toLowerCase().contains(q) || f[3].toLowerCase().contains(q))) {
               found.add(f);
            }
         }

         if (!found.isEmpty()) {
            lines.add(CAT_NAMES[c]);

            for (int i = 0; i < found.size(); i += 2) {
               lines.add(found.subList(i, Math.min(i + 2, found.size())));
            }
         }
      }

      if (lines.isEmpty()) {
         Ui.draw(ctx, this.textRenderer, "Nothing found", x, y + 8, 0xB0FFFFFF, false);
         this.maxScroll = 0;
         return;
      }

      // сколько строк можно прокрутить, чтобы последняя осталась видна
      int tail = 0;
      int first = lines.size();

      while (first > 0 && tail + lineH(lines.get(first - 1)) <= h) {
         tail += lineH(lines.get(--first));
      }

      this.maxScroll = first;
      this.scroll = Math.max(0, Math.min(this.maxScroll, this.scroll));
      String now = tab + "|" + q;
      if (!now.equals(this.page)) {
         this.page = now;
         this.pageAnim.snap(0.0F);
         this.scrollAnim.snap(0.0F);
      }

      float in = this.pageAnim.to(1.0F, 11.0F);
      float target = 0.0F;

      for (int i = 0; i < this.scroll; i++) {
         target += lineH(lines.get(i));
      }

      float off = this.scrollAnim.to(target, 15.0F);
      float cy = y - off;
      float alpha = Ui.GA;

      for (Object line : lines) {
         int lh = lineH(line);
         // строки у края плавно исчезают вместо обрезания
         float over = Math.max(y - cy, cy + lh - (y + h));
         float vis = 1.0F - Math.max(0.0F, Math.min(1.0F, over / (lh * 0.3F)));
         if (vis > 0.02F) {
            Ui.GA = alpha * vis * in;
            ctx.getMatrices().push();
            ctx.getMatrices().translate((1.0F - in) * 18.0F, cy - Math.round(cy), 0.0F);
            int ry = Math.round(cy);
            if (line instanceof String title) {
               Ui.text(ctx, this.textRenderer, title, x + 2, ry + 5, -1, 1.3F, true, true);
            } else {
               List<?> pair = (List<?>)line;

               for (int k = 0; k < pair.size(); k++) {
                  this.card(ctx, (String[])pair.get(k), x + k * (CARD_W + 6), ry, mx, my, delta, acc);
               }
            }

            ctx.getMatrices().pop();
         }

         cy += lh;
      }

      Ui.GA = alpha;

      if (this.maxScroll > 0) {
         int barH = Math.max(24, h * (lines.size() - this.maxScroll) / lines.size());
         Ui.rrect(ctx, x + 2 * CARD_W + 9, y + Math.round((h - barH) * Math.min(1.0F, off / Math.max(1.0F, target) * this.scroll / this.maxScroll)), 3, barH, 1, 0x80FFFFFF);
      }
   }

   private static int lineH(Object line) {
      return line instanceof String ? 24 : 40;
   }

   private void card(DrawContext ctx, String[] f, int bx, int by, int mx, int my, float delta, int acc) {
      boolean hov = mx >= bx && mx < bx + CARD_W && my >= by && my < by + 36;
      boolean on = Config.get(f[1]);
      float a = this.ease("t_" + f[1], on, 14.0F);
      float hv = this.ease("h_" + f[1], hov, 12.0F);
      Ui.rrect(ctx, bx, by, CARD_W, 36, 10, Ui.lerp(0x80465370, 0xB0617096, hv));
      Ui.cracks(ctx, bx, by, CARD_W, 36, 10, 0x50);
      Ui.ring(ctx, bx, by, CARD_W, 36, 10, Ui.lerp(0x20FFFFFF, acc, a * 0.6F));
      int textW = CARD_W - 46;
      Ui.draw(ctx, this.textRenderer, Ui.trim(this.textRenderer, f[2], textW), bx + 9, by + 8, -1, false);
      ctx.getMatrices().push();
      ctx.getMatrices().translate(bx + 9.0F, by + 21.0F, 0.0F);
      ctx.getMatrices().scale(0.75F, 0.75F, 1.0F);
      Ui.draw(ctx, this.textRenderer, Ui.trim(this.textRenderer, f[3], (int)(textW / 0.75F)), 0, 0, 0x99FFFFFF, false);
      ctx.getMatrices().pop();
      int tx = bx + CARD_W - 32;
      int ty = by + 11;
      Ui.rrect(ctx, tx, ty, 26, 14, 7, Ui.lerp(0xC0141A28, acc | 0xFF000000, a));
      Ui.rrect(ctx, tx + 2 + Math.round(a * 12.0F), ty + 2, 10, 10, 5, -1);
      if (hov) {
         this.tip = f[3];
      }

      this.hits.add(new MenuScreen.Hit(bx, by, CARD_W, 36, () -> Config.toggle(f[1]), () -> {
         this.settingsFor = f[1].equals(this.settingsFor) ? null : f[1];
         this.setScroll = 0;
      }));
   }

   private void drawSettings(DrawContext ctx, int px, int py, int acc) {
      String[] feat = null;

      for (String[] f : Config.FEATURES) {
         if (f[1].equals(this.settingsFor)) {
            feat = f;
         }
      }

      if (feat == null) {
         this.settingsFor = null;
         return;
      }

      List<Config.Setting> list = Config.SETTINGS.getOrDefault(this.settingsFor, List.of());
      int full = 46 + 40;

      for (Config.Setting s : list) {
         full += s.choices() != null ? 30 : 44;
      }

      int maxH = H - 20;
      this.sw = 190;
      this.sh = Math.min(maxH, full);
      // справа от меню, а если не помещается, то поверх его правой части
      int screenRight = (int)this.localX(this.width);
      this.sx = px + W + 8 + this.sw <= screenRight - 4 ? px + W + 8 : px + W - this.sw - 8;
      this.sy = py + (H - this.sh) / 2;
      Ui.rrect(ctx, this.sx, this.sy, this.sw, this.sh, 18, 0xF0687CA4);
      Ui.ring(ctx, this.sx, this.sy, this.sw, this.sh, 18, 0x80FFFFFF);
      Ui.text(ctx, this.textRenderer, Ui.trim(this.textRenderer, feat[2], this.sw - 40), this.sx + 14, this.sy + 13, -1, 1.1F, true, true);
      Ui.text(ctx, this.textRenderer, "x", this.sx + this.sw - 20, this.sy + 11, -1, 1.3F, true, false);
      this.hits.add(0, new MenuScreen.Hit(this.sx + this.sw - 28, this.sy + 6, 24, 22, () -> this.settingsFor = null, null));
      int ry = this.sy + 34;
      this.toggleRow(ctx, ry, acc);
      ry += 28;
      this.setScroll = Math.max(0, Math.min(this.setScroll, list.size()));
      int i = this.setScroll;

      for (; i < list.size(); i++) {
         Config.Setting s = list.get(i);
         int rh = s.choices() != null ? 30 : 44;
         if (ry + rh > this.sy + this.sh - 6) {
            break;
         }

         int v = Config.setting(this.settingsFor, s.key());
         Ui.draw(ctx, this.textRenderer, s.label(), this.sx + 14, ry + (s.choices() != null ? 9 : 4), -1, false);
         if (s.choices() != null) {
            int pw = 92;
            int pxx = this.sx + this.sw - 12 - pw;
            Ui.rrect(ctx, pxx, ry + 3, pw, 20, 9, 0x80283044);
            String val = Ui.trim(this.textRenderer, s.choices()[v], pw - 30);
            int sc = swatch(s.choices()[v]);
            if (sc != 0) {
               Ui.rrect(ctx, pxx + 7, ry + 9, 8, 8, 4, sc);
            }

            Ui.draw(ctx, this.textRenderer, val, pxx + (sc != 0 ? 20 : 9), ry + 9, -1, false);
            Ui.draw(ctx, this.textRenderer, "v", pxx + pw - 12, ry + 8, 0xB0FFFFFF, false);
            this.rows.add(new MenuScreen.Row(s, this.sx + 6, ry, this.sw - 12, rh, 0, 0));
         } else {
            String val = String.valueOf(v);
            Ui.draw(ctx, this.textRenderer, val, this.sx + this.sw - 14 - Ui.w(this.textRenderer, val), ry + 4, 0xC0FFFFFF, false);
            int trackX = this.sx + 14;
            int trackW = this.sw - 28;
            Ui.rrect(ctx, trackX, ry + 26, trackW, 4, 2, 0x80283044);
            float frac = (float)(v - s.min()) / (float)Math.max(1, s.max() - s.min());
            int fw = Math.round((float)trackW * frac);
            Ui.rrect(ctx, trackX, ry + 26, Math.max(4, fw), 4, 2, acc);
            Ui.rrect(ctx, trackX + fw - 5, ry + 23, 10, 10, 5, -1);
            this.rows.add(new MenuScreen.Row(s, this.sx + 6, ry, this.sw - 12, rh, trackX, trackW));
         }

         ry += rh;
      }

      this.setMaxScroll = i < list.size() ? this.setScroll + 1 : this.setScroll;
   }

   /** Цвет кружка возле названия цвета; 0, если это не цвет. */
   private static int swatch(String name) {
      return switch (name) {
         case "Theme" -> Config.accent() | 0xFF000000;
         case "Rainbow" -> Fx.hsv(System.currentTimeMillis() % 3000L / 3000.0F, 0.7F, 1.0F) | 0xFF000000;
         case "White" -> 0xFFFFFFFF;
         case "Red" -> 0xFFFF3B4E;
         case "Gold" -> 0xFFFFC23D;
         case "Cyan", "Ice" -> 0xFF4FE3FF;
         case "Black" -> 0xFF000000;
         case "Purple", "Violet" -> 0xFF8B4DFF;
         case "Pink", "Rose" -> 0xFFFF6FB5;
         case "Blue" -> 0xFF4D8BFF;
         case "Green" -> 0xFF3FD07A;
         case "Ember", "Orange" -> 0xFFFF8A4B;
         default -> 0;
      };
   }

   private Config.Setting dropSetting() {
      if (this.dropKey != null && this.settingsFor != null) {
         for (Config.Setting s : Config.SETTINGS.getOrDefault(this.settingsFor, List.of())) {
            if (s.key().equals(this.dropKey) && s.choices() != null) {
               return s;
            }
         }
      }

      return null;
   }

   private int dropRows(Config.Setting s) {
      return Math.min(s.choices().length, (H - 40) / DROP_ROW);
   }

   /** Выпадающий список вариантов поверх окна настроек. */
   private void drawDrop(DrawContext ctx, int mx, int my, int acc) {
      Config.Setting s = this.dropSetting();
      if (s == null) {
         return;
      }

      int n = this.dropRows(s);
      this.dropScroll = Math.max(0, Math.min(s.choices().length - n, this.dropScroll));
      float lin = Math.min(1.0F, (System.currentTimeMillis() - this.dropAt) / 220.0F);
      float open = 1.0F - (1.0F - lin) * (1.0F - lin) * (1.0F - lin);
      int h = Math.round((n * DROP_ROW + 8) * (0.4F + 0.6F * open));
      Ui.rrect(ctx, this.dropX - 2, this.dropY + 2, DROP_W + 4, h + 2, 12, 0x50000000);
      Ui.rrect(ctx, this.dropX, this.dropY, DROP_W, h, 11, 0xFA2A3347);
      Ui.cracks(ctx, this.dropX, this.dropY, DROP_W, h, 11, 0x28);
      Ui.ring(ctx, this.dropX, this.dropY, DROP_W, h, 11, 0x80FFFFFF);
      int cur = Config.setting(this.settingsFor, s.key());

      for (int k = 0; k < n; k++) {
         int i = k + this.dropScroll;
         int ry = this.dropY + 4 + k * DROP_ROW;
         if (ry + DROP_ROW > this.dropY + h) {
            break;
         }

         boolean hov = mx >= this.dropX && mx < this.dropX + DROP_W && my >= ry && my < ry + DROP_ROW;
         if (i == cur || hov) {
            Ui.rrect(ctx, this.dropX + 4, ry + 1, DROP_W - 8, DROP_ROW - 2, 7, i == cur ? acc & 0xFFFFFF | 0xD0000000 : 0x40FFFFFF);
         }

         int sc = swatch(s.choices()[i]);
         if (sc != 0) {
            Ui.rrect(ctx, this.dropX + 10, ry + 5, 8, 8, 4, sc);
         }

         Ui.draw(ctx, this.textRenderer, Ui.trim(this.textRenderer, s.choices()[i], DROP_W - 30), this.dropX + (sc != 0 ? 23 : 11), ry + 5, -1, false);
      }
   }

   private void toggleRow(DrawContext ctx, int ry, int acc) {
      String id = this.settingsFor;
      boolean on = Config.get(id);
      Ui.draw(ctx, this.textRenderer, "Enabled", this.sx + 14, ry + 8, -1, false);
      int tx = this.sx + this.sw - 40;
      Ui.rrect(ctx, tx, ry + 5, 26, 14, 7, on ? acc | 0xFF000000 : 0xC0141A28);
      Ui.rrect(ctx, tx + (on ? 14 : 2), ry + 7, 10, 10, 5, -1);
      this.hits.add(0, new MenuScreen.Hit(tx - 4, ry + 2, 34, 20, () -> Config.toggle(id), null));
   }

   private void setSlider(MenuScreen.Row r, double mx) {
      double f = Math.max(0.0, Math.min(1.0, (mx - (double)r.trackX()) / (double)Math.max(1, r.trackW())));
      int v = r.s().min() + (int)Math.round(f * (double)(r.s().max() - r.s().min()));
      Config.setSettingQuiet(this.settingsFor, r.s().key(), v);
   }

   private boolean inSettings(double mx, double my) {
      return this.settingsFor != null && mx >= this.sx && mx < this.sx + this.sw && my >= this.sy && my < this.sy + this.sh;
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (this.closing) {
         return true;
      }

      double mx = this.localX(mouseX);
      double my = this.localY(mouseY);
      this.searching = false;
      Config.Setting drop = this.dropSetting();
      if (drop != null) {
         int k = (int)Math.floor((my - this.dropY - 4) / DROP_ROW);
         if (mx >= this.dropX && mx < this.dropX + DROP_W && k >= 0 && k < this.dropRows(drop)) {
            Config.setSetting(this.settingsFor, drop.key(), Math.min(drop.choices().length - 1, k + this.dropScroll));
         }

         this.dropKey = null;
         return true;
      }

      if (this.inSettings(mx, my)) {
         for (MenuScreen.Row r : this.rows) {
            if (mx >= r.x() && mx < r.x() + r.w() && my >= r.y() && my < r.y() + r.h()) {
               if (r.s().choices() != null) {
                  this.dropKey = r.s().key();
                  this.dropAt = System.currentTimeMillis();
                  this.dropScroll = 0;
                  int height = this.dropRows(r.s()) * DROP_ROW + 8;
                  int bottom = (int)this.localY(this.height) - 4;
                  this.dropX = r.x() + r.w() - DROP_W;
                  this.dropY = r.y() + 24 + height <= bottom ? r.y() + 24 : Math.max((int)this.localY(0) + 4, bottom - height);
               } else if (button == 0) {
                  this.setSlider(r, mx);
                  this.dragRow = r;
               }

               return true;
            }
         }
      }

      for (MenuScreen.Hit h : this.hits) {
         // карточки под окном настроек не нажимаются
         boolean underPanel = this.inSettings(mx, my) && !this.inSettings(h.x(), h.y());
         if (!underPanel && h.in(mx, my)) {
            if (button == 0) {
               h.action().run();
               return true;
            }

            if (button == 1 && h.alt() != null) {
               h.alt().run();
               return true;
            }
         }
      }

      return true;
   }

   public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
      if (this.dragRow != null) {
         this.setSlider(this.dragRow, this.localX(mx));
         return true;
      } else {
         return super.mouseDragged(mx, my, button, dx, dy);
      }
   }

   public boolean mouseReleased(double mx, double my, int button) {
      if (this.dragRow != null) {
         this.dragRow = null;
         Config.save();
         return true;
      } else {
         return super.mouseReleased(mx, my, button);
      }
   }

   public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
      int step = (int)Math.signum(scrollY);
      if (this.dropSetting() != null) {
         this.dropScroll -= step;
      } else if (this.inSettings(this.localX(mx), this.localY(my))) {
         this.setScroll = Math.max(0, Math.min(this.setMaxScroll, this.setScroll - step));
      } else {
         this.scroll = Math.max(0, Math.min(this.maxScroll, this.scroll - step));
      }

      return true;
   }

   public boolean charTyped(char c, int modifiers) {
      if (this.searching && c >= ' ' && this.query.length() < 24) {
         this.query = this.query + c;
         this.scroll = 0;
         return true;
      } else {
         return super.charTyped(c, modifiers);
      }
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (this.closing) {
         return true;
      } else if (!this.searching) {
         if (keyCode == 256 && this.settingsFor != null) {
            this.settingsFor = null;
            return true;
         } else if (keyCode == 344) {
            this.close();
            return true;
         } else {
            return super.keyPressed(keyCode, scanCode, modifiers);
         }
      } else {
         if (keyCode == 259 && !this.query.isEmpty()) {
            this.query = this.query.substring(0, this.query.length() - 1);
            this.scroll = 0;
         } else if (keyCode == 256 || keyCode == 257) {
            this.searching = false;
         }

         return true;
      }
   }

   public void close() {
      if (!this.closing) {
         this.closing = true;
         this.closeStart = System.currentTimeMillis();
         Config.save();
      }
   }

   public void tick() {
      super.tick();
      if (this.closing && System.currentTimeMillis() - this.closeStart >= 200L) {
         super.close();
      }
   }

   @Environment(EnvType.CLIENT)
   private static record Hit(int x, int y, int w, int h, Runnable action, Runnable alt) {
      boolean in(double mx, double my) {
         return mx >= (double)this.x && mx < (double)(this.x + this.w) && my >= (double)this.y && my < (double)(this.y + this.h);
      }
   }

   @Environment(EnvType.CLIENT)
   private static record Row(Config.Setting s, int x, int y, int w, int h, int trackX, int trackW) {
   }
}
