package com.skinsies.client.gui;

import com.skinsies.client.SkinsiesClient;
import com.skinsies.client.skin.CustomSkinManager;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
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
 * Skinsies — тёмный минималистичный девелоперский интерфейс выбора скинов и плащей.
 *
 * Стилистика: dark minimalist developer UI в духе opencode — глубокий тёмный фон,
 * пиксельный логотип-вордмарк, сайдбар с плавными анимациями, тонкие бордеры,
 * скруглённые панели и оранжевый акцент (цвет выбирается темой).
 */
public class SkinsiesScreen extends Screen {
	// ---------------------------------------------------------------------
	// Палитра
	// ---------------------------------------------------------------------
	private static final int CANVAS = 0xFF0B0B0D;
	private static final int SIDEBAR_BG = 0xFF0E0E11;
	private static final int FOOTER_BG = 0xFF0C0C0F;
	private static final int SURFACE = 0xFF121215;
	private static final int SURFACE_2 = 0xFF17171B;
	private static final int SURFACE_HOVER = 0xFF1E1E23;
	private static final int CARD_BG = 0xFF16161A;
	private static final int CARD_BG_HOVER = 0xFF1C1C21;
	private static final int CARD_BG_SELECTED = 0xFF1E1915;
	private static final int BORDER = 0xFF232329;
	private static final int BORDER_SOFT = 0xFF1B1B20;
	private static final int BORDER_BRIGHT = 0xFF34343D;
	private static final int VIEWPORT_BG = 0xFF08080A;
	private static final int TEXT = 0xFFECECEF;
	private static final int TEXT_DIM = 0xFF9C9CA6;
	private static final int TEXT_FAINT = 0xFF5E5E69;
	private static final int LOGO_TEXT = 0xFFB9B9C3;
	private static final int TEXT_DARK = 0xFF120E0A;
	private static final int DISABLED_BG = 0xFF1A1A1E;
	private static final int DISABLED_TEXT = 0xFF4E4E58;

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
		new Theme("orange", "orange", 0xFFF08A4B, 0xFFFFA766, 0xFFB06A3A, 0xFF6B3F24,
			0xFFF2C14E, 0xFF8FB4C8, 0xFFE5484D),
		new Theme("amber", "amber", 0xFFFFB454, 0xFFFFD08A, 0xFFC9843A, 0xFF7A4E20,
			0xFFFFE08A, 0xFFB8C4C8, 0xFFE5484D),
		new Theme("green", "green", 0xFF7FD88F, 0xFFA8F0B4, 0xFF5AA96C, 0xFF2F6B40,
			0xFFF2C14E, 0xFF8FBFC8, 0xFFE5484D),
		new Theme("mono", "mono", 0xFFD8D2C8, 0xFFF5F0E8, 0xFF9A9388, 0xFF5A554E,
			0xFFE8D9A0, 0xFFA8B4BC, 0xFFE5484D),
	};

	// ---------------------------------------------------------------------
	// Пиксельный логотип (вордмарк "skinsies" в духе opencode)
	// ---------------------------------------------------------------------
	private static final String[] GLYPH_S = {
		".#####.", "##...##", "##.....", "##.....", ".#####.", ".....##", ".....##", "##...##", ".#####.", "......."
	};
	private static final String[] GLYPH_K = {
		"##.....", "##.....", "##.....", "##.....", "##...##", "##..##.", "##.##..", "####...", "####...", "##.##..",
		"##..##.", "##...##"
	};
	private static final String[] GLYPH_I = {
		".##.", ".##.", "....", ".##.", ".##.", ".##.", ".##.", ".##.", ".##.", ".##.", ".##.", ".##."
	};
	private static final String[] GLYPH_N = {
		".#####.", "##...##", "##...##", "##...##", "##...##", "##...##", "##...##", "##...##", "##...##", "......."
	};
	private static final String[] GLYPH_E = {
		".#####.", "##...##", "##...##", "######.", "##.....", "##.....", "##...##", "##...##", ".#####.", "......."
	};
	private static final String LOGO_WORD = "skinsies";
	private static final int LOGO_CELLS_W = 57;
	private static final int LOGO_CELLS_H = 12;

	// ---------------------------------------------------------------------
	// Пиксельные иконки 9x9
	// ---------------------------------------------------------------------
	private static final String[] ICON_SKIN = {
		".##...##.", "###...###", "#########", "##.###.##", "...###...", "...###...", "...###...", "...###...", "........."
	};
	private static final String[] ICON_CAPE = {
		".#######.", ".#######.", ".#######.", ".#######.", ".#######.", ".#######.", "..#####..", "..#####..", "...###..."
	};
	private static final String[] ICON_STAR = {
		"....#....", "....#....", "...###...", "..#####..", "#########", "..#####..", "...###...", "....#....", "....#...."
	};
	private static final String[] ICON_REFRESH = {
		"..####.#.", ".#....###", "#......##", "#........", "#........", "#........", "#.......#", ".#.....#.", "..#####.."
	};

	// ---------------------------------------------------------------------
	// Геометрия / анимации
	// ---------------------------------------------------------------------
	private static final int CARD_GAP = 8;
	private static final float DEFAULT_PITCH = -5f;
	private static final float SKIN_YAW = 30f;
	private static final float CAPE_YAW = 210f;
	private static final float ZOOM_MIN = 0.7f;
	private static final float ZOOM_MAX = 2.0f;

	private static final int SIDE_SKINS = 0;
	private static final int SIDE_CAPES = 1;
	private static final int SIDE_FAVORITES = 2;
	private static final int SIDE_REFRESH = 3;
	private static final int SIDE_THEME = 4;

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
	private int scrollTarget;
	private boolean draggingPreview;
	private boolean draggingScrollbar;
	private boolean searchFocused;
	private boolean swallowSlash;
	private double scrollGrab;
	private int scrollMax;
	private int cols = 1;
	private int cardSize = 64;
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

	// Анимации интерфейса
	private float frameDt = 0.016f;
	private float themeHoverT;
	private float closeHoverT;
	private float searchHoverT;
	private float applyHoverT;
	private float resetHoverT;
	private float favHoverT;
	private float modelHoverT;
	private float resetViewHoverT;
	private float zoomInHoverT;
	private float zoomOutHoverT;
	private float scrollbarHoverT;
	private float cardHoverT;
	private float selectGlow;
	private float refreshFlash;
	private boolean scrollbarHover;
	private final float[] navHoverT = new float[5];
	private float navIndicatorY;
	private boolean navIndicatorInit;

	private PlayerEntityModel wideModel;
	private PlayerEntityModel slimModel;
	private PlayerCapeModel capeModel;

	// Сглаженные маски скруглений (SDF-текстуры, по одной на радиус)
	private final Map<Integer, Identifier> roundMasks = new HashMap<>();
	private static int maskGeneration;

	// ---------------------------------------------------------------------
	// Раскладка
	// ---------------------------------------------------------------------
	private int sidebarW;
	private int mainX;
	private int mainW;
	private int headerH;
	private int headerDividerY;
	private int logoScale;
	private int logoX;
	private int logoY;
	private int logoW;
	private int logoH;
	private int contentTop;
	private int contentBottom;
	private int paneY;
	private int paneH;
	private int centerX;
	private int centerW;
	private int toolbarY;
	private int toolbarH;
	private int searchX;
	private int searchY;
	private int searchW;
	private int searchH;
	private int listX;
	private int listY;
	private int listW;
	private int listH;
	private int gridX;
	private int gridY;
	private int gridW;
	private int gridH;
	private int scrollbarX;
	private int scrollbarY;
	private int scrollbarH;
	private int previewX;
	private int previewY;
	private int previewW;
	private int previewH;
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
	private int footerY;
	private int footerH;
	private Rect closeRect;
	private Rect favoriteRect;
	private Rect modelBadgeRect;
	private Rect hdBadgeRect;
	private Rect resetViewRect;
	private Rect zoomInRect;
	private Rect zoomOutRect;
	private Rect searchRect;
	private Rect themeRect;

	// Сайдбар
	private int sideItemH = 26;
	private int sideItemGap = 3;
	private int sideNavY = 50;
	private int sideLabelBrowseY = -1;
	private int sideLabelSystemY = -1;
	private int sideBottomY = -1;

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
		navIndicatorInit = false;
		selectGlow = 0f;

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
		int padX = width < 700 ? 10 : 14;
		int padY = height < 360 ? 8 : 12;

		sidebarW = MathHelper.clamp(width / 7, 106, 148);
		mainX = sidebarW;
		mainW = Math.max(100, width - mainX);

		logoScale = mainW >= 430 && height >= 300 ? 4 : (mainW >= 240 ? 3 : 2);
		logoW = LOGO_CELLS_W * logoScale;
		logoH = LOGO_CELLS_H * logoScale;
		headerH = Math.max(40, logoH + 14);
		headerDividerY = headerH;
		logoX = mainX + padX + 2;
		logoY = (headerH - logoH) / 2;

		int ctrl = 22;
		closeRect = new Rect(width - padX - ctrl, (headerH - ctrl) / 2, ctrl, ctrl);
		String themeLabel = currentTheme().label();
		int themeW = textRenderer.getWidth(themeLabel) + 27;
		themeRect = new Rect(closeRect.x() - 8 - themeW, (headerH - 20) / 2, themeW, 20);

		footerH = 24;
		footerY = height - footerH;
		contentTop = headerDividerY + 1;
		contentBottom = footerY;

		int top = contentTop + padY;
		int bottom = contentBottom - padY;
		paneY = top;
		paneH = Math.max(70, bottom - top);

		previewW = MathHelper.clamp(Math.round(mainW * 0.27f), 170, 238);
		if (mainW < 520) {
			previewW = MathHelper.clamp(mainW / 3, 132, 170);
		}
		previewW = Math.min(previewW, Math.max(120, mainW - 150));
		previewX = width - padX - previewW;
		previewY = paneY;
		previewH = paneH;

		centerX = mainX + padX;
		centerW = Math.max(90, previewX - 10 - centerX);

		toolbarY = paneY;
		toolbarH = 26;
		searchH = toolbarH;
		searchY = toolbarY;
		searchX = centerX;
		searchW = centerW >= 260 ? Math.min(centerW - 84, 460) : centerW;
		searchRect = new Rect(searchX, searchY, searchW, searchH);

		listX = centerX;
		listY = toolbarY + toolbarH + 8;
		listW = centerW;
		listH = Math.max(44, paneY + paneH - listY);

		int listPad = 8;
		gridX = listX + listPad;
		gridY = listY + listPad;
		gridW = Math.max(20, listW - listPad * 2 - 10);
		gridH = Math.max(20, listH - listPad * 2);
		scrollbarX = listX + listW - 10;
		scrollbarY = gridY;
		scrollbarH = gridH;

		cols = Math.max(1, Math.round((gridW + CARD_GAP) / 84f));
		cardSize = Math.max(28, (gridW - (cols - 1) * CARD_GAP) / cols);

		// Панель превью
		int pp = 8;
		int innerPX = previewX + pp;
		int innerPW = Math.max(30, previewW - pp * 2);
		btnH = 26;
		btnY = previewY + previewH - pp - btnH;
		resetW = Math.max(36, (innerPW - 6) * 38 / 100);
		resetX = innerPX;
		applyX = resetX + resetW + 6;
		applyW = Math.max(30, innerPW - resetW - 6);
		infoMetaY = btnY - 12;
		infoNameY = infoMetaY - 12;
		viewportX = innerPX;
		viewportY = previewY + pp;
		viewportW = innerPW;
		int vSpace = infoNameY - 6 - viewportY;
		if (vSpace < 46) {
			infoNameY = -1;
			infoMetaY = -1;
			viewportH = Math.max(30, btnY - 8 - viewportY);
		} else {
			viewportH = vSpace;
		}
		favoriteRect = new Rect(innerPX + innerPW - 14, Math.max(viewportY, infoNameY >= 0 ? infoNameY - 3 : 0), 14, 14);

		int bs = 16;
		zoomInRect = new Rect(viewportX + viewportW - 6 - bs, viewportY + viewportH - 6 - bs, bs, bs);
		zoomOutRect = new Rect(zoomInRect.x() - 4 - bs, zoomInRect.y(), bs, bs);
		resetViewRect = new Rect(zoomOutRect.x() - 4 - bs, zoomInRect.y(), bs, bs);
		modelBadgeRect = new Rect(viewportX + 6, viewportY + 6, 36, 14);
		hdBadgeRect = new Rect(viewportX + viewportW - 6 - 22, viewportY + 6, 22, 14);

		layoutSidebar();
		updateScrollBounds();
	}

	private void layoutSidebar() {
		sideItems.clear();
		boolean compact = height < 330;
		sideItemH = compact ? 22 : 26;
		sideItemGap = compact ? 2 : 3;
		sideNavY = compact ? 38 : 50;
		sideLabelBrowseY = compact ? -1 : sideNavY;

		int sx = 8;
		int sw = sidebarW - 16;
		int y = sideNavY + (compact ? 0 : 16);
		for (int kind = SIDE_SKINS; kind <= SIDE_FAVORITES; kind++) {
			sideItems.add(new SideItem(sx, y, sw, sideItemH, kind));
			y += sideItemH + sideItemGap;
		}
		if (compact) {
			sideLabelSystemY = -1;
			y += 6;
		} else {
			sideLabelSystemY = y + 8;
			y += 16 + 10;
		}
		for (int kind = SIDE_REFRESH; kind <= SIDE_THEME; kind++) {
			sideItems.add(new SideItem(sx, y, sw, sideItemH, kind));
			y += sideItemH + sideItemGap;
		}
		sideBottomY = height - 56;
		if (sideBottomY < y + 8) {
			sideBottomY = -1;
		}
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
			scrollTarget = 0;
			scrollSmooth = 0f;
		}
		updateScrollBounds();
	}

	private void updateScrollBounds() {
		int rows = Math.max(1, (filtered.size() + cols - 1) / cols);
		int contentHeight = rows * cardSize + (rows - 1) * CARD_GAP;
		scrollMax = Math.max(0, contentHeight - gridH);
		scrollTarget = MathHelper.clamp(scrollTarget, 0, scrollMax);
		scrollSmooth = MathHelper.clamp(scrollSmooth, 0f, scrollMax);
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

	private PlayerEntityModel bodyModel() {
		return slim ? slimModel : wideModel;
	}

	// ---------------------------------------------------------------------
	// Кадр
	// ---------------------------------------------------------------------

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		long now = System.currentTimeMillis();
		updateScrollBounds();
		buildCards();
		updateHoveredCard(mouseX, mouseY);
		updateAnimations(now, mouseX, mouseY);

		drawBackdrop(context);
		drawHeader(context, mouseX, mouseY, now);
		drawSidebar(context, mouseX, mouseY, now);
		drawCenter(context, mouseX, mouseY, now);
		drawPreviewPanel(context, mouseX, mouseY);
		drawFooter(context, now);
	}

	private void updateHoveredCard(int mouseX, int mouseY) {
		hoveredCard = null;
		if (mouseX >= gridX && mouseX < gridX + gridW && mouseY >= gridY && mouseY < gridY + gridH) {
			for (Card card : cards) {
				if (mouseX >= card.x && mouseX < card.x + cardSize && mouseY >= card.y && mouseY < card.y + cardSize) {
					hoveredCard = card;
					return;
				}
			}
		}
	}

	private void updateAnimations(long now, int mouseX, int mouseY) {
		float dt = lastFrameMs == 0L ? 0.016f : MathHelper.clamp((now - lastFrameMs) / 1000f, 0.001f, 0.05f);
		lastFrameMs = now;
		frameDt = dt;

		scrollSmooth = approach(scrollSmooth, scrollTarget, 20f, dt);
		if (Math.abs(scrollTarget - scrollSmooth) < 0.35f) {
			scrollSmooth = scrollTarget;
		}

		zoom += (zoomTarget - zoom) * (1f - (float) Math.exp(-16f * dt));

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

		boolean overTheme = themeRect != null && themeRect.contains(mouseX, mouseY);
		boolean overClose = closeRect != null && closeRect.contains(mouseX, mouseY);
		boolean overSearch = searchRect != null && searchRect.contains(mouseX, mouseY);
		boolean overApply = applyX <= mouseX && mouseX < applyX + applyW && btnY <= mouseY && mouseY < btnY + btnH;
		boolean overReset = resetX <= mouseX && mouseX < resetX + resetW && btnY <= mouseY && mouseY < btnY + btnH;
		boolean overFav = infoNameY >= 0 && favoriteRect != null && favoriteRect.contains(mouseX, mouseY);
		boolean overModel = modelBadgeRect != null && modelBadgeRect.contains(mouseX, mouseY);
		boolean overResetView = viewportH >= 40 && resetViewRect != null && resetViewRect.contains(mouseX, mouseY);
		boolean overZoomIn = viewportH >= 40 && zoomInRect != null && zoomInRect.contains(mouseX, mouseY);
		boolean overZoomOut = viewportH >= 40 && zoomOutRect != null && zoomOutRect.contains(mouseX, mouseY);

		themeHoverT = approach(themeHoverT, overTheme ? 1f : 0f, 18f, dt);
		closeHoverT = approach(closeHoverT, overClose ? 1f : 0f, 18f, dt);
		searchHoverT = approach(searchHoverT, overSearch ? 1f : 0f, 18f, dt);
		applyHoverT = approach(applyHoverT, overApply ? 1f : 0f, 20f, dt);
		resetHoverT = approach(resetHoverT, overReset ? 1f : 0f, 20f, dt);
		favHoverT = approach(favHoverT, overFav ? 1f : 0f, 20f, dt);
		modelHoverT = approach(modelHoverT, overModel ? 1f : 0f, 20f, dt);
		resetViewHoverT = approach(resetViewHoverT, overResetView ? 1f : 0f, 20f, dt);
		zoomInHoverT = approach(zoomInHoverT, overZoomIn ? 1f : 0f, 20f, dt);
		zoomOutHoverT = approach(zoomOutHoverT, overZoomOut ? 1f : 0f, 20f, dt);

		scrollbarHover = scrollMax > 0 && mouseX >= scrollbarX - 6 && mouseX < listX + listW
			&& mouseY >= scrollbarY - 4 && mouseY < scrollbarY + scrollbarH + 4;
		scrollbarHoverT = approach(scrollbarHoverT, scrollbarHover || draggingScrollbar ? 1f : 0f, 18f, dt);
		cardHoverT = approach(cardHoverT, hoveredCard != null ? 1f : 0f, 18f, dt);
		selectGlow = approach(selectGlow, selectedFile != null ? 1f : 0f, 7f, dt);
		refreshFlash = Math.max(0f, refreshFlash - dt * 2.2f);

		for (SideItem item : sideItems) {
			boolean hover = item.contains(mouseX, mouseY);
			navHoverT[item.kind] = approach(navHoverT[item.kind], hover ? 1f : 0f, 18f, dt);
		}
		int active = activeSideKind();
		for (SideItem item : sideItems) {
			if (item.kind == active) {
				if (!navIndicatorInit) {
					navIndicatorY = item.y;
					navIndicatorInit = true;
				} else {
					navIndicatorY = approach(navIndicatorY, item.y, 16f, dt);
				}
				break;
			}
		}
	}

	private int activeSideKind() {
		if (favoritesMode) {
			return SIDE_FAVORITES;
		}
		return capeMode ? SIDE_CAPES : SIDE_SKINS;
	}

	private void drawBackdrop(DrawContext context) {
		context.fill(0, 0, width, height, CANVAS);
		context.fillGradient(0, 0, width, Math.max(120, headerH + 80), 0xFF111115, 0x000B0B0D);
		for (int gy = 8; gy < footerY; gy += 18) {
			for (int gx = mainX + 12; gx < width; gx += 18) {
				context.fill(gx, gy, gx + 1, gy + 1, 0xFF16161B);
			}
		}
	}

	// ---------------------------------------------------------------------
	// Шапка с логотипом
	// ---------------------------------------------------------------------

	private void drawHeader(DrawContext context, int mouseX, int mouseY, long now) {
		context.fill(mainX, headerDividerY, width, headerDividerY + 1, BORDER_SOFT);

		drawLogo(context, logoX, logoY, logoScale, LOGO_TEXT);
		float pulse = 0.35f + 0.65f * (0.5f + 0.5f * (float) Math.sin(now / 1000.0 * Math.PI * 2 / 1.3));
		int caretX = logoX + logoW + 2 * logoScale;
		context.fill(caretX, logoY + 4 * logoScale, caretX + 2 * logoScale, logoY + 12 * logoScale, alpha(ACCENT, pulse));

		String clock = timeShort();
		int clockW = textRenderer.getWidth(clock);
		int clockX = themeRect.x() - 12 - clockW;
		int tagX = caretX + 2 * logoScale + 14;
		boolean showClock = clockX > tagX + 130;
		int tagLimit = (showClock ? clockX : themeRect.x()) - 12;
		if (tagX + 50 < tagLimit) {
			String sub = Text.translatable("skinsies.menu.subtitle").getString();
			int linesY = headerH / 2;
			if (tagX + textRenderer.getWidth(sub) <= tagLimit) {
				drawText(context, sub, tagX, linesY - 10, TEXT_DIM);
				drawText(context, "fabric 1.21.11  \u00b7  minecraft", tagX, linesY + 2, TEXT_FAINT);
			} else {
				drawText(context, textRenderer.trimToWidth(sub, tagLimit - tagX), tagX, linesY - 4, TEXT_FAINT);
			}
		}
		if (showClock) {
			drawText(context, clock, clockX, (headerH - 8) / 2, TEXT_FAINT);
		}

		// Переключатель темы
		roundedPanel(context, themeRect.x(), themeRect.y(), themeRect.w(), themeRect.h(), 6,
			mix(SURFACE, SURFACE_HOVER, themeHoverT), mix(BORDER, alpha(ACCENT, 0.75f), themeHoverT));
		fillRounded(context, themeRect.x() + 7, themeRect.y() + (themeRect.h() - 6) / 2, 6, 6, 3, ACCENT);
		String themeLabel = currentTheme().label();
		drawText(context, themeLabel, themeRect.x() + 17, themeRect.y() + 6, mix(TEXT_DIM, TEXT, themeHoverT));

		// Закрыть
		int closeBg = mix(SURFACE, 0xFF2A1618, closeHoverT);
		int closeBorder = mix(BORDER_SOFT, (RED & 0x00FFFFFF) | 0x99000000, closeHoverT);
		roundedPanel(context, closeRect.x(), closeRect.y(), closeRect.w(), closeRect.h(), 6, closeBg, closeBorder);
		drawX(context, closeRect.x() + 8, closeRect.y() + 8, 6, mix(TEXT_DIM, RED, closeHoverT));

		if (themeRect.contains(mouseX, mouseY)) {
			context.drawTooltip(textRenderer, Text.translatable("skinsies.tooltip.theme"), mouseX, mouseY);
		}
	}

	private void drawLogo(DrawContext context, int x, int y, int scale, int color) {
		int cx = x;
		for (int i = 0; i < LOGO_WORD.length(); i++) {
			String[] rows = glyph(LOGO_WORD.charAt(i));
			if (rows == null) {
				continue;
			}
			for (int r = 0; r < rows.length; r++) {
				String row = rows[r];
				for (int q = 0; q < row.length(); q++) {
					if (row.charAt(q) == '#') {
						context.fill(cx + q * scale, y + r * scale, cx + (q + 1) * scale, y + (r + 1) * scale, color);
					}
				}
			}
			cx += rows[0].length() * scale + scale;
		}
	}

	private static String[] glyph(char c) {
		return switch (c) {
			case 's' -> GLYPH_S;
			case 'k' -> GLYPH_K;
			case 'i' -> GLYPH_I;
			case 'n' -> GLYPH_N;
			case 'e' -> GLYPH_E;
			default -> null;
		};
	}

	// ---------------------------------------------------------------------
	// Сайдбар
	// ---------------------------------------------------------------------

	private void drawSidebar(DrawContext context, int mouseX, int mouseY, long now) {
		context.fill(0, 0, sidebarW, height, SIDEBAR_BG);
		context.fill(sidebarW - 1, 0, sidebarW, height, BORDER_SOFT);

		// Мини-вордмарк в шапке сайдбара
		drawLogo(context, 12, 10, 1, 0xFFA6A6B0);
		context.fill(12, 31, sidebarW - 12, 32, BORDER_SOFT);

		if (sideLabelBrowseY >= 0) {
			drawSpaced(context, Text.translatable("skinsies.section.browse").getString(), 14, sideLabelBrowseY, TEXT_FAINT, 1);
		}
		if (sideLabelSystemY >= 0) {
			drawSpaced(context, Text.translatable("skinsies.section.system").getString(), 14, sideLabelSystemY, TEXT_FAINT, 1);
		}

		int active = activeSideKind();
		for (SideItem item : sideItems) {
			if (item.kind == active) {
				int py = Math.round(navIndicatorY);
				fillRounded(context, item.x(), py, item.w(), item.h(), 6, alpha(ACCENT, 0.12f));
				fillRounded(context, item.x() + 1, py + (item.h() - 14) / 2, 2, 14, 1, ACCENT);
				break;
			}
		}

		for (SideItem item : sideItems) {
			boolean isActive = item.kind == active;
			float hover = navHoverT[item.kind];
			if (!isActive && hover > 0.01f) {
				fillRounded(context, item.x(), item.y(), item.w(), item.h(), 6, alpha(SURFACE_HOVER, hover * 0.85f));
			}
			if (item.kind == SIDE_REFRESH && refreshFlash > 0f) {
				fillRounded(context, item.x(), item.y(), item.w(), item.h(), 6, alpha(ACCENT, refreshFlash * 0.2f));
			}

			int iconCol = isActive ? ACCENT : mix(TEXT_FAINT, TEXT_DIM, hover);
			int labelCol = isActive ? ACCENT_BRIGHT : mix(TEXT_DIM, TEXT, hover);
			int iconX = item.x() + 9;
			int iconY = item.y() + (item.h() - 9) / 2;
			int labelX = item.x() + 24;
			int labelY = item.y() + (item.h() - 8) / 2;
			String label = switch (item.kind) {
				case SIDE_SKINS -> Text.translatable("skinsies.tab.skins").getString();
				case SIDE_CAPES -> Text.translatable("skinsies.tab.capes").getString();
				case SIDE_FAVORITES -> Text.translatable("skinsies.tab.favorites").getString();
				case SIDE_REFRESH -> Text.translatable("skinsies.sidebar.refresh").getString();
				default -> Text.translatable("skinsies.sidebar.theme").getString();
			};
			int rightEdge = item.x() + item.w();
			int textColorRight = isActive ? ACCENT : mix(TEXT_FAINT, TEXT_DIM, hover);

			switch (item.kind) {
				case SIDE_SKINS -> {
					drawMask(context, ICON_SKIN, iconX, iconY, iconCol);
					drawSideLabel(context, label, labelX, labelY, rightEdge - 26, labelCol);
					drawSideCount(context, skinCountAll, rightEdge - 8, labelY, textColorRight);
				}
				case SIDE_CAPES -> {
					drawMask(context, ICON_CAPE, iconX, iconY, iconCol);
					drawSideLabel(context, label, labelX, labelY, rightEdge - 26, labelCol);
					drawSideCount(context, capeCountAll, rightEdge - 8, labelY, textColorRight);
				}
				case SIDE_FAVORITES -> {
					drawMask(context, ICON_STAR, iconX, iconY, iconCol);
					drawSideLabel(context, label, labelX, labelY, rightEdge - 26, labelCol);
					drawSideCount(context, favoriteCount(capeMode), rightEdge - 8, labelY, textColorRight);
				}
				case SIDE_REFRESH -> {
					drawMask(context, ICON_REFRESH, iconX, iconY, iconCol);
					drawSideLabel(context, label, labelX, labelY, rightEdge - 24, labelCol);
					drawKeycapRight(context, rightEdge - 8, item.y() + (item.h() - 12) / 2, "R", mix(TEXT_FAINT, TEXT_DIM, hover));
				}
				default -> {
					fillRounded(context, iconX, iconY + 1, 8, 8, 2, isActive ? ACCENT_BRIGHT : mix(ACCENT, ACCENT_BRIGHT, hover));
					drawSideLabel(context, label, labelX, labelY, rightEdge - 24, labelCol);
					drawKeycapRight(context, rightEdge - 8, item.y() + (item.h() - 12) / 2, "T", mix(TEXT_FAINT, TEXT_DIM, hover));
				}
			}
		}

		if (sideBottomY >= 0) {
			context.fill(12, sideBottomY, sidebarW - 12, sideBottomY + 1, BORDER_SOFT);
			float dotPulse = 0.55f + 0.45f * (0.5f + 0.5f * (float) Math.sin(now / 1000.0 * Math.PI * 2 / 2.2));
			fillRounded(context, 14, sideBottomY + 11, 5, 5, 2, alpha(ACCENT, dotPulse));
			drawSpaced(context, Text.translatable("skinsies.status.online").getString(), 24, sideBottomY + 9, TEXT_DIM, 1);
			String version = Text.translatable("skinsies.menu.version").getString();
			drawText(context, version, 14, sideBottomY + 24, TEXT_FAINT);
			drawKeycapRight(context, sidebarW - 12, sideBottomY + 22, "F7", TEXT_FAINT);
		}
	}

	private void drawSideLabel(DrawContext context, String label, int x, int y, int maxRight, int color) {
		int maxW = maxRight - x;
		if (maxW <= 4) {
			return;
		}
		drawText(context, textRenderer.trimToWidth(label, maxW), x, y, color);
	}

	private void drawSideCount(DrawContext context, int count, int right, int y, int color) {
		String c = String.format(Locale.ROOT, "%02d", count);
		drawText(context, c, right - textRenderer.getWidth(c), y, color);
	}

	private void drawKeycapRight(DrawContext context, int right, int y, String label, int textColor) {
		int w = textRenderer.getWidth(label) + 6;
		int x = right - w;
		roundedPanel(context, x, y, w, 12, 3, SURFACE_2, BORDER_SOFT);
		drawText(context, label, x + 3, y + 2, textColor);
	}

	// ---------------------------------------------------------------------
	// Центр: поиск, тулбар и сетка файлов
	// ---------------------------------------------------------------------

	private void drawCenter(DrawContext context, int mouseX, int mouseY, long now) {
		drawSearch(context, now);

		int infoRight = centerX + centerW;
		int infoX = searchX + searchW + 10;
		if (infoRight - infoX >= 44) {
			String info;
			int col;
			if (hoveredCard != null) {
				info = displayName(hoveredCard.file);
				col = ACCENT_DIM;
			} else {
				info = Text.translatable("skinsies.files.count",
					String.format(Locale.ROOT, "%02d", filtered.size())).getString();
				col = TEXT_FAINT;
			}
			info = textRenderer.trimToWidth(info, infoRight - infoX - 2);
			drawText(context, info, infoRight - textRenderer.getWidth(info), (toolbarY + toolbarH - 8) / 2, col);
		}

		// Панель списка
		roundedPanel(context, listX, listY, listW, listH, 8, SURFACE, BORDER);

		if (filtered.isEmpty()) {
			int cx = gridX + gridW / 2;
			int cy = gridY + gridH / 2;
			if (files.isEmpty()) {
				drawCentered(context, Text.translatable("skinsies.empty"), cx, cy - 10, TEXT_DIM);
				drawCentered(context, Text.translatable("skinsies.empty.path"), cx, cy + 4, TEXT_FAINT);
			} else if (favoritesMode && searchQuery.isEmpty()) {
				drawCentered(context, Text.translatable("skinsies.empty.favorites"), cx, cy - 10, TEXT_DIM);
				drawCentered(context, Text.translatable("skinsies.empty.favorites.hint"), cx, cy + 4, TEXT_FAINT);
			} else {
				drawCentered(context, Text.translatable("skinsies.empty.search"), cx, cy - 4, TEXT_DIM);
			}
		} else {
			context.enableScissor(gridX, gridY, gridX + gridW, gridY + gridH);
			for (Card card : cards) {
				drawCard(context, card);
			}
			context.disableScissor();

			if (scrollMax > 0) {
				if (scrollSmooth > 0.5f) {
					context.fillGradient(gridX, gridY, gridX + gridW, gridY + 14,
						alpha(SURFACE, 0.96f), alpha(SURFACE, 0f));
				}
				if (scrollSmooth < scrollMax - 0.5f) {
					context.fillGradient(gridX, gridY + gridH - 14, gridX + gridW, gridY + gridH,
						alpha(SURFACE, 0f), alpha(SURFACE, 0.96f));
				}
			}
		}

		drawScrollbar(context);
	}

	private void drawSearch(DrawContext context, long now) {
		int border = searchFocused ? ACCENT : mix(BORDER, BORDER_BRIGHT, searchHoverT);
		int bg = mix(SURFACE, SURFACE_2, Math.max(searchHoverT * 0.7f, searchFocused ? 1f : 0f));
		roundedPanel(context, searchX, searchY, searchW, searchH, 6, bg, border);

		int kx = searchX + 6;
		int ky = searchY + (searchH - 14) / 2;
		roundedPanel(context, kx, ky, 14, 14, 4, SURFACE_2,
			searchFocused ? alpha(ACCENT, 0.55f) : BORDER_SOFT);
		String slash = "/";
		drawText(context, slash, kx + (14 - textRenderer.getWidth(slash)) / 2, ky + 3, searchFocused ? ACCENT : TEXT_FAINT);

		int textX = kx + 14 + 8;
		int availW = searchX + searchW - textX - 6;
		boolean empty = searchQuery.isEmpty();
		String placeholder = Text.translatable("skinsies.search").getString();
		String shown = empty ? placeholder : textRenderer.trimToWidth(searchQuery, Math.max(10, availW));
		drawText(context, shown, textX, searchY + (searchH - 8) / 2, empty ? TEXT_FAINT : TEXT);

		if (searchFocused && (now / 530L) % 2L == 0L) {
			int caretX = textX + (empty ? 0 : textRenderer.getWidth(shown)) + 1;
			caretX = Math.min(caretX, searchX + searchW - 5);
			context.fill(caretX, searchY + 8, caretX + 1, searchY + 18, ACCENT);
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
		int x = card.x;
		int y = card.y;
		int s = cardSize;

		if (selected) {
			fillRounded(context, x - 1, y - 1, s + 2, s + 2, 9, alpha(ACCENT, 0.10f + 0.14f * selectGlow));
		}
		float hov = hover ? cardHoverT : 0f;
		int bg = selected ? CARD_BG_SELECTED : mix(CARD_BG, CARD_BG_HOVER, hov);
		int bd = selected ? ACCENT : mix(BORDER_SOFT, BORDER_BRIGHT, hov);
		roundedPanel(context, x, y, s, s, 8, bg, bd);

		int inset = s >= 52 ? 7 : 5;
		int thumb = s - inset * 2;
		if (thumb >= 12 && bodyModel() != null) {
			CustomSkinManager.PreviewTexture preview = previewOf(card.file, capeMode);
			if (preview != null) {
				float scale = 0.97f * thumb / 2.125f;
				int x1 = x + inset;
				int y1 = y + inset;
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

		if (s >= 40 && manager().isFavorite(capeMode, card.file)) {
			drawMask(context, ICON_STAR, x + s - 13, y + 4, AMBER);
		}
		if (applied) {
			fillRounded(context, x + s - 11, y + s - 11, 5, 5, 2, ACCENT);
		}
		if (s >= 44) {
			String index = String.format(Locale.ROOT, "%02d", card.index + 1);
			drawText(context, index, x + 6, y + s - 12, selected ? ACCENT_DIM : TEXT_FAINT);
		}
	}

	private void drawScrollbar(DrawContext context) {
		if (scrollMax <= 0) {
			return;
		}
		fillRounded(context, scrollbarX, scrollbarY, 4, scrollbarH, 2, 0xFF1A1A1F);
		int thumbH = scrollThumbHeight();
		int thumbY = scrollThumbY(thumbH);
		int col = mix(ACCENT_DIM, ACCENT, Math.max(scrollbarHoverT, draggingScrollbar ? 1f : 0f));
		fillRounded(context, scrollbarX, thumbY, 4, thumbH, 2, col);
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
		return MathHelper.clamp(gridH * gridH / content, 22, gridH);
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
		roundedPanel(context, previewX, previewY, previewW, previewH, 8, SURFACE, BORDER);

		// Вьюпорт
		roundedPanel(context, viewportX, viewportY, viewportW, viewportH, 6, VIEWPORT_BG, BORDER_SOFT);
		context.enableScissor(viewportX + 2, viewportY + 2, viewportX + viewportW - 2, viewportY + viewportH - 2);
		context.fillGradient(viewportX + 2, viewportY + 2, viewportX + viewportW - 2, viewportY + viewportH - 2,
			0x301E1E28, 0x00000000);
		for (int gy = viewportY + 8; gy < viewportY + viewportH - 2; gy += 12) {
			for (int gx = viewportX + 8; gx < viewportX + viewportW - 2; gx += 12) {
				context.fill(gx, gy, gx + 1, gy + 1, 0x14FFFFFF);
			}
		}
		renderBigPreview(context);
		context.disableScissor();

		drawText(context, String.format(Locale.ROOT, "x%.2f", zoom),
			viewportX + 6, viewportY + viewportH - 12, TEXT_FAINT);

		CustomSkinManager.PreviewTexture selected = selectedPreview();
		if (selected != null) {
			boolean hd = selected.width() > 64 || selected.height() > 64;
			int bx = hdBadgeRect.x();
			int by = hdBadgeRect.y();
			roundedPanel(context, bx, by, hdBadgeRect.w(), hdBadgeRect.h(), 4,
				hd ? mix(SURFACE_2, ACCENT, 0.22f) : alpha(SURFACE_2, 0.85f),
				hd ? alpha(ACCENT, 0.65f) : BORDER_SOFT);
			String badge = hd ? "HD" : "SD";
			drawText(context, badge, bx + (hdBadgeRect.w() - textRenderer.getWidth(badge)) / 2, by + 3,
				hd ? ACCENT_BRIGHT : TEXT_FAINT);
		}

		// Бейдж модели
		roundedPanel(context, modelBadgeRect.x(), modelBadgeRect.y(), modelBadgeRect.w(), modelBadgeRect.h(), 4,
			alpha(mix(SURFACE_2, SURFACE_HOVER, modelHoverT), 0.9f),
			mix(BORDER_SOFT, ACCENT, modelHoverT));
		String modelText = Text.translatable(slim ? "skinsies.model.short.slim" : "skinsies.model.short.wide").getString();
		drawText(context, modelText, modelBadgeRect.x() + (modelBadgeRect.w() - textRenderer.getWidth(modelText)) / 2,
			modelBadgeRect.y() + 3, mix(TEXT_DIM, ACCENT_BRIGHT, modelHoverT));

		if (viewportH >= 60) {
			drawMiniControl(context, resetViewRect, "R", resetViewHoverT);
			drawMiniControl(context, zoomOutRect, "-", zoomOutHoverT);
			drawMiniControl(context, zoomInRect, "+", zoomInHoverT);
		}
		if (modelBadgeRect.contains(mouseX, mouseY)) {
			context.drawTooltip(textRenderer, Text.translatable("skinsies.tooltip.model"), mouseX, mouseY);
		} else if (viewportH >= 60 && resetViewRect.contains(mouseX, mouseY)) {
			context.drawTooltip(textRenderer, Text.translatable("skinsies.tooltip.resetview"), mouseX, mouseY);
		} else if (viewportH >= 60 && zoomInRect.contains(mouseX, mouseY)) {
			context.drawTooltip(textRenderer, Text.translatable("skinsies.tooltip.zoomin"), mouseX, mouseY);
		} else if (viewportH >= 60 && zoomOutRect.contains(mouseX, mouseY)) {
			context.drawTooltip(textRenderer, Text.translatable("skinsies.tooltip.zoomout"), mouseX, mouseY);
		}

		boolean hasSelection = selectedFile != null && !selectedFile.isEmpty();

		if (infoNameY >= 0) {
			boolean favorite = hasSelection && manager().isFavorite(capeMode, selectedFile);
			boolean starHover = hasSelection && favoriteRect.contains(mouseX, mouseY);
			if (hasSelection) {
				if (favHoverT > 0.01f) {
					fillRounded(context, favoriteRect.x(), favoriteRect.y(), 14, 14, 4, alpha(SURFACE_HOVER, favHoverT));
				}
				int starColor = favorite ? AMBER : mix(TEXT_FAINT, AMBER, favHoverT);
				drawMask(context, ICON_STAR, favoriteRect.x() + 3, favoriteRect.y() + 3, starColor);
				if (favHoverT > 0.02f) {
					context.drawTooltip(textRenderer,
						Text.translatable(favorite ? "skinsies.tooltip.unfavorite" : "skinsies.tooltip.favorite"),
						mouseX, mouseY);
				}
			}

			int nameW = Math.max(16, viewportW - (hasSelection ? 18 : 0));
			fillRounded(context, viewportX, infoNameY + 2, 4, 4, 2, hasSelection ? ACCENT : TEXT_FAINT);
			String name = hasSelection
				? textRenderer.trimToWidth(displayName(selectedFile), nameW - 8)
				: textRenderer.trimToWidth(Text.translatable("skinsies.current.none").getString(), nameW - 8);
			drawText(context, name, viewportX + 8, infoNameY, hasSelection ? TEXT : TEXT_DIM);

			String meta;
			if (selected != null) {
				String kind = Text.translatable(capeMode ? "skinsies.preview.cape" : "skinsies.preview.skin").getString();
				meta = selected.width() + "x" + selected.height() + " px  \u00b7  " + kind
					+ "  \u00b7  " + (selected.width() > 64 || selected.height() > 64 ? "HD" : "SD");
				if (equalsFile(selectedFile, appliedFile())) {
					meta += "  \u00b7  " + Text.translatable("skinsies.preview.applied").getString();
				}
			} else {
				meta = "\u2014";
			}
			meta = textRenderer.trimToWidth(meta, viewportW);
			drawText(context, meta, viewportX, infoMetaY,
				equalsFile(selectedFile, appliedFile()) && selected != null ? ACCENT_DIM : TEXT_FAINT);
		}

		boolean resetEnabled = selectedFile != null || appliedFile() != null;
		drawButton(context, resetX, btnY, resetW, btnH, Text.translatable("skinsies.button.reset"),
			false, resetEnabled, resetHoverT);
		drawButton(context, applyX, btnY, applyW, btnH, Text.translatable("skinsies.button.apply"),
			true, selectedFile != null, applyHoverT);
	}

	private void drawMiniControl(DrawContext context, Rect r, String label, float hover) {
		roundedPanel(context, r.x(), r.y(), r.w(), r.h(), 4,
			alpha(mix(SURFACE_2, SURFACE_HOVER, hover), 0.92f), mix(BORDER_SOFT, ACCENT, hover));
		drawText(context, label, r.x() + (r.w() - textRenderer.getWidth(label)) / 2, r.y() + 4,
			mix(TEXT_DIM, ACCENT_BRIGHT, hover));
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
	// Нижняя строка статуса
	// ---------------------------------------------------------------------

	private void drawFooter(DrawContext context, long now) {
		context.fill(mainX, footerY, width, height, FOOTER_BG);
		context.fill(mainX, footerY, width, footerY + 1, BORDER_SOFT);
		int textY = footerY + (footerH - 8) / 2;
		int x = mainX + 12;
		drawText(context, ">", x, textY, ACCENT);
		x += 9;

		String online = Text.translatable("skinsies.status.online").getString();
		long up = Math.max(0L, (now - sessionStart) / 1000L);
		String upText = String.format(Locale.ROOT, "T+%02d:%02d", (up / 60L) % 100L, up % 60L);
		int rx = width - 12;
		int upW = textRenderer.getWidth(upText);
		drawText(context, upText, rx - upW, textY, TEXT_FAINT);
		int onlineW = textRenderer.getWidth(online);
		int onlineX = rx - upW - 14 - onlineW;
		float dotPulse = 0.55f + 0.45f * (0.5f + 0.5f * (float) Math.sin(now / 1000.0 * Math.PI * 2 / 2.2));
		fillRounded(context, onlineX - 8, textY + 2, 4, 4, 2, alpha(ACCENT, dotPulse));
		drawText(context, online, onlineX, textY, TEXT_FAINT);

		int rightLimit = onlineX - 16;
		if (!log.isEmpty() && rightLimit - x > 30) {
			LogEntry entry = log.get(log.size() - 1);
			drawText(context, entry.tag(), x, textY, entry.tagColor());
			x += textRenderer.getWidth(entry.tag()) + 7;
			int chars = (int) Math.min(entry.text().length(), Math.max(0L, now - entry.createdAt()) / 12L);
			String msg = entry.text().substring(0, chars);
			msg = textRenderer.trimToWidth(msg, Math.max(10, rightLimit - x));
			drawText(context, msg, x, textY, TEXT_DIM);
			int cx = x + textRenderer.getWidth(msg) + 2;
			if (cx + 4 < rightLimit && (now / 500L) % 2L == 0L) {
				context.fill(cx, textY, cx + 4, textY + 8, ACCENT);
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
			} else if (item.kind == SIDE_THEME) {
				cycleTheme();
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
		if (viewportH >= 60 && resetViewRect.contains(mouseX, mouseY)) {
			xRotation = DEFAULT_PITCH;
			yRotation = capeMode ? CAPE_YAW : SKIN_YAW;
			yawVelocity = 0f;
			zoomTarget = 1f;
			lastInteractionMs = now;
			clickSound();
			return true;
		}
		if (viewportH >= 60 && zoomInRect.contains(mouseX, mouseY)) {
			zoomTarget = MathHelper.clamp(zoomTarget + 0.15f, ZOOM_MIN, ZOOM_MAX);
			lastInteractionMs = now;
			clickSound();
			return true;
		}
		if (viewportH >= 60 && zoomOutRect.contains(mouseX, mouseY)) {
			zoomTarget = MathHelper.clamp(zoomTarget - 0.15f, ZOOM_MIN, ZOOM_MAX);
			lastInteractionMs = now;
			clickSound();
			return true;
		}
		if (infoNameY >= 0 && selectedFile != null && favoriteRect.contains(mouseX, mouseY)) {
			toggleFavorite();
			return true;
		}

		boolean overGrid = mouseX >= gridX && mouseX < gridX + gridW && mouseY >= gridY && mouseY < gridY + gridH;
		if (overGrid) {
			for (Card card : cards) {
				if (mouseX >= card.x && mouseX < card.x + cardSize && mouseY >= card.y && mouseY < card.y + cardSize) {
					boolean alreadySelected = equalsFile(card.file, selectedFile);
					selectFile(card.file);
					if (doubled && alreadySelected) {
						applySelected();
					}
					return true;
				}
			}
		}

		if (scrollMax > 0 && mouseX >= scrollbarX - 6 && mouseX < listX + listW
			&& mouseY >= scrollbarY - 4 && mouseY < scrollbarY + scrollbarH + 4) {
			beginScrollDrag(mouseY);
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
		if (mouseX >= listX && mouseX < listX + listW && mouseY >= listY && mouseY < listY + listH
			&& scrollMax > 0) {
			int step = Math.max(18, cardSize + CARD_GAP);
			scrollBy(-Math.round((float) verticalAmount * step));
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
	}

	private void scrollBy(int delta) {
		scrollTarget = MathHelper.clamp(scrollTarget + delta, 0, scrollMax);
	}

	private void beginScrollDrag(double mouseY) {
		int thumbH = scrollThumbHeight();
		int thumbY = scrollThumbY(thumbH);
		if (mouseY >= thumbY && mouseY < thumbY + thumbH) {
			scrollGrab = mouseY - thumbY;
		} else {
			scrollGrab = thumbH / 2.0;
		}
		draggingScrollbar = true;
		updateScrollFromMouse(mouseY);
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
			if (key == GLFW.GLFW_KEY_PAGE_UP) {
				scrollBy(-Math.max(cardSize, gridH - cardSize));
				return true;
			}
			if (key == GLFW.GLFW_KEY_PAGE_DOWN) {
				scrollBy(Math.max(cardSize, gridH - cardSize));
				return true;
			}
			if (key == GLFW.GLFW_KEY_HOME) {
				scrollTarget = 0;
				return true;
			}
			if (key == GLFW.GLFW_KEY_END) {
				scrollTarget = scrollMax;
				return true;
			}
			if (key == GLFW.GLFW_KEY_R) {
				refresh();
				return true;
			}
			if (key == GLFW.GLFW_KEY_T) {
				cycleTheme();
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
		double ratio = MathHelper.clamp((mouseY - scrollGrab - gridY) / track, 0.0, 1.0);
		scrollTarget = (int) Math.round(ratio * scrollMax);
		scrollSmooth = scrollTarget;
	}

	private void selectFile(String file) {
		long now = System.currentTimeMillis();
		lastInteractionMs = now;
		if (equalsFile(file, selectedFile)) {
			clickSound();
			return;
		}
		selectedFile = file;
		selectGlow = 0.3f;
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
		scrollTarget = 0;
		scrollSmooth = 0f;
		selectGlow = 0.3f;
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
		scrollTarget = 0;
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
		refreshFlash = 1f;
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
		selectFile(filtered.get(next));
		ensureVisible(next);
	}

	private void ensureVisible(int index) {
		int row = index / cols;
		int rowH = cardSize + CARD_GAP;
		int top = row * rowH;
		int bottom = top + cardSize;
		if (top < scrollTarget) {
			scrollTarget = top;
		} else if (bottom > scrollTarget + gridH) {
			scrollTarget = bottom - gridH;
		}
		scrollTarget = MathHelper.clamp(scrollTarget, 0, scrollMax);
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

	private void roundedPanel(DrawContext context, int x, int y, int w, int h, int radius,
							  int background, int borderColor) {
		if (w <= 0 || h <= 0) {
			return;
		}
		int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
		if (borderColor != 0) {
			fillRounded(context, x, y, w, h, r, borderColor);
			if (w > 2 && h > 2) {
				fillRounded(context, x + 1, y + 1, w - 2, h - 2, Math.max(0, r - 1), background);
			}
		} else {
			fillRounded(context, x, y, w, h, r, background);
		}
	}

	/**
	 * Заливка прямоугольника со скруглёнными углами и честным сглаживанием (AA).
	 * Углы рисуются текстурами-масками, сгенерированными по SDF, и тонируются цветом;
	 * прямые участки и центр растягиваются из непрозрачных пикселей маски.
	 */
	private void fillRounded(DrawContext context, int x, int y, int w, int h, int radius, int color) {
		if (w <= 0 || h <= 0 || ((color >>> 24) & 0xFF) == 0) {
			return;
		}
		int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
		if (r == 0 || client == null) {
			context.fill(x, y, x + w, y + h, color);
			return;
		}
		int t = 2 * r + 2;
		Identifier tex = roundMask(r, t);
		if (tex == null) {
			context.fill(x, y, x + w, y + h, color);
			return;
		}
		int midW = w - 2 * r;
		int midH = h - 2 * r;

		// Углы (1:1 тексель -> пиксель)
		drawTex(context, tex, x, y, r, r, 0, 0, r, r, t, color);
		drawTex(context, tex, x + w - r, y, r, r, r + 2, 0, r, r, t, color);
		drawTex(context, tex, x, y + h - r, r, r, 0, r + 2, r, r, t, color);
		drawTex(context, tex, x + w - r, y + h - r, r, r, r + 2, r + 2, r, r, t, color);

		// Прямые кромки: растягиваем 2 непрозрачных текселя (guard + центр)
		if (midW > 0) {
			drawTex(context, tex, x + r, y, midW, r, r, 0, 2, r, t, color);
			drawTex(context, tex, x + r, y + h - r, midW, r, r, r + 2, 2, r, t, color);
		}
		if (midH > 0) {
			drawTex(context, tex, x, y + r, r, midH, 0, r, r, 2, t, color);
			drawTex(context, tex, x + w - r, y + r, r, midH, r + 2, r, r, 2, t, color);
		}
		if (midW > 0 && midH > 0) {
			drawTex(context, tex, x + r, y + r, midW, midH, r, r, 2, 2, t, color);
		}
	}

	private void drawTex(DrawContext context, Identifier tex, int x, int y, int w, int h,
						 int u, int v, int uw, int vh, int texSize, int color) {
		context.drawTexture(RenderPipelines.GUI_TEXTURED, tex, x, y,
			(float) u, (float) v, w, h, uw, vh, texSize, texSize, color);
	}

	/**
	 * Маска скруглённого прямоугольника для радиуса r.
	 * Размер (2r+2)x(2r+2): углы r x r с AA-покрытием по SDF,
	 * между ними — две полностью непрозрачные строки/столбца (guard + центр),
	 * чтобы растяжение кромок при NEAREST-сэмплинге оставалось идеально ровным.
	 */
	private Identifier roundMask(int radius, int size) {
		Identifier cached = roundMasks.get(radius);
		if (cached != null) {
			return cached;
		}
		NativeImage image = new NativeImage(size, size, false);
		float[][] corner = new float[radius][radius];
		for (int cy = 0; cy < radius; cy++) {
			for (int cx = 0; cx < radius; cx++) {
				float dx = radius - (cx + 0.5f);
				float dy = radius - (cy + 0.5f);
				float dist = (float) Math.sqrt(dx * dx + dy * dy);
				corner[cx][cy] = MathHelper.clamp(0.5f + (radius - dist), 0f, 1f);
			}
		}
		for (int py = 0; py < size; py++) {
			for (int px = 0; px < size; px++) {
				float cov = 1f;
				boolean left = px < radius;
				boolean right = px >= radius + 2;
				boolean top = py < radius;
				boolean bottom = py >= radius + 2;
				if (left || right) {
					int cx = left ? px : radius - 1 - (px - (radius + 2));
					if (top || bottom) {
						int cy = top ? py : radius - 1 - (py - (radius + 2));
						cov = corner[cx][cy];
					}
				}
				int alpha = Math.round(cov * 255f);
				image.setColorArgb(px, py, (alpha << 24) | 0x00FFFFFF);
			}
		}
		Identifier id = Identifier.of("skinsies", "ui/round_" + radius + "_" + (maskGeneration++));
		NativeImageBackedTexture texture = new NativeImageBackedTexture(() -> "skinsies rounded mask", image);
		client.getTextureManager().registerTexture(id, texture);
		roundMasks.put(radius, id);
		return id;
	}

	@Override
	public void removed() {
		if (client != null) {
			for (Identifier id : roundMasks.values()) {
				client.getTextureManager().destroyTexture(id);
			}
		}
		roundMasks.clear();
		super.removed();
	}

	private void drawText(DrawContext context, String text, int x, int y, int color) {
		context.drawText(textRenderer, text, x, y, color, false);
	}

	private void drawSpaced(DrawContext context, String text, int x, int y, int color, int spacing) {
		int cx = x;
		for (int i = 0; i < text.length(); i++) {
			String ch = String.valueOf(text.charAt(i));
			context.drawText(textRenderer, ch, cx, y, color, false);
			cx += textRenderer.getWidth(ch) + spacing;
		}
	}

	private void drawCentered(DrawContext context, Text text, int centerX, int y, int color) {
		String value = text.getString();
		drawText(context, value, centerX - textRenderer.getWidth(value) / 2, y, color);
	}

	private void drawButton(DrawContext context, int x, int y, int w, int h, Text label,
							boolean primary, boolean enabled, float hover) {
		int background;
		int borderColor;
		int textColor;
		if (primary) {
			background = enabled ? mix(ACCENT, ACCENT_BRIGHT, hover) : DISABLED_BG;
			borderColor = enabled ? mix(ACCENT, ACCENT_BRIGHT, hover) : BORDER_SOFT;
			textColor = enabled ? TEXT_DARK : DISABLED_TEXT;
		} else {
			background = enabled ? mix(SURFACE_2, SURFACE_HOVER, hover) : DISABLED_BG;
			borderColor = enabled ? mix(BORDER, ACCENT, hover) : BORDER_SOFT;
			textColor = enabled ? mix(TEXT_DIM, ACCENT_BRIGHT, hover) : DISABLED_TEXT;
		}
		roundedPanel(context, x, y, w, h, 6, background, borderColor);
		String shown = textRenderer.trimToWidth(label.getString(), w - 8);
		drawText(context, shown, x + (w - textRenderer.getWidth(shown)) / 2, y + (h - 8) / 2, textColor);
	}

	private static void drawX(DrawContext context, int x, int y, int size, int color) {
		for (int i = 0; i < size; i++) {
			context.fill(x + i, y + i, x + i + 1, y + i + 1, color);
			context.fill(x + size - 1 - i, y + i, x + size - i, y + i + 1, color);
		}
	}

	private static void drawMask(DrawContext context, String[] mask, int x, int y, int color) {
		for (int r = 0; r < mask.length; r++) {
			String row = mask[r];
			for (int c = 0; c < row.length(); c++) {
				if (row.charAt(c) == '#') {
					context.fill(x + c, y + r, x + c + 1, y + r + 1, color);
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

	private static int mix(int a, int b, float t) {
		t = MathHelper.clamp(t, 0f, 1f);
		int aa = (a >>> 24) & 0xFF;
		int ar = (a >>> 16) & 0xFF;
		int ag = (a >>> 8) & 0xFF;
		int ab = a & 0xFF;
		int ba = (b >>> 24) & 0xFF;
		int br = (b >>> 16) & 0xFF;
		int bg = (b >>> 8) & 0xFF;
		int bb = b & 0xFF;
		int na = Math.round(aa + (ba - aa) * t);
		int nr = Math.round(ar + (br - ar) * t);
		int ng = Math.round(ag + (bg - ag) * t);
		int nb = Math.round(ab + (bb - ab) * t);
		return (na << 24) | (nr << 16) | (ng << 8) | nb;
	}

	private static float approach(float current, float target, float speed, float dt) {
		return current + (target - current) * (1f - (float) Math.exp(-speed * dt));
	}

	private static String timeString() {
		LocalTime time = LocalTime.now();
		return String.format(Locale.ROOT, "%02d:%02d:%02d", time.getHour(), time.getMinute(), time.getSecond());
	}

	private static String timeShort() {
		LocalTime time = LocalTime.now();
		return String.format(Locale.ROOT, "%02d:%02d", time.getHour(), time.getMinute());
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
