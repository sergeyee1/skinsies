package com.skinsies.client.gui;

import com.skinsies.client.SkinsiesClient;
import com.skinsies.client.skin.CustomSkinManager;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerCapeModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.player.PlayerSkinType;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Skinsies — лаконичный терминальный интерфейс выбора скинов и плащей.
 *
 * Стилистика: плоский тёмный терминал в духе Claude Code — без сканлайнов,
 * глитчей и CRT-эффектов. Акцентный цвет выбирается темой (по умолчанию
 * оранжевый) и сохраняется в конфиге. Тот же шрифт, тот же 3D-вьюпорт.
 */
public class SkinsiesScreen extends Screen {
	// ---------------------------------------------------------------------
	// Палитра
	// ---------------------------------------------------------------------
	private static final int BG = 0xFF141210;
	private static final int PANEL_BG = 0xFF181614;
	private static final int PANEL_BG_SOFT = 0xFF161412;
	private static final int ITEM_BG = 0xFF1D1A18;
	private static final int ITEM_BG_HOVER = 0xFF26221F;
	private static final int CARD_BG = 0xFF1B1816;
	private static final int CARD_BG_HOVER = 0xFF231F1C;
	private static final int CARD_BG_SELECTED = 0xFF2B1E17;
	private static final int BORDER = 0xFF2E2925;
	private static final int BORDER_SOFT = 0xFF25211E;
	private static final int BORDER_BRIGHT = 0xFF4A4038;
	private static final int VIEWPORT_BG = 0xFF0F0E0D;
	private static final int TRACK_BG = 0xFF121110;
	private static final int TEXT = 0xFFEDE6DC;
	private static final int TEXT_DIM = 0xFFA69C90;
	private static final int TEXT_FAINT = 0xFF6F665C;
	private static final int TEXT_DARK = 0xFF1A120C;
	private static final int DISABLED_BG = 0xFF221E1B;
	private static final int DISABLED_TEXT = 0xFF5E574F;

	// Акцентные цвета зависят от выбранной темы
	private int ACCENT;
	private int ACCENT_BRIGHT;
	private int ACCENT_DIM;
	private int ACCENT_DARK;
	private int INFO;
	private int AMBER;
	private int RED;

	private record Theme(String id, String label, int accent, int accentBright, int accentDim, int accentDark,
						 int warn, int info, int error) {
	}

	private static final Theme[] THEMES = {
		new Theme("orange", "orange", 0xFFE8834F, 0xFFFFA26B, 0xFFB4653F, 0xFF6E3F28,
			0xFFF2C14E, 0xFF9FB8C8, 0xFFE5484D),
		new Theme("amber", "amber", 0xFFFFB454, 0xFFFFD08A, 0xFFC9843A, 0xFF7A4E20,
			0xFFFFE08A, 0xFFB8C4C8, 0xFFE5484D),
		new Theme("green", "green", 0xFF7FD88F, 0xFFA8F0B4, 0xFF5AA96C, 0xFF2F6B40,
			0xFFF2C14E, 0xFF8FBFC8, 0xFFE5484D),
		new Theme("mono", "mono", 0xFFD8D2C8, 0xFFF5F0E8, 0xFF9A9388, 0xFF5A554E,
			0xFFE8D9A0, 0xFFA8B4BC, 0xFFE5484D),
	};

	// ---------------------------------------------------------------------
	// Геометрия / анимации
	// ---------------------------------------------------------------------
	private static final int MARGIN = 8;
	private static final int HEADER_H = 30;
	private static final int GAP = 6;
	private static final int PAD = 6;
	private static final int NAV_H = 22;
	private static final int NAV_GAP = 3;
	private static final int CARD_GAP = 5;
	private static final int SCROLLBAR = 6;
	private static final float DEFAULT_PITCH = -5f;
	private static final float SKIN_YAW = 30f;
	private static final float CAPE_YAW = 210f;
	private static final float ZOOM_MIN = 0.7f;
	private static final float ZOOM_MAX = 2.0f;

	private static final int SIDE_SKINS = 0;
	private static final int SIDE_CAPES = 1;
	private static final int SIDE_FAVORITES = 2;
	private static final int SIDE_REFRESH = 3;

	// ---------------------------------------------------------------------
	// Состояние
	// ---------------------------------------------------------------------
	private boolean capeMode;
	private boolean favoritesMode;
	private boolean slim;
	private float xRotation = DEFAULT_PITCH;
	private float yRotation = SKIN_YAW;
	private float zoom = 1f;
	private float zoomTarget = 1f;
	private float yawVelocity;
	private float scrollSmooth;
	private boolean draggingPreview;
	private boolean draggingScrollbar;
	private boolean searchFocused;
	private boolean swallowSlash;
	private double scrollGrab;
	private int scrollOffset;
	private int scrollMax;
	private int cols = 1;
	private int cardSize = 52;
	private int themeIndex;

	private long sessionStart;
	private long lastFrameMs;
	private long lastInteractionMs;

	private String searchQuery = "";
	private String selectedFile;
	private int skinCountAll;
	private int capeCountAll;

	private List<String> files = List.of();
	private List<String> filtered = List.of();
	private final Map<String, CustomSkinManager.PreviewTexture> previewCache = new HashMap<>();
	private final List<Card> cards = new ArrayList<>();
	private final List<SideItem> sideItems = new ArrayList<>();
	private final List<LogEntry> log = new ArrayList<>();
	private Card hoveredCard;

	private PlayerEntityModel wideModel;
	private PlayerEntityModel slimModel;
	private PlayerCapeModel capeModel;

	// ---------------------------------------------------------------------
	// Раскладка
	// ---------------------------------------------------------------------
	private int headerX;
	private int headerY;
	private int headerW;
	private int contentTop;
	private int contentBottom;
	private int contentH;
	private int logY;
	private int logH;
	private int sidebarX;
	private int sidebarW;
	private int sidebarInnerX;
	private int sidebarInnerW;
	private int navBottom;
	private int centerX;
	private int centerW;
	private int pathY;
	private int searchX;
	private int searchY;
	private int searchW;
	private int searchH;
	private int chipX;
	private int chipW;
	private int gridX;
	private int gridY;
	private int gridW;
	private int gridH;
	private int previewPanelX;
	private int previewPanelY;
	private int previewPanelW;
	private int previewPanelH;
	private int viewportX;
	private int viewportY;
	private int viewportW;
	private int viewportH;
	private int infoNameY;
	private int infoMetaY;
	private int btnY;
	private int btnH;
	private int resetX;
	private int resetW;
	private int applyX;
	private int applyW;
	private Rect closeRect;
	private Rect favoriteRect;
	private Rect modelBadgeRect;
	private Rect hdBadgeRect;
	private Rect resetViewRect;
	private Rect zoomInRect;
	private Rect zoomOutRect;
	private Rect searchRect;
	private Rect themeRect;

	private record Rect(int x, int y, int w, int h) {
		int right() {
			return x + w;
		}

		int bottom() {
			return y + h;
		}

		boolean contains(double mouseX, double mouseY) {
			return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
		}
	}

	private record Card(int x, int y, int index, String file) {
	}

	private record SideItem(int x, int y, int w, int h, int kind) {
		boolean contains(double mouseX, double mouseY) {
			return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
		}
	}

	private record LogEntry(long createdAt, String time, String tag, int tagColor, String text) {
	}

	public SkinsiesScreen() {
		this(false);
	}

	private SkinsiesScreen(boolean capeMode) {
		super(Text.translatable("skinsies.screen.title"));
		this.capeMode = capeMode;
		this.slim = CustomSkinManager.getInstance().getSavedSkinType() == PlayerSkinType.SLIM;
		this.yRotation = capeMode ? CAPE_YAW : SKIN_YAW;
		this.selectedFile = savedFile(capeMode);
		applyTheme(findThemeIndex(manager().config().theme));
	}

	public static void open(boolean capeMode) {
		SkinsiesClient.openScreen(() -> new SkinsiesScreen(capeMode));
	}

	private CustomSkinManager manager() {
		return CustomSkinManager.getInstance();
	}

	// ---------------------------------------------------------------------
	// Темы оформления
	// ---------------------------------------------------------------------

	private static int findThemeIndex(String id) {
		if (id != null) {
			for (int i = 0; i < THEMES.length; i++) {
				if (THEMES[i].id().equalsIgnoreCase(id)) {
					return i;
				}
			}
		}
		return 0;
	}

	private void applyTheme(int index) {
		themeIndex = Math.floorMod(index, THEMES.length);
		Theme theme = THEMES[themeIndex];
		ACCENT = theme.accent();
		ACCENT_BRIGHT = theme.accentBright();
		ACCENT_DIM = theme.accentDim();
		ACCENT_DARK = theme.accentDark();
		AMBER = theme.warn();
		INFO = theme.info();
		RED = theme.error();
	}

	private Theme currentTheme() {
		return THEMES[themeIndex];
	}

	private void cycleTheme() {
		applyTheme(themeIndex + 1);
		Theme theme = currentTheme();
		manager().config().theme = theme.id();
		manager().config().save();
		if (width > 0 && height > 0) {
			layout();
		}
		addLog("SYS", ACCENT_DIM, Text.translatable("skinsies.log.theme", theme.label()).getString());
		clickSound();
	}

	private String savedFile(boolean cape) {
		return cape ? manager().getSavedCape() : manager().getSavedSkin();
	}

	private String appliedFile() {
		return capeMode ? manager().getSavedCape() : manager().getSavedSkin();
	}

	@Override
	protected void init() {
		if (client != null) {
			var models = client.getLoadedEntityModels();
			wideModel = new PlayerEntityModel(models.getModelPart(EntityModelLayers.PLAYER), false);
			// В маппингах 1.21.11 поле EntityModelLayers.PLAYER_SLIM конфликтует
			// с EquipmentModelData, поэтому тонкую модель строим из данных модели.
			slimModel = new PlayerEntityModel(
				TexturedModelData.of(PlayerEntityModel.getTexturedModelData(Dilation.NONE, true), 64, 64).createModel(),
				true);
			capeModel = new PlayerCapeModel(models.getModelPart(EntityModelLayers.PLAYER_CAPE));
		}

		layout();

		if (files.isEmpty()) {
			reloadFiles();
		} else {
			applyFilter(false);
		}
		refreshCounts();

		if (selectedFile == null) {
			selectedFile = savedFile(capeMode);
		}
		updateScrollBounds();

		if (sessionStart == 0L) {
			long now = System.currentTimeMillis();
			sessionStart = now;
			lastInteractionMs = now;
			addLog("SYS", ACCENT_DIM,
				Text.translatable("skinsies.log.terminal", Text.translatable("skinsies.menu.version").getString()).getString());
			addLog("SYS", INFO, scanLine());
			if (skinCountAll == 0 && capeCountAll == 0) {
				addLog("WRN", AMBER, Text.translatable("skinsies.log.no.files", "skins").getString());
			}
		}
	}

	private String scanLine() {
		return Text.translatable("skinsies.log.scan", skinCountAll, capeCountAll).getString();
	}

	private void layout() {
		headerX = MARGIN;
		headerY = MARGIN;
		headerW = Math.max(160, width - MARGIN * 2);

		logH = height < 260 ? 32 : 36;
		logY = height - MARGIN - logH;
		contentTop = headerY + HEADER_H + GAP;
		contentBottom = Math.max(contentTop + 70, logY - GAP);
		contentH = contentBottom - contentTop;

		sidebarX = MARGIN;
		sidebarW = MathHelper.clamp(width / 7 + 8, 86, 112);
		sidebarInnerX = sidebarX + 5;
		sidebarInnerW = Math.max(20, sidebarW - 10);

		previewPanelW = MathHelper.clamp(Math.round(width * 0.30f), 112, 198);
		previewPanelX = width - MARGIN - previewPanelW;
		previewPanelY = contentTop;
		previewPanelH = contentH;

		centerX = sidebarX + sidebarW + GAP;
		centerW = Math.max(60, previewPanelX - GAP - centerX);

		// Навигация
		sideItems.clear();
		int ny = contentTop + 20;
		for (int kind = SIDE_SKINS; kind <= SIDE_REFRESH; kind++) {
			if (kind == SIDE_REFRESH) {
				ny += 4;
			}
			sideItems.add(new SideItem(sidebarInnerX, ny, sidebarInnerW, NAV_H, kind));
			ny += NAV_H + NAV_GAP;
		}
		navBottom = ny;

		// Центральная колонка
		int innerX = centerX + PAD;
		int innerW = Math.max(24, centerW - PAD * 2);
		pathY = contentTop + PAD;
		searchY = pathY + 12;
		searchH = 20;
		chipW = innerW < 138 ? 0 : 58;
		searchX = innerX;
		searchW = innerW - (chipW > 0 ? chipW + GAP : 0);
		chipX = searchX + searchW + GAP;
		searchRect = new Rect(searchX, searchY, searchW, searchH);
		gridX = innerX;
		gridY = searchY + searchH + 5;
		gridW = innerW;
		gridH = Math.max(24, contentBottom - PAD - gridY);

		int innerGridW = Math.max(20, gridW - SCROLLBAR);
		cols = Math.max(1, Math.round(innerGridW / 58f));
		cardSize = Math.max(30, (innerGridW - (cols - 1) * CARD_GAP) / cols);

		// Панель превью
		int pp = 7;
		int innerPX = previewPanelX + pp;
		int innerPW = Math.max(30, previewPanelW - pp * 2);
		btnH = 24;
		btnY = previewPanelY + previewPanelH - pp - btnH;
		resetX = innerPX;
		resetW = Math.max(34, (innerPW - GAP) * 38 / 100);
		applyX = resetX + resetW + GAP;
		applyW = Math.max(28, innerPW - resetW - GAP);
		infoMetaY = btnY - 10;
		infoNameY = infoMetaY - 11;

		viewportX = innerPX;
		viewportY = previewPanelY + pp;
		viewportW = innerPW;
		viewportH = Math.max(28, infoNameY - 6 - viewportY);

		favoriteRect = new Rect(innerPX + innerPW - 12, infoNameY - 2, 12, 12);

		int bs = 13;
		zoomOutRect = new Rect(viewportX + viewportW - 5 - bs, viewportY + viewportH - 5 - bs, bs, bs);
		zoomInRect = new Rect(zoomOutRect.x() - bs - 2, zoomOutRect.y(), bs, bs);
		resetViewRect = new Rect(zoomInRect.x() - bs - 2, zoomOutRect.y(), bs, bs);
		modelBadgeRect = new Rect(viewportX + viewportW - 5 - 32, viewportY + 5, 32, 12);
		hdBadgeRect = new Rect(modelBadgeRect.x() - 3 - 18, viewportY + 5, 18, 12);

		int closeSize = 18;
		closeRect = new Rect(headerX + headerW - 7 - closeSize, headerY + (HEADER_H - closeSize) / 2,
			closeSize, closeSize);

		String themeLabel = "theme:" + currentTheme().label();
		int themeW = textRenderer.getWidth(themeLabel) + 10;
		int themeH = 16;
		themeRect = new Rect(closeRect.x() - 6 - themeW, headerY + (HEADER_H - themeH) / 2, themeW, themeH);
	}

	// ---------------------------------------------------------------------
	// Файлы и фильтр
	// ---------------------------------------------------------------------

	private void reloadFiles() {
		files = capeMode ? manager().listCapes() : manager().listSkins();
		if (selectedFile == null || !containsFile(selectedFile)) {
			String saved = savedFile(capeMode);
			selectedFile = saved != null && containsFile(saved) ? saved : null;
		}
		applyFilter(false);
	}

	private void refreshCounts() {
		skinCountAll = manager().listSkins().size();
		capeCountAll = manager().listCapes().size();
	}

	private int favoriteCount(boolean cape) {
		List<String> favorites = cape ? manager().config().favoriteCapes : manager().config().favoriteSkins;
		return favorites == null ? 0 : favorites.size();
	}

	private void applyFilter(boolean resetScroll) {
		String query = searchQuery.trim().toLowerCase(Locale.ROOT);
		Stream<String> stream = files.stream();
		if (!query.isEmpty()) {
			stream = stream.filter(name -> name.toLowerCase(Locale.ROOT).contains(query));
		}
		if (favoritesMode) {
			stream = stream.filter(name -> manager().isFavorite(capeMode, name));
		}
		filtered = stream.toList();
		if (resetScroll) {
			scrollOffset = 0;
		}
		updateScrollBounds();
	}

	private void updateScrollBounds() {
		int rows = Math.max(1, (filtered.size() + cols - 1) / cols);
		int contentHeight = rows * cardSize + (rows - 1) * CARD_GAP;
		scrollMax = Math.max(0, contentHeight - gridH);
		scrollOffset = MathHelper.clamp(scrollOffset, 0, scrollMax);
		scrollSmooth = MathHelper.clamp(scrollSmooth, 0, scrollMax);
	}

	private boolean containsFile(String name) {
		for (String file : files) {
			if (file.equalsIgnoreCase(name)) {
				return true;
			}
		}
		return false;
	}

	private int indexOfFile(String name) {
		if (name == null) {
			return -1;
		}
		for (int i = 0; i < filtered.size(); i++) {
			if (filtered.get(i).equalsIgnoreCase(name)) {
				return i;
			}
		}
		return -1;
	}

	// ---------------------------------------------------------------------
	// Превью-текстуры
	// ---------------------------------------------------------------------

	private CustomSkinManager.PreviewTexture previewOf(String file, boolean cape) {
		if (file == null || file.isEmpty()) {
			return null;
		}
		String key = (cape ? "c:" : "s:") + file;
		if (previewCache.containsKey(key)) {
			return previewCache.get(key);
		}
		CustomSkinManager.PreviewTexture preview = cape
			? manager().previewCapeTexture(file)
			: manager().previewSkinTexture(file);
		previewCache.put(key, preview);
		return preview;
	}

	private CustomSkinManager.PreviewTexture selectedPreview() {
		return previewOf(selectedFile, capeMode);
	}

	private Identifier playerBodyTexture() {
		if (client != null && client.player != null) {
			Identifier id = client.player.getSkin().body().texturePath();
			if (id != null) {
				return id;
			}
		}
		return Identifier.of("minecraft", "textures/entity/player/wide/steve.png");
	}

	private Identifier baseBodyTexture() {
		CustomSkinManager.PreviewTexture preview = previewOf(manager().getSavedSkin(), false);
		return preview != null ? preview.id() : playerBodyTexture();
	}

	private Identifier bigBodyTexture() {
		if (!capeMode) {
			CustomSkinManager.PreviewTexture preview = selectedPreview();
			if (preview != null) {
				return preview.id();
			}
		}
		return baseBodyTexture();
	}

	private Identifier bigCapeTexture() {
		if (capeMode) {
			CustomSkinManager.PreviewTexture preview = selectedPreview();
			return preview != null ? preview.id() : null;
		}
		CustomSkinManager.PreviewTexture preview = previewOf(manager().getSavedCape(), true);
		return preview != null ? preview.id() : null;
	}

	private Identifier headTexture() {
		if (!capeMode) {
			CustomSkinManager.PreviewTexture preview = selectedPreview();
			if (preview != null) {
				return preview.id();
			}
		}
		CustomSkinManager.PreviewTexture skin = previewOf(manager().getSavedSkin(), false);
		return skin != null ? skin.id() : playerBodyTexture();
	}

	private PlayerEntityModel bodyModel() {
		return slim ? slimModel : wideModel;
	}

	// ---------------------------------------------------------------------
	// Кадр
	// ---------------------------------------------------------------------

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		long now = System.currentTimeMillis();
		updateAnimations(now);
		drawBackdrop(context);

		drawHeader(context, mouseX, mouseY);
		drawSidebar(context, mouseX, mouseY);
		drawCenter(context, mouseX, mouseY, now);
		drawPreviewPanel(context, mouseX, mouseY);
		drawFooter(context, now);
	}

	private void updateAnimations(long now) {
		float dt = lastFrameMs == 0L ? 0.016f : MathHelper.clamp((now - lastFrameMs) / 1000f, 0f, 0.05f);
		lastFrameMs = now;

		float scrollK = 1f - (float) Math.exp(-20f * dt);
		scrollSmooth += (scrollOffset - scrollSmooth) * scrollK;
		if (Math.abs(scrollOffset - scrollSmooth) < 0.4f) {
			scrollSmooth = scrollOffset;
		}

		float zoomK = 1f - (float) Math.exp(-16f * dt);
		zoom += (zoomTarget - zoom) * zoomK;

		if (!draggingPreview) {
			yRotation += yawVelocity * dt;
			yawVelocity *= (float) Math.exp(-3.2f * dt);
			if (Math.abs(yawVelocity) < 0.15f) {
				yawVelocity = 0f;
			}
			if (yawVelocity == 0f && now - lastInteractionMs > 1900L) {
				yRotation += 9f * dt;
			}
		}
		if (Math.abs(yRotation) > 3600f) {
			yRotation %= 360f;
		}
	}

	private void drawBackdrop(DrawContext context) {
		context.fill(0, 0, width, height, BG);
	}

	// ---------------------------------------------------------------------
	// Шапка
	// ---------------------------------------------------------------------

	private void drawHeader(DrawContext context, int mouseX, int mouseY) {
		panel(context, headerX, headerY, headerW, HEADER_H, PANEL_BG, BORDER);

		Identifier head = headTexture();
		int icon = 20;
		int iconX = headerX + 7;
		int iconY = headerY + (HEADER_H - icon) / 2;
		context.fill(iconX - 1, iconY - 1, iconX + icon + 1, iconY + icon + 1, BORDER_BRIGHT);
		context.fill(iconX, iconY, iconX + icon, iconY + icon, VIEWPORT_BG);
		if (head != null) {
			context.drawTexture(RenderPipelines.GUI_TEXTURED, head, iconX, iconY,
				8f, 8f, icon, icon, 8, 8, 64, 64);
			context.drawTexture(RenderPipelines.GUI_TEXTURED, head, iconX, iconY,
				40f, 8f, icon, icon, 8, 8, 64, 64);
		}

		int textX = iconX + icon + 8;
		String title = Text.translatable("skinsies.menu.title").getString();
		drawText(context, title, textX, headerY + 6, TEXT);
		int titleW = textRenderer.getWidth(title);
		String version = Text.translatable("skinsies.menu.version").getString();
		drawText(context, version, textX + titleW + 6, headerY + 7, ACCENT_DIM);

		String subtitle = Text.translatable("skinsies.menu.subtitle").getString();
		int subMax = Math.max(18, themeRect.x() - 10 - textX);
		subtitle = textRenderer.trimToWidth(subtitle, subMax);
		drawText(context, subtitle, textX, headerY + 17, TEXT_FAINT);

		// Часы и ONLINE
		String clock = timeString();
		int clockW = textRenderer.getWidth(clock);
		int clockX = themeRect.x() - 10 - clockW;
		drawText(context, clock, clockX, headerY + 11, TEXT_DIM);

		String online = Text.translatable("skinsies.status.online").getString();
		int onlineW = textRenderer.getWidth(online);
		int dotX = clockX - 10;
		int onlineX = dotX - 4 - onlineW;
		if (onlineX > textX + titleW + 24) {
			context.fill(dotX, headerY + 12, dotX + 4, headerY + 16, ACCENT);
			drawText(context, online, onlineX, headerY + 11, TEXT_FAINT);
		}

		// Переключатель темы
		boolean themeHover = themeRect.contains(mouseX, mouseY);
		panel(context, themeRect.x(), themeRect.y(), themeRect.w(), themeRect.h(),
			themeHover ? ITEM_BG_HOVER : ITEM_BG, themeHover ? ACCENT : BORDER_SOFT);
		String themeLabel = "theme:" + currentTheme().label();
		drawText(context, themeLabel, themeRect.x() + (themeRect.w() - textRenderer.getWidth(themeLabel)) / 2,
			themeRect.y() + 4, themeHover ? ACCENT_BRIGHT : ACCENT_DIM);

		boolean closeHover = closeRect.contains(mouseX, mouseY);
		panel(context, closeRect.x(), closeRect.y(), closeRect.w(), closeRect.h(),
			closeHover ? alpha(RED, 0.18f) : ITEM_BG, closeHover ? RED : BORDER_SOFT);
		drawX(context, closeRect.x() + 6, closeRect.y() + 6, 6, closeHover ? RED : TEXT_DIM);

		if (themeHover) {
			context.drawTooltip(textRenderer, Text.translatable("skinsies.tooltip.theme"), mouseX, mouseY);
		}
	}

	// ---------------------------------------------------------------------
	// Сайдбар
	// ---------------------------------------------------------------------

	private void drawSidebar(DrawContext context, int mouseX, int mouseY) {
		panel(context, sidebarX, contentTop, sidebarW, contentH, PANEL_BG, BORDER);
		drawText(context, "// NAV", sidebarX + 8, contentTop + 7, TEXT_FAINT);
		context.fill(sidebarX + 7, contentTop + 18, sidebarX + sidebarW - 7, contentTop + 19, BORDER_SOFT);

		for (SideItem item : sideItems) {
			boolean active;
			if (item.kind == SIDE_REFRESH) {
				active = false;
			} else if (item.kind == SIDE_FAVORITES) {
				active = favoritesMode;
			} else {
				active = !favoritesMode && (item.kind == SIDE_CAPES) == capeMode;
			}
			boolean hover = item.contains(mouseX, mouseY);

			if (active) {
				context.fill(item.x, item.y, item.x + item.w, item.y + item.h, alpha(ACCENT, 0.14f));
				context.fill(item.x, item.y, item.x + 2, item.y + item.h, ACCENT);
			} else if (hover) {
				context.fill(item.x, item.y, item.x + item.w, item.y + item.h, ITEM_BG_HOVER);
			}

			String marker = active || hover ? ">" : " ";
			int markerColor = active ? ACCENT : (hover ? ACCENT_DIM : TEXT_FAINT);
			drawText(context, marker, item.x + 5, item.y + 7, markerColor);

			Text label = switch (item.kind) {
				case SIDE_SKINS -> Text.translatable("skinsies.tab.skins");
				case SIDE_CAPES -> Text.translatable("skinsies.tab.capes");
				case SIDE_FAVORITES -> Text.translatable("skinsies.tab.favorites");
				default -> Text.translatable("skinsies.sidebar.refresh");
			};
			int count = switch (item.kind) {
				case SIDE_SKINS -> skinCountAll;
				case SIDE_CAPES -> capeCountAll;
				case SIDE_FAVORITES -> favoriteCount(capeMode);
				default -> -1;
			};
			String fullLabel = label.getString();
			boolean showCount = count >= 0 && textRenderer.getWidth(fullLabel) <= item.w - 14 - 24;
			int labelW = Math.max(20, item.w - 14 - (showCount ? 24 : 6));
			String text = textRenderer.trimToWidth(fullLabel, labelW);
			int labelColor = active ? ACCENT_BRIGHT : (hover ? TEXT : TEXT_DIM);
			drawText(context, text, item.x + 14, item.y + 7, labelColor);

			if (showCount) {
				String c = String.format(Locale.ROOT, "%02d", count);
				int cw = textRenderer.getWidth(c);
				drawText(context, c, item.x + item.w - 6 - cw, item.y + 7,
					active ? ACCENT : TEXT_FAINT);
			} else if (item.kind == SIDE_REFRESH) {
				String c = "R";
				drawText(context, c, item.x + item.w - 6 - textRenderer.getWidth(c), item.y + 7,
					hover ? ACCENT : TEXT_FAINT);
			}
		}

		int by = navBottom + 1;
		if (contentBottom - by > 10) {
			context.fill(sidebarX + 7, by, sidebarX + sidebarW - 7, by + 1, BORDER_SOFT);
			if (contentBottom - by > 22) {
				drawText(context, Text.translatable("skinsies.menu.version").getString(),
					sidebarX + 8, by + 5, TEXT_FAINT);
			}
			if (contentBottom - by > 34) {
				drawText(context, "F7  MENU", sidebarX + 8, by + 16, TEXT_FAINT);
			}
			if (contentBottom - by > 46) {
				drawText(context, ">_", sidebarX + 8, by + 27, ACCENT_DIM);
			}
		}
	}

	// ---------------------------------------------------------------------
	// Центр: поиск и сетка файлов
	// ---------------------------------------------------------------------

	private void drawCenter(DrawContext context, int mouseX, int mouseY, long now) {
		panel(context, centerX, contentTop, centerW, contentH, PANEL_BG_SOFT, BORDER);
		int innerX = centerX + PAD;
		int innerW = Math.max(24, centerW - PAD * 2);

		// Сетка и наведение считаем заранее, чтобы подпись в поиске была актуальной
		updateScrollBounds();
		buildCards();
		hoveredCard = null;
		if (mouseX >= gridX && mouseX < gridX + gridW - SCROLLBAR
			&& mouseY >= gridY && mouseY < gridY + gridH) {
			for (Card card : cards) {
				if (new Rect(card.x, card.y, cardSize, cardSize).contains(mouseX, mouseY)) {
					hoveredCard = card;
					break;
				}
			}
		}

		// Путь
		String path = favoritesMode
			? "~/config/skinsies/favorites"
			: (capeMode ? "~/config/skinsies/capes" : "~/config/skinsies/skins");
		String countLabel = String.format(Locale.ROOT, "%02d FILES", filtered.size());
		int countW = textRenderer.getWidth(countLabel);
		drawText(context, ">", innerX, pathY, ACCENT);
		String shownPath = textRenderer.trimToWidth(path, Math.max(12, innerW - countW - 12));
		drawText(context, shownPath, innerX + 8, pathY, TEXT_DIM);
		drawText(context, countLabel, innerX + innerW - countW, pathY, TEXT_FAINT);

		// Поиск
		boolean searchHover = searchRect.contains(mouseX, mouseY);
		panel(context, searchX, searchY, searchW, searchH,
			searchFocused ? ITEM_BG_HOVER : ITEM_BG,
			searchFocused ? ACCENT : (searchHover ? BORDER_BRIGHT : BORDER_SOFT));
		drawText(context, ">", searchX + 6, searchY + 6, ACCENT);

		boolean emptyQuery = searchQuery.isEmpty();
		String placeholder = Text.translatable("skinsies.search").getString();
		String shown = emptyQuery ? placeholder : textRenderer.trimToWidth(searchQuery, searchW - 26);
		int shownColor = emptyQuery && !searchFocused ? TEXT_FAINT : TEXT;
		drawText(context, shown, searchX + 16, searchY + 6, shownColor);

		if (searchFocused && ((now / 500L) % 2L == 0L)) {
			int caretX = searchX + 16 + textRenderer.getWidth(shown);
			caretX = Math.min(caretX, searchX + searchW - 5);
			context.fill(caretX, searchY + 4, caretX + 1, searchY + 16, ACCENT);
		}

		if (chipW > 0) {
			panel(context, chipX, searchY, chipW, searchH, ITEM_BG, BORDER_SOFT);
			String chip;
			int chipColor;
			if (hoveredCard != null) {
				chip = displayName(hoveredCard.file);
				chipColor = ACCENT_BRIGHT;
			} else {
				chip = Text.translatable("skinsies.search.match", filtered.size()).getString();
				chipColor = TEXT_FAINT;
			}
			chip = textRenderer.trimToWidth(chip, chipW - 8);
			drawText(context, chip, chipX + (chipW - textRenderer.getWidth(chip)) / 2,
				searchY + 6, chipColor);
		}

		// Сетка
		border(context, gridX, gridY, gridX + gridW - SCROLLBAR, gridY + gridH, BORDER_SOFT);

		context.enableScissor(gridX, gridY, gridX + gridW - SCROLLBAR, gridY + gridH);
		for (Card card : cards) {
			drawCard(context, card);
		}
		context.disableScissor();

		drawScrollbar(context, mouseX, mouseY);

		if (filtered.isEmpty()) {
			int emptyX = gridX + (gridW - SCROLLBAR) / 2;
			int emptyY = gridY + gridH / 2;
			if (files.isEmpty()) {
				drawCentered(context, Text.translatable("skinsies.empty"), emptyX, emptyY - 6, TEXT_DIM);
				drawCentered(context, Text.translatable("skinsies.empty.path"), emptyX, emptyY + 8, TEXT_FAINT);
			} else if (favoritesMode && searchQuery.isEmpty()) {
				drawCentered(context, Text.translatable("skinsies.empty.favorites"), emptyX, emptyY - 6, TEXT_DIM);
				drawCentered(context, Text.translatable("skinsies.empty.favorites.hint"), emptyX, emptyY + 8, TEXT_FAINT);
			} else {
				drawCentered(context, Text.translatable("skinsies.empty.search"), emptyX, emptyY, TEXT_DIM);
			}
		}
	}

	private void buildCards() {
		cards.clear();
		if (filtered.isEmpty()) {
			return;
		}
		int rowHeight = cardSize + CARD_GAP;
		int offset = Math.round(scrollSmooth);
		int rows = (filtered.size() + cols - 1) / cols;
		int firstRow = Math.max(0, offset / rowHeight);
		int lastRow = Math.min(rows - 1, (offset + gridH) / rowHeight);

		for (int row = firstRow; row <= lastRow; row++) {
			for (int col = 0; col < cols; col++) {
				int index = row * cols + col;
				if (index >= filtered.size()) {
					break;
				}
				int x = gridX + col * (cardSize + CARD_GAP);
				int y = gridY + row * rowHeight - offset;
				if (y + cardSize <= gridY || y >= gridY + gridH) {
					continue;
				}
				cards.add(new Card(x, y, index, filtered.get(index)));
			}
		}
	}

	private void drawCard(DrawContext context, Card card) {
		boolean selected = equalsFile(card.file, selectedFile);
		boolean applied = equalsFile(card.file, appliedFile());
		boolean hover = card == hoveredCard;

		int background = selected ? CARD_BG_SELECTED : (hover ? CARD_BG_HOVER : CARD_BG);
		panel(context, card.x, card.y, cardSize, cardSize, background,
			selected ? ACCENT : (hover ? BORDER_BRIGHT : BORDER_SOFT));

		int inset = cardSize >= 44 ? 6 : 4;
		int thumb = cardSize - inset * 2;
		if (thumb >= 12 && bodyModel() != null) {
			CustomSkinManager.PreviewTexture preview = previewOf(card.file, capeMode);
			if (preview != null) {
				float scale = 0.97f * thumb / 2.125f;
				int x1 = card.x + inset;
				int y1 = card.y + inset;
				int x2 = x1 + thumb;
				int y2 = y1 + thumb;

				if (capeMode && capeModel != null) {
					Identifier body = baseBodyTexture();
					if (body != null) {
						context.addPlayerSkin(bodyModel(), body, scale, DEFAULT_PITCH, CAPE_YAW, -1.0625f,
							x1, y1, x2, y2);
					}
					context.addPlayerSkin(capeModel, preview.id(), scale, DEFAULT_PITCH, CAPE_YAW, -1.0625f,
						x1, y1, x2, y2);
				} else {
					context.addPlayerSkin(bodyModel(), preview.id(), scale, DEFAULT_PITCH, SKIN_YAW, -1.0625f,
						x1, y1, x2, y2);
				}
			}
		}

		if (selected) {
			context.fill(card.x, card.y, card.x + 2, card.y + cardSize, ACCENT);
		}

		if (applied) {
			context.fill(card.x + 4, card.y + cardSize - 3, card.x + cardSize - 4, card.y + cardSize - 1, ACCENT);
		}

		if (cardSize >= 40 && manager().isFavorite(capeMode, card.file)) {
			drawStar(context, card.x + cardSize - 11, card.y + 2, AMBER);
		}

		if (cardSize >= 36) {
			String index = String.format(Locale.ROOT, "%02d", card.index + 1);
			drawText(context, index, card.x + 3, card.y + cardSize - 10,
				selected ? ACCENT : TEXT_FAINT);
		}
	}

	private void drawScrollbar(DrawContext context, int mouseX, int mouseY) {
		int trackX = gridX + gridW - SCROLLBAR + 1;
		int trackW = SCROLLBAR - 2;
		context.fill(trackX, gridY, trackX + trackW, gridY + gridH, TRACK_BG);
		border(context, trackX, gridY, trackX + trackW, gridY + gridH, BORDER_SOFT);
		if (scrollMax <= 0) {
			return;
		}

		int thumbH = scrollThumbHeight();
		int thumbY = scrollThumbY(thumbH);
		boolean hover = mouseX >= trackX - 2 && mouseX < trackX + trackW + 2
			&& mouseY >= gridY && mouseY < gridY + gridH;
		int color = draggingScrollbar || hover ? ACCENT : ACCENT_DIM;
		context.fill(trackX, thumbY, trackX + trackW, thumbY + thumbH, color);
	}

	private int contentHeight() {
		int rows = Math.max(1, (filtered.size() + cols - 1) / cols);
		return rows * cardSize + (rows - 1) * CARD_GAP;
	}

	private int scrollThumbHeight() {
		int content = contentHeight();
		if (content <= gridH) {
			return gridH;
		}
		return MathHelper.clamp(gridH * gridH / content, 18, gridH);
	}

	private int scrollThumbY(int thumbH) {
		if (scrollMax <= 0) {
			return gridY;
		}
		float ratio = MathHelper.clamp(scrollSmooth / scrollMax, 0f, 1f);
		return gridY + Math.round((gridH - thumbH) * ratio);
	}

	// ---------------------------------------------------------------------
	// Панель превью
	// ---------------------------------------------------------------------

	private void drawPreviewPanel(DrawContext context, int mouseX, int mouseY) {
		panel(context, previewPanelX, previewPanelY, previewPanelW, previewPanelH, PANEL_BG, BORDER);

		context.fill(viewportX, viewportY, viewportX + viewportW, viewportY + viewportH, VIEWPORT_BG);
		border(context, viewportX, viewportY, viewportX + viewportW, viewportY + viewportH, BORDER_SOFT);
		renderBigPreview(context);

		drawText(context, String.format(Locale.ROOT, "x%.2f", zoom),
			viewportX + 5, viewportY + viewportH - 12, TEXT_FAINT);

		CustomSkinManager.PreviewTexture selected = selectedPreview();
		if (selected != null) {
			boolean hd = selected.width() > 64 || selected.height() > 64;
			panel(context, hdBadgeRect.x(), hdBadgeRect.y(), hdBadgeRect.w(), hdBadgeRect.h(),
				hd ? alpha(ACCENT, 0.18f) : ITEM_BG, hd ? ACCENT : BORDER_SOFT);
			String badge = hd ? "HD" : "SD";
			drawText(context, badge, hdBadgeRect.x() + (hdBadgeRect.w() - textRenderer.getWidth(badge)) / 2,
				hdBadgeRect.y() + 2, hd ? ACCENT_BRIGHT : TEXT_FAINT);
		}

		boolean modelHover = modelBadgeRect.contains(mouseX, mouseY);
		panel(context, modelBadgeRect.x(), modelBadgeRect.y(), modelBadgeRect.w(), modelBadgeRect.h(),
			modelHover ? ITEM_BG_HOVER : ITEM_BG, modelHover ? ACCENT : BORDER_SOFT);
		String modelText = Text.translatable(slim ? "skinsies.model.short.slim" : "skinsies.model.short.wide").getString();
		drawText(context, modelText, modelBadgeRect.x() + (modelBadgeRect.w() - textRenderer.getWidth(modelText)) / 2,
			modelBadgeRect.y() + 2, modelHover ? ACCENT_BRIGHT : TEXT_DIM);

		if (viewportH >= 46) {
			drawMiniControl(context, resetViewRect, "R", mouseX, mouseY);
			drawMiniControl(context, zoomOutRect, "-", mouseX, mouseY);
			drawMiniControl(context, zoomInRect, "+", mouseX, mouseY);
		}
		if (modelHover) {
			context.drawTooltip(textRenderer, Text.translatable("skinsies.tooltip.model"), mouseX, mouseY);
		} else if (resetViewRect.contains(mouseX, mouseY)) {
			context.drawTooltip(textRenderer, Text.translatable("skinsies.tooltip.resetview"), mouseX, mouseY);
		} else if (zoomInRect.contains(mouseX, mouseY)) {
			context.drawTooltip(textRenderer, Text.translatable("skinsies.tooltip.zoomin"), mouseX, mouseY);
		} else if (zoomOutRect.contains(mouseX, mouseY)) {
			context.drawTooltip(textRenderer, Text.translatable("skinsies.tooltip.zoomout"), mouseX, mouseY);
		}

		// Имя и характеристики
		boolean hasSelection = selectedFile != null && !selectedFile.isEmpty();
		boolean favorite = hasSelection && manager().isFavorite(capeMode, selectedFile);
		boolean starHover = hasSelection && favoriteRect.contains(mouseX, mouseY);
		if (hasSelection) {
			int starColor = favorite ? AMBER : (starHover ? AMBER : TEXT_FAINT);
			drawStar(context, favoriteRect.x() + 1, favoriteRect.y() + 1, starColor);
			if (starHover) {
				context.drawTooltip(textRenderer,
					Text.translatable(favorite ? "skinsies.tooltip.unfavorite" : "skinsies.tooltip.favorite"),
					mouseX, mouseY);
			}
		}

		int nameW = Math.max(16, viewportW - (hasSelection ? favoriteRect.w() + 4 : 0));
		drawText(context, ">", viewportX, infoNameY, ACCENT);
		String name = hasSelection
			? textRenderer.trimToWidth(displayName(selectedFile), nameW - 8)
			: textRenderer.trimToWidth(Text.translatable("skinsies.current.none").getString(), nameW - 8);
		drawText(context, name, viewportX + 8, infoNameY, hasSelection ? TEXT : TEXT_DIM);

		String meta;
		if (selected != null) {
			String kind = Text.translatable(capeMode ? "skinsies.preview.cape" : "skinsies.preview.skin").getString();
			meta = selected.width() + "x" + selected.height() + " px  ·  " + kind
				+ "  ·  " + (selected.width() > 64 || selected.height() > 64 ? "HD" : "SD");
			if (equalsFile(selectedFile, appliedFile())) {
				meta += "  ·  " + Text.translatable("skinsies.preview.applied").getString();
			}
		} else {
			meta = "—";
		}
		meta = textRenderer.trimToWidth(meta, viewportW);
		drawText(context, meta, viewportX, infoMetaY,
			equalsFile(selectedFile, appliedFile()) && selected != null ? ACCENT_DIM : TEXT_FAINT);

		boolean resetHover = mouseX >= resetX && mouseX < resetX + resetW
			&& mouseY >= btnY && mouseY < btnY + btnH;
		boolean resetEnabled = selectedFile != null || appliedFile() != null;
		drawButton(context, resetX, btnY, resetW, btnH,
			Text.translatable("skinsies.button.reset"), false, resetEnabled, resetHover);

		boolean applyHover = mouseX >= applyX && mouseX < applyX + applyW
			&& mouseY >= btnY && mouseY < btnY + btnH;
		drawButton(context, applyX, btnY, applyW, btnH,
			Text.translatable("skinsies.button.apply"), true, selectedFile != null, applyHover);
	}

	private void drawMiniControl(DrawContext context, Rect r, String label, int mouseX, int mouseY) {
		boolean hover = r.contains(mouseX, mouseY);
		panel(context, r.x(), r.y(), r.w(), r.h(), hover ? ITEM_BG_HOVER : ITEM_BG, hover ? ACCENT : BORDER_SOFT);
		int color = hover ? ACCENT_BRIGHT : TEXT_DIM;
		drawText(context, label, r.x() + (r.w() - textRenderer.getWidth(label)) / 2, r.y() + 3, color);
	}

	private void renderBigPreview(DrawContext context) {
		Identifier body = bigBodyTexture();
		Identifier cape = bigCapeTexture();
		if (body == null || viewportW <= 0 || viewportH <= 0 || bodyModel() == null) {
			return;
		}

		float base = 0.97f * viewportH / 2.125f * zoom;
		float widthLimit = viewportW / 1.75f;
		float scale = Math.max(8f, Math.min(base, widthLimit));
		boolean backView = isBackView(yRotation);

		if (backView) {
			context.addPlayerSkin(bodyModel(), body, scale, xRotation, yRotation, -1.0625f,
				viewportX, viewportY, viewportX + viewportW, viewportY + viewportH);
			if (cape != null && capeModel != null) {
				context.addPlayerSkin(capeModel, cape, scale, xRotation, yRotation, -1.0625f,
					viewportX, viewportY, viewportX + viewportW, viewportY + viewportH);
			}
		} else {
			if (cape != null && capeModel != null) {
				context.addPlayerSkin(capeModel, cape, scale, xRotation, yRotation, -1.0625f,
					viewportX, viewportY, viewportX + viewportW, viewportY + viewportH);
			}
			context.addPlayerSkin(bodyModel(), body, scale, xRotation, yRotation, -1.0625f,
				viewportX, viewportY, viewportX + viewportW, viewportY + viewportH);
		}
	}

	// ---------------------------------------------------------------------
	// Нижний системный лог
	// ---------------------------------------------------------------------

	private void drawFooter(DrawContext context, long now) {
		panel(context, headerX, logY, headerW, logH, PANEL_BG, BORDER);
		String logTitle = Text.translatable("skinsies.log.title").getString();
		drawText(context, logTitle, headerX + 9, logY + 6, ACCENT_DIM);
		int dividerX = headerX + 9 + textRenderer.getWidth(logTitle) + 8;
		context.fill(dividerX, logY + 4, dividerX + 1, logY + logH - 4, BORDER_SOFT);

		String online = Text.translatable("skinsies.status.online").getString();
		long up = Math.max(0L, (now - sessionStart) / 1000L);
		String upText = String.format(Locale.ROOT, "T+%02d:%02d", (up / 60L) % 100L, up % 60L);
		int rightW = Math.max(textRenderer.getWidth(online) + 8, textRenderer.getWidth(upText));
		int rightX = headerX + headerW - 8 - rightW;
		context.fill(rightX - 6, logY + 4, rightX - 5, logY + logH - 4, BORDER_SOFT);
		context.fill(rightX, logY + 7, rightX + 4, logY + 11, ACCENT);
		drawText(context, online, rightX + 7, logY + 6, TEXT_FAINT);
		drawText(context, upText, rightX, logY + logH - 14, TEXT_FAINT);

		int logX = dividerX + 8;
		int avail = Math.max(24, rightX - 8 - logX);
		int newestY = logY + logH - 14;
		int olderY = logY + 6;
		if (log.size() > 1) {
			drawLogLine(context, log.get(log.size() - 2), logX, olderY, avail, false, now);
		}
		if (!log.isEmpty()) {
			drawLogLine(context, log.get(log.size() - 1), logX, newestY, avail, true, now);
		}
	}

	private void drawLogLine(DrawContext context, LogEntry entry, int x, int y, int maxW,
							 boolean newest, long now) {
		String time = "[" + entry.time() + "] ";
		String tag = entry.tag() + " ";
		boolean compact = maxW < 220;
		if (compact) {
			time = "";
		}
		int timeW = textRenderer.getWidth(time);
		int tagW = textRenderer.getWidth(tag);
		int msgW = Math.max(0, maxW - timeW - tagW);

		String msg = entry.text();
		if (newest) {
			int chars = (int) Math.min(msg.length(), Math.max(0L, now - entry.createdAt()) / 14L);
			msg = msg.substring(0, chars);
		}
		msg = textRenderer.trimToWidth(msg, msgW);

		int msgX = x + timeW + tagW;
		drawText(context, time, x, y, TEXT_FAINT);
		drawText(context, tag, x + timeW, y, entry.tagColor());
		drawText(context, msg, msgX, y, newest ? TEXT : TEXT_DIM);

		if (newest) {
			int cx = msgX + textRenderer.getWidth(msg) + 2;
			if (cx + 4 < x + maxW) {
				context.fill(cx, y - 1, cx + 4, y + 8, ACCENT);
			}
		}
	}

	// ---------------------------------------------------------------------
	// Ввод
	// ---------------------------------------------------------------------

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (click.button() != 0) {
			return super.mouseClicked(click, doubled);
		}
		double mouseX = click.x();
		double mouseY = click.y();
		long now = System.currentTimeMillis();

		if (closeRect.contains(mouseX, mouseY)) {
			clickSound();
			close();
			return true;
		}

		if (themeRect.contains(mouseX, mouseY)) {
			cycleTheme();
			return true;
		}

		for (SideItem item : sideItems) {
			if (!item.contains(mouseX, mouseY)) {
				continue;
			}
			if (item.kind == SIDE_REFRESH) {
				refresh();
			} else if (item.kind == SIDE_FAVORITES) {
				toggleFavoritesView();
			} else {
				switchTab(item.kind == SIDE_CAPES);
			}
			return true;
		}

		if (searchRect.contains(mouseX, mouseY)) {
			searchFocused = true;
			return true;
		}
		searchFocused = false;

		if (modelBadgeRect.contains(mouseX, mouseY)) {
			toggleModel();
			return true;
		}
		if (resetViewRect.contains(mouseX, mouseY)) {
			xRotation = DEFAULT_PITCH;
			yRotation = capeMode ? CAPE_YAW : SKIN_YAW;
			yawVelocity = 0f;
			zoomTarget = 1f;
			lastInteractionMs = now;
			clickSound();
			return true;
		}
		if (zoomInRect.contains(mouseX, mouseY)) {
			zoomTarget = MathHelper.clamp(zoomTarget + 0.15f, ZOOM_MIN, ZOOM_MAX);
			lastInteractionMs = now;
			clickSound();
			return true;
		}
		if (zoomOutRect.contains(mouseX, mouseY)) {
			zoomTarget = MathHelper.clamp(zoomTarget - 0.15f, ZOOM_MIN, ZOOM_MAX);
			lastInteractionMs = now;
			clickSound();
			return true;
		}
		if (selectedFile != null && favoriteRect.contains(mouseX, mouseY)) {
			toggleFavorite();
			return true;
		}

		boolean overGrid = mouseX >= gridX && mouseX < gridX + gridW - SCROLLBAR
			&& mouseY >= gridY && mouseY < gridY + gridH;
		if (overGrid) {
			for (Card card : cards) {
				if (new Rect(card.x, card.y, cardSize, cardSize).contains(mouseX, mouseY)) {
					boolean alreadySelected = equalsFile(card.file, selectedFile);
					selectFile(card.file);
					if (doubled && alreadySelected) {
						applySelected();
					}
					return true;
				}
			}
		}

		if (scrollMax > 0 && mouseX >= gridX + gridW - SCROLLBAR && mouseX < gridX + gridW
			&& mouseY >= gridY && mouseY < gridY + gridH) {
			int thumbH = scrollThumbHeight();
			int thumbY = scrollThumbY(thumbH);
			scrollGrab = MathHelper.clamp(mouseY - thumbY, 0, thumbH);
			draggingScrollbar = true;
			updateScrollFromMouse(mouseY);
			return true;
		}

		if (mouseX >= applyX && mouseX < applyX + applyW && mouseY >= btnY && mouseY < btnY + btnH) {
			applySelected();
			return true;
		}
		if (mouseX >= resetX && mouseX < resetX + resetW && mouseY >= btnY && mouseY < btnY + btnH) {
			resetSelected();
			return true;
		}

		if (mouseX >= viewportX && mouseX < viewportX + viewportW
			&& mouseY >= viewportY && mouseY < viewportY + viewportH) {
			draggingPreview = true;
			lastInteractionMs = now;
			return true;
		}

		return super.mouseClicked(click, doubled);
	}

	@Override
	public boolean mouseDragged(Click click, double offsetX, double offsetY) {
		long now = System.currentTimeMillis();
		if (draggingScrollbar) {
			updateScrollFromMouse(click.y());
			return true;
		}
		if (draggingPreview) {
			yRotation += (float) offsetX * 2.5f;
			xRotation = MathHelper.clamp(xRotation - (float) offsetY * 2.5f, -50f, 50f);
			yawVelocity = (float) offsetX * 6f;
			lastInteractionMs = now;
			return true;
		}
		return super.mouseDragged(click, offsetX, offsetY);
	}

	@Override
	public boolean mouseReleased(Click click) {
		if (draggingPreview || draggingScrollbar) {
			draggingPreview = false;
			draggingScrollbar = false;
			lastInteractionMs = System.currentTimeMillis();
			return true;
		}
		return super.mouseReleased(click);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		if (mouseX >= viewportX && mouseX < viewportX + viewportW
			&& mouseY >= viewportY && mouseY < viewportY + viewportH) {
			zoomTarget = MathHelper.clamp(zoomTarget + (float) verticalAmount * 0.08f, ZOOM_MIN, ZOOM_MAX);
			lastInteractionMs = System.currentTimeMillis();
			return true;
		}
		if (mouseX >= gridX && mouseX < gridX + gridW
			&& mouseY >= gridY && mouseY < gridY + gridH
			&& scrollMax > 0) {
			int step = Math.max(12, cardSize + CARD_GAP);
			int delta = (int) Math.round(verticalAmount * step);
			scrollOffset = MathHelper.clamp(scrollOffset - delta, 0, scrollMax);
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
	}

	@Override
	public boolean keyPressed(KeyInput input) {
		int key = input.key();
		if (searchFocused) {
			if (key == GLFW.GLFW_KEY_ESCAPE) {
				searchFocused = false;
				return true;
			}
			if (key == GLFW.GLFW_KEY_BACKSPACE) {
				if (!searchQuery.isEmpty()) {
					searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
					applyFilter(true);
				}
				return true;
			}
			if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
				searchFocused = false;
				return true;
			}
		} else {
			if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
				applySelected();
				return true;
			}
			if (key == GLFW.GLFW_KEY_TAB) {
				cycleMode();
				return true;
			}
			if (key == GLFW.GLFW_KEY_SLASH) {
				searchFocused = true;
				swallowSlash = true;
				return true;
			}
			if (key == GLFW.GLFW_KEY_UP) {
				moveSelection(0, -1);
				return true;
			}
			if (key == GLFW.GLFW_KEY_DOWN) {
				moveSelection(0, 1);
				return true;
			}
			if (key == GLFW.GLFW_KEY_LEFT) {
				moveSelection(-1, 0);
				return true;
			}
			if (key == GLFW.GLFW_KEY_RIGHT) {
				moveSelection(1, 0);
				return true;
			}
		}
		return super.keyPressed(input);
	}

	@Override
	public boolean charTyped(CharInput input) {
		if (swallowSlash) {
			swallowSlash = false;
			return true;
		}
		if (!searchFocused) {
			return super.charTyped(input);
		}
		if (!input.isValidChar() || searchQuery.length() >= 40) {
			return false;
		}
		String typed = input.asString();
		if (typed.isEmpty()) {
			return false;
		}
		searchQuery += typed;
		applyFilter(true);
		return true;
	}

	// ---------------------------------------------------------------------
	// Действия
	// ---------------------------------------------------------------------

	private void updateScrollFromMouse(double mouseY) {
		int thumbH = scrollThumbHeight();
		int track = Math.max(1, gridH - thumbH);
		double offset = (mouseY - scrollGrab - gridY) / track;
		scrollOffset = MathHelper.clamp((int) Math.round(offset * scrollMax), 0, scrollMax);
	}

	private void selectFile(String file) {
		long now = System.currentTimeMillis();
		lastInteractionMs = now;
		if (equalsFile(file, selectedFile)) {
			clickSound();
			return;
		}
		selectedFile = file;
		addLog("CMD", TEXT_DIM, Text.translatable("skinsies.log.select", kindWord(), displayName(file)).getString());
		clickSound();
	}

	private void switchTab(boolean cape) {
		if (capeMode == cape && !favoritesMode) {
			return;
		}
		long now = System.currentTimeMillis();
		capeMode = cape;
		favoritesMode = false;
		xRotation = DEFAULT_PITCH;
		yRotation = cape ? CAPE_YAW : SKIN_YAW;
		yawVelocity = 0f;
		zoomTarget = 1f;
		scrollOffset = 0;
		scrollSmooth = 0f;
		searchQuery = "";
		selectedFile = savedFile(cape);
		reloadFiles();
		refreshCounts();
		lastInteractionMs = now;
		addLog("CMD", TEXT_DIM, Text.translatable("skinsies.log.tab", cape ? "capes" : "skins").getString());
		clickSound();
	}

	private void toggleFavoritesView() {
		favoritesMode = !favoritesMode;
		scrollOffset = 0;
		scrollSmooth = 0f;
		applyFilter(true);
		addLog("SYS", AMBER, Text.translatable(favoritesMode
			? "skinsies.log.filter.fav" : "skinsies.log.filter.all").getString());
		clickSound();
	}

	private void cycleMode() {
		if (!favoritesMode) {
			if (!capeMode) {
				switchTab(true);
			} else {
				toggleFavoritesView();
			}
		} else {
			switchTab(false);
		}
	}

	private void toggleFavorite() {
		if (selectedFile == null) {
			return;
		}
		boolean added = manager().toggleFavorite(capeMode, selectedFile);
		addLog("FAV", AMBER, Text.translatable(added
			? "skinsies.log.fav.add" : "skinsies.log.fav.remove", displayName(selectedFile)).getString());
		if (favoritesMode) {
			applyFilter(false);
		}
		clickSound();
	}

	private void refresh() {
		previewCache.clear();
		reloadFiles();
		refreshCounts();
		updateScrollBounds();
		addLog("SYS", INFO, Text.translatable("skinsies.log.refresh",
			capeMode ? "capes" : "skins").getString());
		addLog("SYS", INFO, scanLine());
		if (capeMode ? capeCountAll == 0 : skinCountAll == 0) {
			addLog("WRN", AMBER, Text.translatable("skinsies.log.no.files",
				capeMode ? "capes" : "skins").getString());
		}
		clickSound();
	}

	private void toggleModel() {
		slim = !slim;

		CustomSkinManager manager = manager();
		manager.config().skinModel = slim ? "slim" : "wide";
		manager.config().save();

		if (client != null && client.player != null) {
			String saved = manager.getSavedSkin();
			if (saved != null && !saved.isEmpty()) {
				manager.selectSkin(client.player.getUuid(), saved,
					slim ? PlayerSkinType.SLIM : PlayerSkinType.WIDE);
			}
		}

		addLog("CMD", TEXT_DIM, Text.translatable("skinsies.log.model", slim ? "SLIM" : "WIDE").getString());
		clickSound();
	}

	private void applySelected() {
		if (client == null || client.player == null || selectedFile == null) {
			return;
		}
		UUID uuid = client.player.getUuid();
		CustomSkinManager manager = manager();

		boolean success = capeMode
			? manager.selectCape(uuid, selectedFile)
			: manager.selectSkin(uuid, selectedFile, slim ? PlayerSkinType.SLIM : PlayerSkinType.WIDE);

		if (success) {
			addLog("OK", ACCENT, Text.translatable("skinsies.log.applied", kindWord(),
				displayName(selectedFile)).getString());
			successSound();
		} else {
			addLog("ERR", RED, Text.translatable("skinsies.log.failed", displayName(selectedFile)).getString());
			errorSound();
		}
	}

	private void resetSelected() {
		if (client == null || client.player == null) {
			return;
		}
		UUID uuid = client.player.getUuid();
		CustomSkinManager manager = manager();

		if (capeMode) {
			manager.resetCape(uuid);
		} else {
			manager.resetSkin(uuid);
		}
		selectedFile = null;
		addLog("CMD", TEXT_DIM, Text.translatable("skinsies.log.reset", kindWord()).getString());
		clickSound();
	}

	private void moveSelection(int dc, int dr) {
		if (filtered.isEmpty()) {
			return;
		}
		int index = indexOfFile(selectedFile);
		if (index < 0) {
			index = 0;
		}
		int row = index / cols;
		int col = index % cols;
		int rows = (filtered.size() + cols - 1) / cols;
		col = MathHelper.clamp(col + dc, 0, cols - 1);
		row = MathHelper.clamp(row + dr, 0, Math.max(0, rows - 1));
		int next = MathHelper.clamp(row * cols + col, 0, filtered.size() - 1);
		String file = filtered.get(next);
		selectFile(file);
		ensureVisible(next);
	}

	private void ensureVisible(int index) {
		int row = index / cols;
		int top = row * (cardSize + CARD_GAP);
		int bottom = top + cardSize;
		if (top < scrollOffset) {
			scrollOffset = top;
		} else if (bottom > scrollOffset + gridH) {
			scrollOffset = bottom - gridH;
		}
		scrollOffset = MathHelper.clamp(scrollOffset, 0, scrollMax);
	}

	private String kindWord() {
		return Text.translatable(capeMode ? "skinsies.kind.cape" : "skinsies.kind.skin").getString();
	}

	// ---------------------------------------------------------------------
	// Лог и звуки
	// ---------------------------------------------------------------------

	private void addLog(String tag, int color, String text) {
		log.add(new LogEntry(System.currentTimeMillis(), timeString(), tag, color, text));
		if (log.size() > 40) {
			log.remove(0);
		}
	}

	private void clickSound() {
		if (client != null) {
			ClickableWidget.playClickSound(client.getSoundManager());
		}
	}

	private void successSound() {
		if (client != null) {
			client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.BLOCK_NOTE_BLOCK_PLING, 0.55f));
		}
	}

	private void errorSound() {
		if (client != null) {
			client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.BLOCK_NOTE_BLOCK_BASS, 0.45f));
		}
	}

	// ---------------------------------------------------------------------
	// Помощники отрисовки
	// ---------------------------------------------------------------------

	private static void panel(DrawContext context, int x, int y, int w, int h, int background, int borderColor) {
		context.fill(x, y, x + w, y + h, background);
		border(context, x, y, x + w, y + h, borderColor);
	}

	private static void border(DrawContext context, int left, int top, int right, int bottom, int color) {
		context.fill(left, top, right, top + 1, color);
		context.fill(left, bottom - 1, right, bottom, color);
		context.fill(left, top + 1, left + 1, bottom - 1, color);
		context.fill(right - 1, top + 1, right, bottom - 1, color);
	}

	private void drawText(DrawContext context, String text, int x, int y, int color) {
		context.drawText(textRenderer, text, x, y, color, false);
	}

	private void drawCentered(DrawContext context, Text text, int centerX, int y, int color) {
		String value = text.getString();
		drawText(context, value, centerX - textRenderer.getWidth(value) / 2, y, color);
	}

	private void drawButton(DrawContext context, int x, int y, int w, int h, Text label,
							boolean primary, boolean enabled, boolean hover) {
		int background;
		int borderColor;
		int textColor;

		if (primary) {
			background = enabled ? (hover ? ACCENT_BRIGHT : ACCENT) : DISABLED_BG;
			borderColor = enabled ? (hover ? ACCENT_BRIGHT : ACCENT) : BORDER_SOFT;
			textColor = enabled ? TEXT_DARK : DISABLED_TEXT;
		} else {
			background = hover && enabled ? ITEM_BG_HOVER : ITEM_BG;
			borderColor = hover && enabled ? ACCENT : (enabled ? BORDER : BORDER_SOFT);
			textColor = enabled ? (hover ? ACCENT_BRIGHT : TEXT_DIM) : DISABLED_TEXT;
		}

		panel(context, x, y, w, h, background, borderColor);

		String shown = textRenderer.trimToWidth(label.getString(), w - 8);
		drawText(context, shown, x + (w - textRenderer.getWidth(shown)) / 2,
			y + (h - 8) / 2, textColor);
	}

	private static void drawX(DrawContext context, int x, int y, int size, int color) {
		for (int i = 0; i < size; i++) {
			context.fill(x + i, y + i, x + i + 1, y + i + 1, color);
			context.fill(x + size - 1 - i, y + i, x + size - i, y + i + 1, color);
		}
	}

	private static final String[] STAR = {
		"....#....",
		"....#....",
		"...###...",
		"..#####..",
		"#########",
		"..#####..",
		"...###...",
		"....#....",
		"....#...."
	};

	private static void drawStar(DrawContext context, int left, int top, int color) {
		for (int y = 0; y < STAR.length; y++) {
			String row = STAR[y];
			for (int x = 0; x < row.length(); x++) {
				if (row.charAt(x) == '#') {
					context.fill(left + x, top + y, left + x + 1, top + y + 1, color);
				}
			}
		}
	}

	// ---------------------------------------------------------------------
	// Утилиты
	// ---------------------------------------------------------------------

	private static int alpha(int color, float factor) {
		int a = (int) (((color >>> 24) & 0xFF) * MathHelper.clamp(factor, 0f, 1f));
		return (a << 24) | (color & 0xFFFFFF);
	}

	private static String timeString() {
		LocalTime time = LocalTime.now();
		return String.format(Locale.ROOT, "%02d:%02d:%02d", time.getHour(), time.getMinute(), time.getSecond());
	}

	private static String displayName(String file) {
		String name = file;
		if (name.toLowerCase(Locale.ROOT).endsWith(".png")) {
			name = name.substring(0, name.length() - 4);
		}
		return name;
	}

	private static boolean equalsFile(String file, String other) {
		return file != null && other != null && file.equalsIgnoreCase(other);
	}

	private static boolean isBackView(float yaw) {
		float normalized = ((yaw % 360f) + 360f) % 360f;
		return normalized > 90f && normalized < 270f;
	}
}
