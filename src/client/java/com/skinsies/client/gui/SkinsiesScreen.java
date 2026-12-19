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
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.entity.player.PlayerSkinType;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Skinsies — меню выбора скинов и плащей.
 *
 * Тёмное полупрозрачное «стеклянное» окно поверх размытого фона игры:
 * слева узкая иконка-рейка и сайдбар с поиском и списком файлов,
 * справа — заголовок раздела, 3D-превью и кнопки применения.
 * Все скругления рисуются сглаженными SDF-масками (AA), иконки — векторные.
 */
public class SkinsiesScreen extends Screen {
	// ---------------------------------------------------------------------
	// Палитра
	// ---------------------------------------------------------------------
	private static final int WINDOW_BG = 0xD2101019;
	private static final int WINDOW_BORDER = 0xFF303048;
	private static final int DIVIDER = 0xFF232336;
	private static final int FIELD_BG = 0xCC171722;
	private static final int FIELD_BORDER = 0xFF2A2A3E;
	private static final int TEXT = 0xFFF0F0F6;
	private static final int TEXT_DIM = 0xFFA6A6BA;
	private static final int TEXT_FAINT = 0xFF72728A;
	private static final int RAIL_ICON = 0xFF9C9CB6;
	private static final int VP_BG = 0xFF0B0B15;
	private static final int VP_BORDER = 0xFF2A2A42;
	private static final int SURFACE_BTN = 0xFF181826;
	private static final int SURFACE_HOVER = 0xFF26263A;
	private static final int BORDER_BTN = 0xFF2E2E44;
	private static final int ROW_SELECTED_BASE = 0xFF181824;
	private static final int ROW_HOVER = 0x12FFFFFF;
	private static final int DISABLED_BG = 0xFF15151F;
	private static final int DISABLED_BORDER = 0xFF20202C;
	private static final int DISABLED_TEXT = 0xFF565668;
	private static final int DARK_TEXT = 0xFF0C0C15;
	private static final int AMBER = 0xFFF6C453;
	private static final int RED = 0xFFF06A6A;

	// Акцентные цвета зависят от выбранной темы
	private int ACCENT = 0xFF8C92F5;
	private int ACCENT_BRIGHT = 0xFFB4B8FF;
	private int ACCENT_DIM = 0xFF666CD6;

	private record Theme(String id, int accent, int accentBright, int accentDim, int dot) {
	}

	private static final Theme[] THEMES = {
		new Theme("violet", 0xFF8C92F5, 0xFFB4B8FF, 0xFF666CD6, 0xFF8C92F5),
		new Theme("blue", 0xFF5FA8F5, 0xFF93C8FF, 0xFF4684CC, 0xFF5FA8F5),
		new Theme("green", 0xFF63D69A, 0xFF96F0BE, 0xFF45A877, 0xFF63D69A),
		new Theme("pink", 0xFFF078A8, 0xFFF8A6C8, 0xFFBC5A82, 0xFFF078A8),
		new Theme("orange", 0xFFF08A4B, 0xFFFFB27A, 0xFFC06C3A, 0xFFF08A4B),
	};

	private enum Icon {
		PERSON, CAPE, STAR, SEARCH, CLOSE, PLUS, MINUS, TARGET, REFRESH, CRESCENT
	}

	// ---------------------------------------------------------------------
	// Геометрия / анимации
	// ---------------------------------------------------------------------
	private static final int LIST_TOP_PAD = 2;
	private static final float DEFAULT_PITCH = -5f;
	private static final float SKIN_YAW = 30f;
	private static final float CAPE_YAW = 210f;
	private static final float ZOOM_MIN = 0.7f;
	private static final float ZOOM_MAX = 2.0f;
	private static final long TOAST_MS = 2200L;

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
	private int scrollMax;
	private boolean draggingPreview;
	private boolean draggingScrollbar;
	private boolean searchFocused;
	private boolean swallowSlash;
	private double scrollGrab;
	private int themeIndex;

	private long lastFrameMs;
	private long lastInteractionMs;

	private String searchQuery = "";
	private String selectedFile;
	private int skinCountAll;
	private int capeCountAll;

	private List<String> files = List.of();
	private List<String> filtered = List.of();
	private final Map<String, CustomSkinManager.PreviewTexture> previewCache = new HashMap<>();

	// Анимации интерфейса
	private float frameDt = 0.016f;
	private float themeRailHoverT;
	private float closeHoverT;
	private float searchHoverT;
	private float clearHoverT;
	private float refreshHoverT;
	private float applyHoverT;
	private float resetHoverT;
	private float favHoverT;
	private float modelHoverT;
	private float resetViewHoverT;
	private float zoomInHoverT;
	private float zoomOutHoverT;
	private float scrollbarHoverT;
	private float rowHoverT;
	private float rowFavHoverT;
	private float selectGlow;
	private float refreshFlash;
	private boolean scrollbarHover;
	private int hoveredRow = -1;
	private final float[] dotHoverT = new float[THEMES.length];
	private final float[] railHoverT = new float[3];
	private float navIndicatorY;
	private boolean navIndicatorInit;

	private String toastText;
	private int toastColor = TEXT;
	private long toastAt;

	private PlayerEntityModel wideModel;
	private PlayerEntityModel slimModel;
	private PlayerCapeModel capeModel;

	// Сглаженные маски скруглений и иконок (SDF / supersampling текстуры)
	private final Map<Integer, Identifier> roundMasks = new HashMap<>();
	private final Map<Integer, Identifier> iconMasks = new HashMap<>();
	private static int maskGeneration;

	// ---------------------------------------------------------------------
	// Раскладка
	// ---------------------------------------------------------------------
	private int winX;
	private int winY;
	private int winW;
	private int winH;
	private int winBottom;
	private int titleH;
	private int bodyY;
	private int bodyH;
	private boolean compact;
	private boolean tightRail;

	private int railX;
	private int railY;
	private int railW;
	private int railH;
	private int sideX;
	private int sideY;
	private int sideW;
	private int sideH;
	private int rightX;
	private int rightY;
	private int rightW;
	private int rightH;

	private int pillX;
	private int pillY;
	private int pillW;
	private int pillH;
	private int dotSize = 8;
	private int dotGap = 13;
	private int navSize = 32;
	private int navGap = 8;
	private Rect closeRect;
	private Rect refreshRect;
	private Rect themeRailRect;
	private Rect[] navRects = new Rect[3];

	private int searchX;
	private int searchY;
	private int searchW;
	private int searchH;
	private Rect searchRect;
	private Rect clearRect;

	private int listX;
	private int listY;
	private int listW;
	private int listH;
	private int rowX;
	private int rowW;
	private int rowH = 34;
	private int rowGap = 4;
	private int rowStep = 38;
	private int scrollbarX;
	private int scrollbarY;
	private int scrollbarH;

	private int vpX;
	private int vpY;
	private int vpW;
	private int vpH;
	private Rect hdBadgeRect;
	private Rect modelBadgeRect;
	private Rect resetViewRect;
	private Rect zoomInRect;
	private Rect zoomOutRect;

	private int infoNameY = -1;
	private int infoMetaY = -1;
	private Rect favoriteRect;
	private int resetX;
	private int resetW;
	private int applyX;
	private int applyW;
	private int btnY;
	private int btnH;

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
			// старые id тем из прошлых версий
			if ("amber".equalsIgnoreCase(id)) {
				return 4;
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
	}

	private Theme currentTheme() {
		return THEMES[themeIndex];
	}

	private void setTheme(int index) {
		int next = Math.floorMod(index, THEMES.length);
		if (next == themeIndex) {
			return;
		}
		applyTheme(next);
		manager().config().theme = currentTheme().id();
		manager().config().save();
		clickSound();
	}

	private void cycleTheme() {
		setTheme(themeIndex + 1);
	}

	private String savedFile(boolean cape) {
		return cape ? manager().getSavedCape() : manager().getSavedSkin();
	}

	private String appliedFile() {
		return capeMode ? manager().getSavedCape() : manager().getSavedSkin();
	}

	// ---------------------------------------------------------------------
	// Инициализация и раскладка
	// ---------------------------------------------------------------------

	@Override
	protected void init() {
		if (client != null) {
			var models = client.getLoadedEntityModels();
			wideModel = new PlayerEntityModel(models.getModelPart(EntityModelLayers.PLAYER), false);
			slimModel = new PlayerEntityModel(
				TexturedModelData.of(PlayerEntityModel.getTexturedModelData(Dilation.NONE, true), 64, 64).createModel(),
				true);
			capeModel = new PlayerCapeModel(models.getModelPart(EntityModelLayers.PLAYER_CAPE));
		}

		layout();
		navIndicatorInit = false;

		if (files.isEmpty()) {
			reloadFiles();
		} else {
			applyFilter(false);
		}
		refreshCounts();

		if (selectedFile == null || indexOfFile(selectedFile) < 0) {
			String saved = savedFile(capeMode);
			if (saved != null && indexOfFile(saved) >= 0) {
				selectedFile = saved;
			} else {
				selectedFile = filtered.isEmpty() ? null : filtered.get(0);
			}
		}
		updateScrollBounds();
	}

	private void layout() {
		int margin = Math.min(18, Math.min(width, height) / 22);
		winW = Math.max(220, Math.min(width - margin * 2, 700));
		winH = Math.max(120, Math.min(height - margin * 2, 430));
		winX = (width - winW) / 2;
		winY = (height - winH) / 2;
		winBottom = winY + winH;

		compact = winH < 280 || winW < 420;
		titleH = compact ? 26 : 34;
		bodyY = winY + titleH;
		bodyH = winH - titleH;

		// Капсула с цветными точками тем в заголовке окна
		pillH = compact ? 18 : 20;
		dotSize = 8;
		dotGap = dotSize + 5;
		int pad = (pillH - dotSize) / 2 + (compact ? 3 : 4);
		pillW = pad * 2 + dotSize + (THEMES.length - 1) * dotGap;
		pillX = winX + (compact ? 10 : 13);
		pillY = winY + (titleH - pillH) / 2;

		int ctrl = compact ? 20 : 22;
		closeRect = new Rect(winX + winW - (compact ? 10 : 13) - ctrl, winY + (titleH - ctrl) / 2, ctrl, ctrl);

		// Колонки: рейка | сайдбар | правая панель
		railW = compact ? 38 : 44;
		railX = winX;
		railY = bodyY;
		railH = bodyH;

		sideW = MathHelper.clamp(Math.round(winW * 0.27f), 128, 176);
		if (winW < 420) {
			sideW = MathHelper.clamp(Math.round(winW * 0.34f), 108, 144);
		}
		sideX = railX + railW;
		sideY = bodyY;
		sideH = bodyH;

		rightX = sideX + sideW;
		rightY = bodyY;
		rightW = winX + winW - rightX;
		rightH = bodyH;

		// Навигация на рейке
		tightRail = bodyH < 190;
		navSize = tightRail ? 24 : (compact ? 28 : 32);
		navGap = tightRail ? 3 : (compact ? 6 : 8);
		int navX = railX + (railW - navSize) / 2;
		int navY = railY + (tightRail ? 8 : (compact ? 42 : 54));
		for (int i = 0; i < 3; i++) {
			navRects[i] = new Rect(navX, navY + i * (navSize + navGap), navSize, navSize);
		}

		int footBtn = tightRail ? 22 : (compact ? 26 : 30);
		int footX = railX + (railW - footBtn) / 2;
		themeRailRect = new Rect(footX, winBottom - (tightRail ? 8 : (compact ? 8 : 12)) - footBtn, footBtn, footBtn);
		refreshRect = new Rect(footX, themeRailRect.y() - (tightRail ? 4 : 6) - footBtn, footBtn, footBtn);

		// Сайдбар: поиск и список
		searchX = sideX + 9;
		searchY = sideY + (compact ? 8 : 10);
		searchW = sideW - 18;
		searchH = compact ? 22 : 24;
		searchRect = new Rect(searchX, searchY, searchW, searchH);
		clearRect = new Rect(searchX + searchW - 20, searchY + (searchH - 16) / 2, 16, 16);

		listX = sideX + 7;
		listY = searchY + searchH + (compact ? 6 : 8);
		listW = sideW - 14;
		listH = Math.max(20, winBottom - listY - 8);
		rowH = compact ? 28 : 34;
		rowGap = compact ? 3 : 4;
		rowStep = rowH + rowGap;
		rowX = listX;
		rowW = Math.max(40, listW - 10);
		scrollbarX = sideX + sideW - 11;
		scrollbarY = listY;
		scrollbarH = listH;

		// Правая панель
		int innerX = rightX + 13;
		int innerW = Math.max(60, rightW - 26);
		vpX = innerX;
		vpY = rightY + (compact ? 34 : 40);
		vpW = innerW;
		btnH = compact ? 22 : 26;
		btnY = winBottom - (compact ? 9 : 13) - btnH;

		boolean showInfo = bodyH >= 186 && (btnY - vpY) >= 112;
		int infoBlock = showInfo ? 34 : 8;
		int vpBottom = btnY - infoBlock - 4;
		vpH = Math.max(36, vpBottom - vpY);
		if (showInfo) {
			infoNameY = vpY + vpH + 7;
			infoMetaY = infoNameY + 11;
		} else {
			infoNameY = -1;
			infoMetaY = -1;
		}

		// Контролы внутри вьюпорта
		int mini = 20;
		resetViewRect = new Rect(vpX + vpW - mini - 7, vpY + 7, mini, mini);
		int zy = vpY + vpH - mini - 7;
		zoomInRect = new Rect(vpX + vpW - mini - 7, zy, mini, mini);
		zoomOutRect = new Rect(vpX + vpW - mini * 2 - 11, zy, mini, mini);

		// Плашки поверх вьюпорта
		int hdW = 26;
		hdBadgeRect = new Rect(vpX + 8, vpY + 8, hdW, 16);
		String modelText = Text.translatable(slim ? "skinsies.model.short.slim" : "skinsies.model.short.wide").getString();
		int modelW = Math.max(30, textRenderer.getWidth(modelText) + 14);
		modelBadgeRect = new Rect(hdBadgeRect.x() + hdW + 5, vpY + 8, modelW, 16);

		// Нижние кнопки
		int gap = 6;
		favoriteRect = new Rect(innerX, btnY, btnH, btnH);
		int rest = Math.max(80, innerW - btnH - gap * 2);
		resetW = Math.max(44, Math.round(rest * 0.36f));
		resetX = favoriteRect.x() + btnH + gap;
		applyX = resetX + resetW + gap;
		applyW = Math.max(44, innerX + innerW - applyX);
	}

	private Rect dotRect(int i) {
		int pad = (pillH - dotSize) / 2 + (compact ? 3 : 4);
		return new Rect(pillX + pad + i * dotGap, pillY + (pillH - dotSize) / 2, dotSize, dotSize);
	}

	private Rect dotHit(int i) {
		Rect r = dotRect(i);
		return new Rect(r.x() - 2, r.y() - 2, r.w() + 4, r.h() + 4);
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
		int content = filtered.size() * rowStep - (filtered.isEmpty() ? 0 : rowGap) + LIST_TOP_PAD * 2;
		scrollMax = Math.max(0, content - listH);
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
		updateHoveredRow(mouseX, mouseY);
		updateAnimations(now, mouseX, mouseY);

		drawAmbient(context);
		drawWindow(context, mouseX, mouseY, now);
		drawTooltips(context, mouseX, mouseY);
	}

	private void updateHoveredRow(int mouseX, int mouseY) {
		hoveredRow = -1;
		if (filtered.isEmpty() || mouseX < rowX || mouseX >= rowX + rowW
			|| mouseY < listY || mouseY >= listY + listH) {
			return;
		}
		int local = (int) Math.round(mouseY - (listY + LIST_TOP_PAD) + scrollSmooth);
		if (local < 0) {
			return;
		}
		int index = local / rowStep;
		if (index >= 0 && index < filtered.size() && local - index * rowStep < rowH) {
			hoveredRow = index;
		}
	}

	private int rowY(int index) {
		return listY + LIST_TOP_PAD + index * rowStep - Math.round(scrollSmooth);
	}

	private Rect starRect(int index) {
		int size = 16;
		return new Rect(rowX + rowW - 6 - size, rowY(index) + (rowH - size) / 2, size, size);
	}

	private void updateAnimations(long now, int mouseX, int mouseY) {
		float dt = lastFrameMs == 0L ? 0.016f : MathHelper.clamp((now - lastFrameMs) / 1000f, 0.001f, 0.05f);
		lastFrameMs = now;
		frameDt = dt;

		scrollSmooth = approach(scrollSmooth, scrollTarget, 18f, dt);
		if (Math.abs(scrollTarget - scrollSmooth) < 0.35f) {
			scrollSmooth = scrollTarget;
		}
		scrollSmooth = MathHelper.clamp(scrollSmooth, 0f, (float) scrollMax);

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

		boolean overClose = closeRect != null && closeRect.contains(mouseX, mouseY);
		boolean overSearch = searchRect != null && searchRect.contains(mouseX, mouseY);
		boolean overClear = !searchQuery.isEmpty() && clearRect != null && clearRect.contains(mouseX, mouseY);
		boolean overRefresh = refreshRect != null && refreshRect.contains(mouseX, mouseY);
		boolean overThemeRail = themeRailRect != null && themeRailRect.contains(mouseX, mouseY);
		boolean overModel = modelBadgeRect != null && vpW >= 110 && modelBadgeRect.contains(mouseX, mouseY);
		boolean overResetView = vpH >= 60 && resetViewRect != null && resetViewRect.contains(mouseX, mouseY);
		boolean overZoomIn = vpH >= 60 && zoomInRect != null && zoomInRect.contains(mouseX, mouseY);
		boolean overZoomOut = vpH >= 60 && zoomOutRect != null && zoomOutRect.contains(mouseX, mouseY);
		boolean overFav = selectedFile != null && favoriteRect != null && favoriteRect.contains(mouseX, mouseY);
		boolean overApply = mouseX >= applyX && mouseX < applyX + applyW && mouseY >= btnY && mouseY < btnY + btnH;
		boolean overReset = mouseX >= resetX && mouseX < resetX + resetW && mouseY >= btnY && mouseY < btnY + btnH;
		boolean overRowFav = hoveredRow >= 0 && starRect(hoveredRow).contains(mouseX, mouseY);

		closeHoverT = approach(closeHoverT, overClose ? 1f : 0f, 18f, dt);
		searchHoverT = approach(searchHoverT, overSearch ? 1f : 0f, 18f, dt);
		clearHoverT = approach(clearHoverT, overClear ? 1f : 0f, 18f, dt);
		refreshHoverT = approach(refreshHoverT, overRefresh ? 1f : 0f, 18f, dt);
		themeRailHoverT = approach(themeRailHoverT, overThemeRail ? 1f : 0f, 18f, dt);
		modelHoverT = approach(modelHoverT, overModel ? 1f : 0f, 20f, dt);
		resetViewHoverT = approach(resetViewHoverT, overResetView ? 1f : 0f, 20f, dt);
		zoomInHoverT = approach(zoomInHoverT, overZoomIn ? 1f : 0f, 20f, dt);
		zoomOutHoverT = approach(zoomOutHoverT, overZoomOut ? 1f : 0f, 20f, dt);
		favHoverT = approach(favHoverT, overFav ? 1f : 0f, 20f, dt);
		applyHoverT = approach(applyHoverT, overApply ? 1f : 0f, 20f, dt);
		resetHoverT = approach(resetHoverT, overReset ? 1f : 0f, 20f, dt);
		rowFavHoverT = approach(rowFavHoverT, overRowFav ? 1f : 0f, 20f, dt);
		rowHoverT = approach(rowHoverT, hoveredRow >= 0 ? 1f : 0f, 20f, dt);

		scrollbarHover = scrollMax > 0 && mouseX >= scrollbarX - 5 && mouseX < scrollbarX + 12
			&& mouseY >= listY && mouseY < listY + listH;
		scrollbarHoverT = approach(scrollbarHoverT, scrollbarHover || draggingScrollbar ? 1f : 0f, 18f, dt);
		selectGlow = approach(selectGlow, selectedFile != null ? 1f : 0f, 7f, dt);
		refreshFlash = Math.max(0f, refreshFlash - dt * 2.2f);

		for (int i = 0; i < THEMES.length; i++) {
			dotHoverT[i] = approach(dotHoverT[i], dotHit(i).contains(mouseX, mouseY) ? 1f : 0f, 18f, dt);
		}
		for (int i = 0; i < navRects.length; i++) {
			boolean hover = navRects[i] != null && navRects[i].contains(mouseX, mouseY);
			railHoverT[i] = approach(railHoverT[i], hover ? 1f : 0f, 18f, dt);
		}
		int active = activeRail();
		if (navRects[active] != null) {
			if (!navIndicatorInit) {
				navIndicatorY = navRects[active].y();
				navIndicatorInit = true;
			} else {
				navIndicatorY = approach(navIndicatorY, navRects[active].y(), 16f, dt);
			}
		}
	}

	private int activeRail() {
		if (favoritesMode) {
			return 2;
		}
		return capeMode ? 1 : 0;
	}

	// ---------------------------------------------------------------------
	// Отрисовка
	// ---------------------------------------------------------------------

	private void drawAmbient(DrawContext context) {
		int glow = currentTheme().dot();
		// Затемняем размытый мир и подмешиваем цвет темы
		context.fill(0, 0, width, height, 0x38060A16);
		context.fillGradient(0, 0, width, height, alpha(glow, 0.16f), 0x00060A16);
		context.fillGradient(0, height / 2, width, height, 0x00060A16, alpha(ACCENT_DIM, 0.15f));
		// Мягкий цветной ореол за окном
		if (winW > 0 && winH > 0) {
			for (int i = 4; i >= 1; i--) {
				int e = i * 9;
				fillRounded(context, winX - e, winY - e, winW + e * 2, winH + e * 2, 12 + e, alpha(ACCENT, 0.032f));
			}
		}
	}

	private void drawWindow(DrawContext context, int mouseX, int mouseY, long now) {
		// Тень и цветное свечение вокруг окна
		fillRounded(context, winX - 2, winY + 5, winW + 4, winH + 6, 15, 0x4A000000);
		for (int i = 3; i >= 1; i--) {
			int e = i * 4;
			fillRounded(context, winX - e, winY - e, winW + e * 2, winH + e * 2, 12 + e, alpha(ACCENT, 0.05f));
		}
		roundedPanel(context, winX, winY, winW, winH, 12, WINDOW_BG, WINDOW_BORDER);
		// Верхний блик стекла и мягкий отсвет темы в верхней части окна
		context.fill(winX + 14, winY + 1, winX + winW - 14, winY + 2, 0x16FFFFFF);
		context.fillGradient(winX + 12, winY + 2, winX + winW - 12, winY + Math.min(150, winH / 2),
			alpha(ACCENT, 0.11f), 0x00000000);

		context.fill(winX + 1, bodyY, winX + winW - 1, bodyY + 1, DIVIDER);
		context.fill(railX + railW, bodyY + 1, railX + railW + 1, winBottom - 1, DIVIDER);
		context.fill(rightX - 1, bodyY + 1, rightX, winBottom - 1, DIVIDER);

		drawThemePill(context);
		drawCloseButton(context);
		drawRail(context, mouseX, mouseY);
		drawSidebar(context, mouseX, mouseY, now);
		drawRightPanel(context, mouseX, mouseY, now);
	}

	private void drawThemePill(DrawContext context) {
		roundedPanel(context, pillX, pillY, pillW, pillH, pillH / 2, 0xFF14141F, 0xFF2B2B3C);
		for (int i = 0; i < THEMES.length; i++) {
			Rect r = dotRect(i);
			int color = THEMES[i].dot();
			boolean active = i == themeIndex;
			float hover = dotHoverT[i];
			if (active) {
				fillRounded(context, r.x() - 2, r.y() - 2, r.w() + 4, r.h() + 4, (r.w() + 4) / 2, alpha(color, 0.30f));
			} else if (hover > 0.01f) {
				fillRounded(context, r.x() - 2, r.y() - 2, r.w() + 4, r.h() + 4, (r.w() + 4) / 2, alpha(color, 0.22f * hover));
			}
			int dotColor = mix(color, 0xFFFFFFFF, active ? 0.12f : hover * 0.18f);
			if (!active) {
				dotColor = alpha(dotColor, 0.60f + 0.40f * hover);
			}
			fillRounded(context, r.x(), r.y(), r.w(), r.h(), r.w() / 2, dotColor);
		}
	}

	private void drawCloseButton(DrawContext context) {
		Rect r = closeRect;
		if (closeHoverT > 0.01f) {
			fillRounded(context, r.x(), r.y(), r.w(), r.h(), 6, alpha(RED, 0.22f * closeHoverT));
		}
		int is = 10;
		int color = mix(TEXT_FAINT, TEXT, closeHoverT);
		drawIcon(context, Icon.CLOSE, r.x() + (r.w() - is) / 2, r.y() + (r.h() - is) / 2, is, color);
	}

	private void drawRail(DrawContext context, int mouseX, int mouseY) {
		// Марка бренда
		if (!tightRail) {
			int bs = compact ? 22 : 26;
			int bx = railX + (railW - bs) / 2;
			int by = railY + (compact ? 9 : 12);
			roundedPanel(context, bx, by, bs, bs, 7, mix(0xFF171726, ACCENT, 0.18f),
				alpha(mix(ACCENT, ACCENT_BRIGHT, 0.3f), 0.72f));
			String mark = "S";
			drawText(context, mark, bx + (bs - textRenderer.getWidth(mark)) / 2, by + (bs - 8) / 2, ACCENT_BRIGHT);
		}

		// Индикатор активного пункта
		int active = activeRail();
		int indY = Math.round(navIndicatorY) + (navSize - 14) / 2;
		fillRounded(context, railX + 3, indY, 3, 14, 2, ACCENT);

		Icon[] icons = {Icon.PERSON, Icon.CAPE, Icon.STAR};
		for (int i = 0; i < navRects.length; i++) {
			Rect r = navRects[i];
			boolean on = i == active;
			float hover = railHoverT[i];
			if (on) {
				fillRounded(context, r.x() - 3, r.y() - 3, r.w() + 6, r.h() + 6, 11, alpha(ACCENT, 0.13f));
				roundedPanel(context, r.x(), r.y(), r.w(), r.h(), 8,
					mix(0xFF17172A, ACCENT, 0.28f), alpha(mix(ACCENT, ACCENT_BRIGHT, 0.3f), 0.75f));
			} else if (hover > 0.01f) {
				fillRounded(context, r.x(), r.y(), r.w(), r.h(), 8, alpha(0xFFFFFFFF, 0.065f * hover));
			}
			int is = compact ? 14 : 16;
			int color = on ? ACCENT_BRIGHT : mix(RAIL_ICON, ACCENT_BRIGHT, hover);
			drawIcon(context, icons[i], r.x() + (r.w() - is) / 2, r.y() + (r.h() - is) / 2, is, color);
		}

		// Нижние кнопки: обновить список и сменить тему
		float rf = Math.max(refreshHoverT, refreshFlash * 0.7f);
		int bottomIcon = compact ? 14 : 15;
		drawRailButton(context, refreshRect, Icon.REFRESH, rf, bottomIcon);
		drawRailButton(context, themeRailRect, Icon.CRESCENT, themeRailHoverT, bottomIcon);
	}

	private void drawRailButton(DrawContext context, Rect r, Icon icon, float hover, int iconSize) {
		roundedPanel(context, r.x(), r.y(), r.w(), r.h(), 7,
			mix(0xFF181826, 0xFF26263A, hover), mix(0xFF2C2C44, ACCENT, hover * 0.9f));
		int color = mix(RAIL_ICON, ACCENT_BRIGHT, hover);
		drawIcon(context, icon, r.x() + (r.w() - iconSize) / 2, r.y() + (r.h() - iconSize) / 2, iconSize, color);
	}

	private void drawSidebar(DrawContext context, int mouseX, int mouseY, long now) {
		drawSearch(context, now);
		if (filtered.isEmpty()) {
			drawEmpty(context);
		} else {
			context.enableScissor(listX, listY, listX + listW, listY + listH);
			int offset = Math.round(scrollSmooth);
			int first = Math.max(0, (offset - LIST_TOP_PAD) / rowStep);
			int last = Math.min(filtered.size() - 1, (offset + listH) / rowStep + 1);
			for (int i = first; i <= last; i++) {
				int y = rowY(i);
				if (y + rowH < listY || y > listY + listH) {
					continue;
				}
				drawRow(context, i, y, mouseX, mouseY);
			}
			context.disableScissor();
		}
		drawScrollbar(context);
	}

	private void drawSearch(DrawContext context, long now) {
		int border = searchFocused
			? alpha(mix(ACCENT, ACCENT_BRIGHT, 0.25f), 0.9f)
			: mix(FIELD_BORDER, 0xFF3A3A4E, searchHoverT);
		int bg = mix(FIELD_BG, 0xFF1D1D2B, Math.max(searchHoverT * 0.7f, searchFocused ? 1f : 0f));
		roundedPanel(context, searchX, searchY, searchW, searchH, 6, bg, border);

		int is = 11;
		int ix = searchX + 7;
		int iy = searchY + (searchH - is) / 2;
		drawIcon(context, Icon.SEARCH, ix, iy, is,
			searchFocused ? ACCENT_BRIGHT : mix(TEXT_FAINT, TEXT_DIM, searchHoverT));

		int textX = ix + is + 7;
		int clearW = searchQuery.isEmpty() ? 0 : 18;
		int availW = Math.max(10, searchX + searchW - (searchQuery.isEmpty() ? 8 : clearW + 6) - textX);
		boolean empty = searchQuery.isEmpty();
		String placeholder = Text.translatable("skinsies.search.placeholder").getString();
		String shown = empty ? textRenderer.trimToWidth(placeholder, availW) : textRenderer.trimToWidth(searchQuery, availW);
		int ty = searchY + (searchH - 8) / 2;
		drawText(context, shown, textX, ty, empty ? TEXT_FAINT : TEXT);

		if (searchFocused && (now / 530L) % 2L == 0L) {
			int caretX = textX + (empty ? 0 : textRenderer.getWidth(shown)) + 1;
			caretX = Math.min(caretX, textX + availW);
			context.fill(caretX, searchY + (searchH - 10) / 2, caretX + 1, searchY + (searchH + 10) / 2, ACCENT);
		}

		if (!searchQuery.isEmpty()) {
			int cs = 16;
			int cx = clearRect.x();
			int cy = clearRect.y();
			if (clearHoverT > 0.01f) {
				fillRounded(context, cx, cy, cs, cs, 4, alpha(0xFFFFFFFF, 0.08f * clearHoverT));
			}
			int iconSize = 8;
			drawIcon(context, Icon.CLOSE, cx + (cs - iconSize) / 2, cy + (cs - iconSize) / 2, iconSize,
				mix(TEXT_FAINT, TEXT, clearHoverT));
		}
	}

	private void drawRow(DrawContext context, int index, int y, int mouseX, int mouseY) {
		String file = filtered.get(index);
		boolean selected = equalsFile(file, selectedFile);
		boolean hovered = index == hoveredRow;

		if (selected) {
			roundedPanel(context, rowX, y, rowW, rowH, 6,
				mix(ROW_SELECTED_BASE, ACCENT, 0.16f), alpha(mix(ACCENT, ACCENT_BRIGHT, 0.25f), 0.60f));
		} else if (hovered) {
			fillRounded(context, rowX, y, rowW, rowH, 6, alpha(0xFFFFFFFF, 0.045f + 0.035f * rowHoverT));
		}

		boolean applied = equalsFile(file, appliedFile());
		int textX = rowX + 10;
		int starSize = 16;
		int favX = rowX + rowW - 6 - starSize;
		int textW = Math.max(20, favX - textX - 2);

		String name = textRenderer.trimToWidth(displayName(file), textW);
		int nameY = y + (compact ? 5 : 8);
		int nameColor = selected ? TEXT : (applied ? mix(TEXT_DIM, ACCENT_BRIGHT, 0.35f) : mix(TEXT_DIM, TEXT, 0.55f));
		drawText(context, name, textX, nameY, nameColor);

		String sub = applied
			? file + "  \u00b7  " + Text.translatable("skinsies.preview.applied").getString()
			: file;
		sub = textRenderer.trimToWidth(sub, textW);
		drawText(context, sub, textX, y + (compact ? 15 : 19), applied ? ACCENT_DIM : TEXT_FAINT);

		boolean favorite = manager().isFavorite(capeMode, file);
		boolean starHover = hovered && starRect(index).contains(mouseX, mouseY);
		int starColor;
		if (favorite) {
			starColor = starHover ? mix(AMBER, 0xFFFFFFFF, 0.25f) : AMBER;
		} else {
			starColor = starHover ? mix(TEXT_DIM, AMBER, 0.8f) : alpha(TEXT_FAINT, selected ? 0.95f : 0.75f);
		}
		int starIcon = 11;
		drawIcon(context, Icon.STAR, favX + (starSize - starIcon) / 2, y + (rowH - starIcon) / 2, starIcon, starColor);
	}

	private void drawEmpty(DrawContext context) {
		int cx = sideX + sideW / 2;
		int cy = listY + listH / 2;
		String title;
		String hint = null;
		if (files.isEmpty()) {
			title = Text.translatable("skinsies.empty").getString();
			hint = Text.translatable("skinsies.empty.path").getString();
		} else if (favoritesMode && searchQuery.trim().isEmpty()) {
			title = Text.translatable("skinsies.empty.favorites").getString();
			hint = Text.translatable("skinsies.empty.favorites.hint").getString();
		} else {
			title = Text.translatable("skinsies.empty.search").getString();
		}
		int maxW = Math.max(40, sideW - 20);
		title = textRenderer.trimToWidth(title, maxW);
		drawText(context, title, cx - textRenderer.getWidth(title) / 2, cy - (hint == null ? 4 : 10), TEXT_DIM);
		if (hint != null) {
			hint = textRenderer.trimToWidth(hint, maxW);
			drawText(context, hint, cx - textRenderer.getWidth(hint) / 2, cy + 3, TEXT_FAINT);
		}
	}

	private void drawScrollbar(DrawContext context) {
		if (scrollMax <= 0) {
			return;
		}
		fillRounded(context, scrollbarX, listY, 4, listH, 2, alpha(0xFFFFFFFF, 0.045f));
		int thumbH = scrollThumbHeight();
		int thumbY = scrollThumbY(thumbH);
		int col = mix(0xFF3A3A4E, ACCENT, Math.max(scrollbarHoverT, draggingScrollbar ? 1f : 0f));
		fillRounded(context, scrollbarX, thumbY, 4, thumbH, 2, alpha(col, 0.9f));
	}

	private int scrollThumbHeight() {
		if (scrollMax <= 0 || listH <= 0) {
			return Math.max(1, listH);
		}
		int content = filtered.size() * rowStep - rowGap + LIST_TOP_PAD * 2;
		return Math.max(22, Math.min(listH, Math.round(listH * (float) listH / Math.max(1, content))));
	}

	private int scrollThumbY(int thumbH) {
		if (scrollMax <= 0 || listH <= thumbH) {
			return listY;
		}
		return listY + Math.round((listH - thumbH) * MathHelper.clamp(scrollSmooth / scrollMax, 0f, 1f));
	}

	private void drawRightPanel(DrawContext context, int mouseX, int mouseY, long now) {
		int tab = activeRail();
		Icon tabIcon = tab == 0 ? Icon.PERSON : (tab == 1 ? Icon.CAPE : Icon.STAR);
		String title = Text.translatable(tab == 0 ? "skinsies.tab.skins"
			: (tab == 1 ? "skinsies.tab.capes" : "skinsies.tab.favorites")).getString();
		int tile = compact ? 16 : 18;
		int tileX = rightX + 13;
		int tileY = rightY + (compact ? 10 : 12);
		roundedPanel(context, tileX, tileY, tile, tile, 5,
			mix(0xFF171728, ACCENT, 0.24f), alpha(mix(ACCENT, ACCENT_BRIGHT, 0.3f), 0.55f));
		int tis = compact ? 10 : 11;
		drawIcon(context, tabIcon, tileX + (tile - tis) / 2, tileY + (tile - tis) / 2, tis, ACCENT_BRIGHT);

		float titleScale = compact ? 1.15f : 1.35f;
		int titleX = tileX + tile + 7;
		int titleY = tileY + Math.round((tile - 8f * titleScale) / 2f);
		drawTextScaled(context, title, titleX, titleY, TEXT, titleScale);

		String count = String.valueOf(filtered.size());
		int cw = Math.max(22, textRenderer.getWidth(count) + 14);
		int chH = 18;
		int cx = rightX + rightW - 13 - cw;
		int cy = tileY + (tile - chH) / 2;
		roundedPanel(context, cx, cy, cw, chH, 9, mix(0xFF171728, ACCENT, 0.20f), alpha(ACCENT, 0.45f));
		drawText(context, count, cx + (cw - textRenderer.getWidth(count)) / 2, cy + 5, ACCENT_BRIGHT);

		drawViewport(context);

		CustomSkinManager.PreviewTexture selected = selectedPreview();
		if (infoNameY >= 0) {
			boolean hasSelection = selectedFile != null && !selectedFile.isEmpty();
			int nameW = Math.max(20, vpW - 14);
			String name = hasSelection
				? textRenderer.trimToWidth(displayName(selectedFile), nameW)
				: textRenderer.trimToWidth(Text.translatable("skinsies.current.none").getString(), nameW);
			fillRounded(context, vpX, infoNameY + 2, 4, 4, 2, hasSelection ? ACCENT : TEXT_FAINT);
			drawText(context, name, vpX + 9, infoNameY, hasSelection ? TEXT : TEXT_DIM);

			String meta;
			if (selected != null) {
				String kind = Text.translatable(capeMode ? "skinsies.preview.cape" : "skinsies.preview.skin").getString();
				boolean hd = selected.width() > 64 || selected.height() > 64;
				meta = selected.width() + "x" + selected.height() + " px  \u00b7  " + kind + "  \u00b7  " + (hd ? "HD" : "SD");
				if (equalsFile(selectedFile, appliedFile())) {
					meta += "  \u00b7  " + Text.translatable("skinsies.preview.applied").getString();
				}
			} else {
				meta = "\u2014";
			}
			meta = textRenderer.trimToWidth(meta, vpW);
			drawText(context, meta, vpX, infoMetaY,
				equalsFile(selectedFile, appliedFile()) && selected != null ? ACCENT_DIM : TEXT_FAINT);
		}

		boolean hasSel = selectedFile != null;
		boolean favorite = hasSel && manager().isFavorite(capeMode, selectedFile);
		int favBg = hasSel ? mix(SURFACE_BTN, SURFACE_HOVER, favHoverT) : DISABLED_BG;
		int favBorder = hasSel
			? mix(favorite ? alpha(AMBER, 0.45f) : BORDER_BTN, AMBER, favHoverT * 0.85f)
			: DISABLED_BORDER;
		roundedPanel(context, favoriteRect.x(), favoriteRect.y(), favoriteRect.w(), favoriteRect.h(), 6, favBg, favBorder);
		int favIconColor = hasSel ? mix(favorite ? AMBER : TEXT_FAINT, AMBER, favHoverT) : DISABLED_TEXT;
		int favSize = 13;
		drawIcon(context, Icon.STAR, favoriteRect.x() + (favoriteRect.w() - favSize) / 2,
			favoriteRect.y() + (favoriteRect.h() - favSize) / 2, favSize, favIconColor);

		boolean resetEnabled = selectedFile != null || appliedFile() != null;
		drawButton(context, resetX, btnY, resetW, btnH, Text.translatable("skinsies.button.reset"), false, resetEnabled, resetHoverT);
		drawButton(context, applyX, btnY, applyW, btnH, Text.translatable("skinsies.button.apply"), true, selectedFile != null, applyHoverT);

		drawToast(context, now);
	}

	private void drawViewport(DrawContext context) {
		CustomSkinManager.PreviewTexture selected = selectedPreview();
		roundedPanel(context, vpX, vpY, vpW, vpH, 10, VP_BG, VP_BORDER);

		if (vpW >= 24 && vpH >= 24) {
			context.enableScissor(vpX + 2, vpY + 2, vpX + vpW - 2, vpY + vpH - 2);
			if (vpW > 24) {
				// Мягкое свечение темы за моделью и свет сверху
				int gcx = vpX + vpW / 2;
				int gcy = vpY + vpH / 2;
				int gs = Math.max(40, Math.min(vpW, vpH) * 3 / 4);
				fillRounded(context, gcx - gs / 2, gcy - gs / 2 - vpH / 10, gs, gs, gs / 2, alpha(ACCENT, 0.09f));
				context.fillGradient(vpX + 12, vpY + 1, vpX + vpW - 12, vpY + Math.max(36, vpH * 3 / 4),
					alpha(ACCENT, 0.20f), 0x000B0B15);
				// Тень под ногами модели
				int sw = Math.max(40, Math.min(96, vpW / 4));
				fillRounded(context, gcx - sw / 2, vpY + vpH - 22, sw, 9, 5, 0x66000000);
			}
			renderBigPreview(context);
			context.disableScissor();
		}

		if (vpW >= 110) {
			boolean hd = selected != null && (selected.width() > 64 || selected.height() > 64);
			roundedPanel(context, hdBadgeRect.x(), hdBadgeRect.y(), hdBadgeRect.w(), hdBadgeRect.h(), 5,
				hd ? mix(0xFF151522, ACCENT, 0.26f) : 0xFF161622,
				hd ? alpha(ACCENT, 0.62f) : alpha(BORDER_BTN, 0.85f));
			String badge = hd ? "HD" : "SD";
			drawText(context, badge, hdBadgeRect.x() + (hdBadgeRect.w() - textRenderer.getWidth(badge)) / 2,
				hdBadgeRect.y() + 4, hd ? ACCENT_BRIGHT : TEXT_FAINT);

			roundedPanel(context, modelBadgeRect.x(), modelBadgeRect.y(), modelBadgeRect.w(), modelBadgeRect.h(), 5,
				mix(0xFF161622, SURFACE_HOVER, modelHoverT), mix(BORDER_BTN, ACCENT, modelHoverT));
			String modelText = Text.translatable(slim ? "skinsies.model.short.slim" : "skinsies.model.short.wide").getString();
			drawText(context, modelText, modelBadgeRect.x() + (modelBadgeRect.w() - textRenderer.getWidth(modelText)) / 2,
				modelBadgeRect.y() + 4, mix(TEXT_DIM, ACCENT_BRIGHT, modelHoverT));
		}

		if (vpH >= 60 && vpW >= 86) {
			drawMiniControl(context, resetViewRect, Icon.TARGET, resetViewHoverT);
			drawMiniControl(context, zoomOutRect, Icon.MINUS, zoomOutHoverT);
			drawMiniControl(context, zoomInRect, Icon.PLUS, zoomInHoverT);
		}

		if (vpH >= 60) {
			String z = String.format(Locale.ROOT, "%.2fx", zoom);
			drawText(context, z, vpX + 8, vpY + vpH - 13, TEXT_FAINT);
		}
	}

	private void drawMiniControl(DrawContext context, Rect r, Icon icon, float hover) {
		roundedPanel(context, r.x(), r.y(), r.w(), r.h(), 6,
			alpha(mix(0xFF191928, 0xFF2B2B42, hover), 0.92f), mix(0xFF343450, ACCENT, hover));
		int is = r.w() >= 20 ? 11 : 10;
		drawIcon(context, icon, r.x() + (r.w() - is) / 2, r.y() + (r.h() - is) / 2, is,
			mix(TEXT_DIM, ACCENT_BRIGHT, hover));
	}

	private void renderBigPreview(DrawContext context) {
		Identifier body = bigBodyTexture();
		Identifier cape = bigCapeTexture();
		if (body == null || vpW <= 0 || vpH <= 0 || bodyModel() == null) {
			return;
		}

		float base = 0.97f * vpH / 2.125f * zoom;
		float widthLimit = vpW / 1.75f;
		float scale = Math.max(8f, Math.min(base, widthLimit));
		boolean backView = isBackView(yRotation);

		if (backView) {
			context.addPlayerSkin(bodyModel(), body, scale, xRotation, yRotation, -1.0625f,
				vpX, vpY, vpX + vpW, vpY + vpH);
			if (cape != null && capeModel != null) {
				context.addPlayerSkin(capeModel, cape, scale, xRotation, yRotation, -1.0625f,
					vpX, vpY, vpX + vpW, vpY + vpH);
			}
		} else {
			if (cape != null && capeModel != null) {
				context.addPlayerSkin(capeModel, cape, scale, xRotation, yRotation, -1.0625f,
					vpX, vpY, vpX + vpW, vpY + vpH);
			}
			context.addPlayerSkin(bodyModel(), body, scale, xRotation, yRotation, -1.0625f,
				vpX, vpY, vpX + vpW, vpY + vpH);
		}
	}

	private void drawButton(DrawContext context, int x, int y, int w, int h, Text label,
							boolean primary, boolean enabled, float hover) {
		int background;
		int borderColor;
		int textColor;
		if (primary) {
			background = enabled ? mix(ACCENT, ACCENT_BRIGHT, hover) : DISABLED_BG;
			borderColor = enabled ? mix(ACCENT_BRIGHT, 0xFFFFFFFF, hover * 0.25f) : DISABLED_BORDER;
			textColor = enabled ? DARK_TEXT : DISABLED_TEXT;
		} else {
			background = enabled ? mix(SURFACE_BTN, SURFACE_HOVER, hover) : DISABLED_BG;
			borderColor = enabled ? mix(BORDER_BTN, ACCENT, hover * 0.85f) : DISABLED_BORDER;
			textColor = enabled ? mix(TEXT_DIM, ACCENT_BRIGHT, hover) : DISABLED_TEXT;
		}
		roundedPanel(context, x, y, w, h, 6, background, borderColor);
		String shown = textRenderer.trimToWidth(label.getString(), Math.max(8, w - 10));
		drawText(context, shown, x + (w - textRenderer.getWidth(shown)) / 2, y + (h - 8) / 2, textColor);
	}

	private void drawToast(DrawContext context, long now) {
		if (toastText == null) {
			return;
		}
		long age = now - toastAt;
		if (age > TOAST_MS) {
			toastText = null;
			return;
		}
		float fade = age > TOAST_MS - 450
			? MathHelper.clamp((TOAST_MS - age) / 450f, 0f, 1f)
			: MathHelper.clamp(age / 160f, 0f, 1f);
		String shown = textRenderer.trimToWidth(toastText, Math.max(20, vpW - 46));
		int tw = textRenderer.getWidth(shown) + 30;
		int th = 20;
		int tx = vpX + (vpW - tw) / 2;
		int ty = vpH >= 50 ? vpY + vpH - th - 10 : btnY - th - 8;
		roundedPanel(context, tx, ty, tw, th, 6, mix(0xFF101018, toastColor, 0.05f), alpha(toastColor, 0.5f * fade));
		fillRounded(context, tx + 10, ty + (th - 6) / 2, 6, 6, 2, alpha(toastColor, fade));
		drawText(context, shown, tx + 20, ty + 6, alpha(mix(TEXT, toastColor, 0.25f), fade));
	}

	private void drawTooltips(DrawContext context, int mouseX, int mouseY) {
		for (int i = 0; i < THEMES.length; i++) {
			if (dotHit(i).contains(mouseX, mouseY)) {
				context.drawTooltip(textRenderer, Text.translatable("skinsies.theme." + THEMES[i].id()), mouseX, mouseY);
				return;
			}
		}
		for (int i = 0; i < navRects.length; i++) {
			if (navRects[i] != null && navRects[i].contains(mouseX, mouseY)) {
				context.drawTooltip(textRenderer, Text.translatable(i == 0 ? "skinsies.tab.skins"
					: (i == 1 ? "skinsies.tab.capes" : "skinsies.tab.favorites")), mouseX, mouseY);
				return;
			}
		}
		if (refreshRect != null && refreshRect.contains(mouseX, mouseY)) {
			context.drawTooltip(textRenderer, Text.translatable("skinsies.sidebar.refresh"), mouseX, mouseY);
			return;
		}
		if (themeRailRect != null && themeRailRect.contains(mouseX, mouseY)) {
			context.drawTooltip(textRenderer, Text.translatable("skinsies.tooltip.theme"), mouseX, mouseY);
			return;
		}
		if (closeRect != null && closeRect.contains(mouseX, mouseY)) {
			context.drawTooltip(textRenderer, Text.translatable("skinsies.tooltip.close"), mouseX, mouseY);
			return;
		}
		if (!searchQuery.isEmpty() && clearRect != null && clearRect.contains(mouseX, mouseY)) {
			context.drawTooltip(textRenderer, Text.translatable("skinsies.tooltip.clear"), mouseX, mouseY);
			return;
		}
		if (vpW >= 110 && modelBadgeRect != null && modelBadgeRect.contains(mouseX, mouseY)) {
			context.drawTooltip(textRenderer, Text.translatable("skinsies.tooltip.model"), mouseX, mouseY);
			return;
		}
		if (vpH >= 60 && vpW >= 86) {
			if (resetViewRect.contains(mouseX, mouseY)) {
				context.drawTooltip(textRenderer, Text.translatable("skinsies.tooltip.resetview"), mouseX, mouseY);
				return;
			}
			if (zoomInRect.contains(mouseX, mouseY)) {
				context.drawTooltip(textRenderer, Text.translatable("skinsies.tooltip.zoomin"), mouseX, mouseY);
				return;
			}
			if (zoomOutRect.contains(mouseX, mouseY)) {
				context.drawTooltip(textRenderer, Text.translatable("skinsies.tooltip.zoomout"), mouseX, mouseY);
				return;
			}
		}
		if (selectedFile != null && favoriteRect != null && favoriteRect.contains(mouseX, mouseY)) {
			boolean fav = manager().isFavorite(capeMode, selectedFile);
			context.drawTooltip(textRenderer,
				Text.translatable(fav ? "skinsies.tooltip.unfavorite" : "skinsies.tooltip.favorite"), mouseX, mouseY);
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

		searchFocused = false;
		if (closeRect != null && closeRect.contains(mouseX, mouseY)) {
			clickSound();
			close();
			return true;
		}

		for (int i = 0; i < THEMES.length; i++) {
			if (dotHit(i).contains(mouseX, mouseY)) {
				setTheme(i);
				return true;
			}
		}

		if (navRects[0] != null && navRects[0].contains(mouseX, mouseY)) {
			switchTab(false);
			return true;
		}
		if (navRects[1] != null && navRects[1].contains(mouseX, mouseY)) {
			switchTab(true);
			return true;
		}
		if (navRects[2] != null && navRects[2].contains(mouseX, mouseY)) {
			toggleFavoritesView();
			return true;
		}
		if (refreshRect != null && refreshRect.contains(mouseX, mouseY)) {
			refresh();
			return true;
		}
		if (themeRailRect != null && themeRailRect.contains(mouseX, mouseY)) {
			cycleTheme();
			return true;
		}

		if (!searchQuery.isEmpty() && clearRect != null && clearRect.contains(mouseX, mouseY)) {
			searchQuery = "";
			applyFilter(true);
			searchFocused = true;
			clickSound();
			return true;
		}
		if (searchRect != null && searchRect.contains(mouseX, mouseY)) {
			searchFocused = true;
			return true;
		}

		if (vpW >= 110 && modelBadgeRect != null && modelBadgeRect.contains(mouseX, mouseY)) {
			toggleModel();
			return true;
		}
		if (vpH >= 60 && vpW >= 86) {
			if (resetViewRect != null && resetViewRect.contains(mouseX, mouseY)) {
				xRotation = DEFAULT_PITCH;
				yRotation = capeMode ? CAPE_YAW : SKIN_YAW;
				yawVelocity = 0f;
				zoomTarget = 1f;
				lastInteractionMs = now;
				clickSound();
				return true;
			}
			if (zoomInRect != null && zoomInRect.contains(mouseX, mouseY)) {
				zoomTarget = MathHelper.clamp(zoomTarget + 0.15f, ZOOM_MIN, ZOOM_MAX);
				lastInteractionMs = now;
				clickSound();
				return true;
			}
			if (zoomOutRect != null && zoomOutRect.contains(mouseX, mouseY)) {
				zoomTarget = MathHelper.clamp(zoomTarget - 0.15f, ZOOM_MIN, ZOOM_MAX);
				lastInteractionMs = now;
				clickSound();
				return true;
			}
		}

		if (selectedFile != null && favoriteRect != null && favoriteRect.contains(mouseX, mouseY)) {
			toggleFavorite();
			return true;
		}

		if (scrollMax > 0 && mouseX >= scrollbarX - 5 && mouseX < sideX + sideW
			&& mouseY >= listY - 2 && mouseY < listY + listH + 2) {
			beginScrollDrag(mouseY);
			return true;
		}

		if (mouseX >= listX && mouseX < listX + listW && mouseY >= listY && mouseY < listY + listH) {
			int index = rowIndexAt(mouseY);
			if (index >= 0) {
				String file = filtered.get(index);
				if (starRect(index).contains(mouseX, mouseY)) {
					if (!equalsFile(file, selectedFile)) {
						selectedFile = file;
					}
					toggleFavorite();
				} else {
					boolean alreadySelected = equalsFile(file, selectedFile);
					selectFile(file);
					ensureVisible(index);
					if (doubled && alreadySelected) {
						applySelected();
					}
				}
			}
			return true;
		}

		if (mouseX >= applyX && mouseX < applyX + applyW && mouseY >= btnY && mouseY < btnY + btnH) {
			if (selectedFile != null) {
				applySelected();
			} else {
				errorSound();
			}
			return true;
		}
		if (mouseX >= resetX && mouseX < resetX + resetW && mouseY >= btnY && mouseY < btnY + btnH) {
			if (selectedFile != null || appliedFile() != null) {
				resetSelected();
			}
			return true;
		}

		if (mouseX >= vpX && mouseX < vpX + vpW && mouseY >= vpY && mouseY < vpY + vpH) {
			draggingPreview = true;
			lastInteractionMs = now;
			return true;
		}

		return super.mouseClicked(click, doubled);
	}

	private int rowIndexAt(double mouseY) {
		if (filtered.isEmpty()) {
			return -1;
		}
		double local = mouseY - (listY + LIST_TOP_PAD) + scrollSmooth;
		if (local < 0) {
			return -1;
		}
		int index = (int) Math.floor(local / rowStep);
		if (index < 0 || index >= filtered.size()) {
			return -1;
		}
		if (local - index * rowStep >= rowH) {
			return -1;
		}
		return index;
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
		if (mouseX >= vpX && mouseX < vpX + vpW && mouseY >= vpY && mouseY < vpY + vpH) {
			zoomTarget = MathHelper.clamp(zoomTarget + (float) verticalAmount * 0.08f, ZOOM_MIN, ZOOM_MAX);
			lastInteractionMs = System.currentTimeMillis();
			return true;
		}
		if (mouseX >= listX && mouseX < listX + listW && mouseY >= listY && mouseY < listY + listH
			&& scrollMax > 0) {
			scrollBy(-Math.round((float) verticalAmount * rowStep * 2.5f));
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
	}

	private void scrollBy(int delta) {
		scrollTarget = MathHelper.clamp(scrollTarget + delta, 0, scrollMax);
		lastInteractionMs = System.currentTimeMillis();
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

	private void updateScrollFromMouse(double mouseY) {
		int thumbH = scrollThumbHeight();
		int track = Math.max(1, listH - thumbH);
		double ratio = MathHelper.clamp((mouseY - scrollGrab - listY) / track, 0.0, 1.0);
		scrollTarget = (int) Math.round(ratio * scrollMax);
		scrollSmooth = scrollTarget;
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
				scrollBy(-Math.max(rowStep, rowStep * visibleRows()));
				return true;
			}
			if (key == GLFW.GLFW_KEY_PAGE_DOWN) {
				scrollBy(Math.max(rowStep, rowStep * visibleRows()));
				return true;
			}
			if (key == GLFW.GLFW_KEY_HOME) {
				if (!filtered.isEmpty()) {
					selectFile(filtered.get(0));
					scrollTarget = 0;
				}
				return true;
			}
			if (key == GLFW.GLFW_KEY_END) {
				if (!filtered.isEmpty()) {
					selectFile(filtered.get(filtered.size() - 1));
					scrollTarget = scrollMax;
				}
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

	private int visibleRows() {
		return Math.max(1, (listH - LIST_TOP_PAD * 2) / rowStep);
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

	private void selectFile(String file) {
		long now = System.currentTimeMillis();
		lastInteractionMs = now;
		if (equalsFile(file, selectedFile)) {
			clickSound();
			return;
		}
		selectedFile = file;
		selectGlow = 0.3f;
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
		searchFocused = false;
		selectedFile = savedFile(cape);
		reloadFiles();
		refreshCounts();
		if (selectedFile == null && !filtered.isEmpty()) {
			selectedFile = filtered.get(0);
		}
		updateScrollBounds();
		lastInteractionMs = now;
		clickSound();
	}

	private void toggleFavoritesView() {
		favoritesMode = !favoritesMode;
		scrollTarget = 0;
		scrollSmooth = 0f;
		applyFilter(true);
		if (favoritesMode && !filtered.isEmpty() && !containsFiltered(selectedFile)) {
			selectedFile = filtered.get(0);
		}
		lastInteractionMs = System.currentTimeMillis();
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

	private boolean containsFiltered(String name) {
		if (name == null) {
			return false;
		}
		for (String file : filtered) {
			if (file.equalsIgnoreCase(name)) {
				return true;
			}
		}
		return false;
	}

	private void toggleFavorite() {
		if (selectedFile == null) {
			return;
		}
		manager().toggleFavorite(capeMode, selectedFile);
		if (favoritesMode) {
			applyFilter(false);
			if (selectedFile != null && !containsFiltered(selectedFile)) {
				selectedFile = filtered.isEmpty() ? null : filtered.get(0);
			}
		}
		clickSound();
	}

	private void refresh() {
		previewCache.clear();
		reloadFiles();
		refreshCounts();
		if (selectedFile == null && !filtered.isEmpty()) {
			selectedFile = filtered.get(0);
		}
		updateScrollBounds();
		refreshFlash = 1f;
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
		lastInteractionMs = System.currentTimeMillis();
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
			showToast(Text.translatable(capeMode ? "skinsies.message.cape.set" : "skinsies.message.skin.set",
				displayName(selectedFile)).getString(), ACCENT_BRIGHT);
			successSound();
		} else {
			showToast(Text.translatable("skinsies.message.apply.failed", displayName(selectedFile)).getString(), RED);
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
		showToast(Text.translatable(capeMode ? "skinsies.message.cape.reset" : "skinsies.message.skin.reset").getString(),
			TEXT_DIM);
		clickSound();
	}

	private void moveSelection(int dc, int dr) {
		if (filtered.isEmpty()) {
			return;
		}
		int index = indexOfFile(selectedFile);
		if (index < 0) {
			index = 0;
		} else {
			int step = dr != 0 ? dr : dc;
			index = MathHelper.clamp(index + step, 0, filtered.size() - 1);
		}
		selectFile(filtered.get(index));
		ensureVisible(index);
	}

	private void ensureVisible(int index) {
		int top = index * rowStep;
		int bottom = top + rowH;
		int view = Math.max(rowStep, listH - LIST_TOP_PAD * 2);
		if (top < scrollTarget) {
			scrollTarget = top;
		} else if (bottom > scrollTarget + view) {
			scrollTarget = bottom - view;
		}
		scrollTarget = MathHelper.clamp(scrollTarget, 0, scrollMax);
	}

	private void showToast(String text, int color) {
		toastText = text;
		toastColor = color;
		toastAt = System.currentTimeMillis();
	}

	// ---------------------------------------------------------------------
	// Звуки
	// ---------------------------------------------------------------------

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
	 * между ними — две полностью непрозрачные строки/столбца (guard + центр).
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
				int a = Math.round(cov * 255f);
				image.setColorArgb(px, py, (a << 24) | 0x00FFFFFF);
			}
		}
		Identifier id = Identifier.of("skinsies", "ui/round_" + radius + "_" + (maskGeneration++));
		NativeImageBackedTexture texture = new NativeImageBackedTexture(() -> "skinsies rounded mask", image);
		client.getTextureManager().registerTexture(id, texture);
		roundMasks.put(radius, id);
		return id;
	}

	private void drawIcon(DrawContext context, Icon icon, int x, int y, int size, int color) {
		if (client == null || size <= 0 || ((color >>> 24) & 0xFF) == 0) {
			return;
		}
		Identifier tex = iconMask(icon, size);
		if (tex == null) {
			return;
		}
		context.drawTexture(RenderPipelines.GUI_TEXTURED, tex, x, y,
			0f, 0f, size, size, size, size, size, size, color);
	}

	/**
	 * Векторная иконка: покрытие считается суперсэмплингом 4x4 по функциям формы,
	 * результат кладётся в маленькую NativeImage-текстуру и тонируется цветом.
	 */
	private Identifier iconMask(Icon icon, int size) {
		int key = icon.ordinal() * 256 + size;
		Identifier cached = iconMasks.get(key);
		if (cached != null) {
			return cached;
		}
		NativeImage image = new NativeImage(size, size, false);
		final int ss = 4;
		for (int py = 0; py < size; py++) {
			for (int px = 0; px < size; px++) {
				int hits = 0;
				for (int sy = 0; sy < ss; sy++) {
					for (int sx = 0; sx < ss; sx++) {
						float fx = (px + (sx + 0.5f) / ss) / size;
						float fy = (py + (sy + 0.5f) / ss) / size;
						if (iconShape(icon, fx, fy)) {
							hits++;
						}
					}
				}
				int a = Math.round(hits * 255f / (ss * ss));
				image.setColorArgb(px, py, (a << 24) | 0x00FFFFFF);
			}
		}
		Identifier id = Identifier.of("skinsies", "ui/icon_" + icon.ordinal() + "_" + size + "_" + (maskGeneration++));
		NativeImageBackedTexture texture = new NativeImageBackedTexture(() -> "skinsies icon", image);
		client.getTextureManager().registerTexture(id, texture);
		iconMasks.put(key, id);
		return id;
	}

	private static final float[][] STAR_POINTS = makeStarPoints(0.5f, 0.52f, 0.46f, 0.19f);
	private static final float[] CAPE_X = {0.24f, 0.76f, 0.87f, 0.63f, 0.50f, 0.37f, 0.13f};
	private static final float[] CAPE_Y = {0.20f, 0.20f, 0.86f, 0.79f, 0.91f, 0.79f, 0.86f};

	private static float[][] makeStarPoints(float cx, float cy, float outer, float inner) {
		float[] xs = new float[10];
		float[] ys = new float[10];
		for (int i = 0; i < 10; i++) {
			double angle = Math.toRadians(-90 + i * 36);
			float r = (i % 2 == 0) ? outer : inner;
			xs[i] = (float) (cx + r * Math.cos(angle));
			ys[i] = (float) (cy + r * Math.sin(angle));
		}
		return new float[][]{xs, ys};
	}

	private static boolean shapeCircle(float x, float y, float cx, float cy, float r) {
		float dx = x - cx;
		float dy = y - cy;
		return dx * dx + dy * dy <= r * r;
	}

	private static boolean shapeRing(float x, float y, float cx, float cy, float r, float th) {
		float dx = x - cx;
		float dy = y - cy;
		float d = (float) Math.sqrt(dx * dx + dy * dy);
		return Math.abs(d - r) <= th / 2f;
	}

	private static boolean shapeLine(float x, float y, float x1, float y1, float x2, float y2, float th) {
		float vx = x2 - x1;
		float vy = y2 - y1;
		float wx = x - x1;
		float wy = y - y1;
		float len2 = vx * vx + vy * vy;
		float t = len2 == 0f ? 0f : MathHelper.clamp((wx * vx + wy * vy) / len2, 0f, 1f);
		float px = x1 + vx * t;
		float py = y1 + vy * t;
		float dx = x - px;
		float dy = y - py;
		return dx * dx + dy * dy <= (th / 2f) * (th / 2f);
	}

	private static boolean shapeRoundRect(float x, float y, float cx, float cy, float hx, float hy, float r) {
		float qx = Math.abs(x - cx) - (hx - r);
		float qy = Math.abs(y - cy) - (hy - r);
		float ox = Math.max(qx, 0f);
		float oy = Math.max(qy, 0f);
		return MathHelper.sqrt(ox * ox + oy * oy) + Math.min(Math.max(qx, qy), 0f) - r <= 0f;
	}

	private static boolean shapePoly(float x, float y, float[] xs, float[] ys) {
		boolean inside = false;
		int n = xs.length;
		for (int i = 0, j = n - 1; i < n; j = i++) {
			if (((ys[i] > y) != (ys[j] > y))
				&& (x < (xs[j] - xs[i]) * (y - ys[i]) / (ys[j] - ys[i]) + xs[i])) {
				inside = !inside;
			}
		}
		return inside;
	}

	private static boolean iconShape(Icon icon, float x, float y) {
		switch (icon) {
			case PERSON:
				return shapeCircle(x, y, 0.5f, 0.29f, 0.185f)
					|| shapeRoundRect(x, y, 0.5f, 0.83f, 0.36f, 0.24f, 0.22f);
			case CAPE:
				return shapeRoundRect(x, y, 0.5f, 0.18f, 0.33f, 0.095f, 0.08f)
					|| shapePoly(x, y, CAPE_X, CAPE_Y);
			case STAR:
				return shapePoly(x, y, STAR_POINTS[0], STAR_POINTS[1]);
			case SEARCH:
				return shapeRing(x, y, 0.44f, 0.43f, 0.255f, 0.10f)
					|| shapeLine(x, y, 0.62f, 0.62f, 0.88f, 0.88f, 0.105f);
			case CLOSE:
				return shapeLine(x, y, 0.25f, 0.25f, 0.75f, 0.75f, 0.105f)
					|| shapeLine(x, y, 0.75f, 0.25f, 0.25f, 0.75f, 0.105f);
			case PLUS:
				return shapeLine(x, y, 0.22f, 0.5f, 0.78f, 0.5f, 0.105f)
					|| shapeLine(x, y, 0.5f, 0.22f, 0.5f, 0.78f, 0.105f);
			case MINUS:
				return shapeLine(x, y, 0.22f, 0.5f, 0.78f, 0.5f, 0.105f);
			case TARGET:
				return shapeRing(x, y, 0.5f, 0.5f, 0.30f, 0.085f)
					|| shapeCircle(x, y, 0.5f, 0.5f, 0.095f);
			case CRESCENT:
				return shapeCircle(x, y, 0.5f, 0.5f, 0.40f) && !shapeCircle(x, y, 0.68f, 0.38f, 0.34f);
			case REFRESH: {
				float dx = x - 0.5f;
				float dy = y - 0.5f;
				float r = (float) Math.sqrt(dx * dx + dy * dy);
				float ang = (float) Math.toDegrees(Math.atan2(dy, dx));
				if (ang < 0f) {
					ang += 360f;
				}
				boolean arc = Math.abs(r - 0.27f) <= 0.0475f && ang >= 25f && ang <= 300f;
				float ax = 0.5f + 0.27f * (float) Math.cos(Math.toRadians(300));
				float ay = 0.5f + 0.27f * (float) Math.sin(Math.toRadians(300));
				float tx = 0.866f;
				float ty = 0.5f;
				float tipX = ax + tx * 0.16f;
				float tipY = ay + ty * 0.16f;
				float bx = ax - tx * 0.07f;
				float by = ay - ty * 0.07f;
				float nx = -0.5f * 0.14f;
				float ny = 0.866f * 0.14f;
				boolean head = shapePoly(x, y,
					new float[]{tipX, bx + nx, bx - nx},
					new float[]{tipY, by + ny, by - ny});
				return arc || head;
			}
			default:
				return false;
		}
	}

	@Override
	public void removed() {
		if (client != null) {
			for (Identifier id : roundMasks.values()) {
				client.getTextureManager().destroyTexture(id);
			}
			for (Identifier id : iconMasks.values()) {
				client.getTextureManager().destroyTexture(id);
			}
		}
		roundMasks.clear();
		iconMasks.clear();
		super.removed();
	}

	private void drawText(DrawContext context, String text, int x, int y, int color) {
		if (text == null || text.isEmpty()) {
			return;
		}
		context.drawText(textRenderer, text, x, y, color, false);
	}

	private void drawTextScaled(DrawContext context, String text, int x, int y, int color, float scale) {
		if (text == null || text.isEmpty()) {
			return;
		}
		context.getMatrices().pushMatrix();
		context.getMatrices().translate((float) x, (float) y);
		context.getMatrices().scale(scale, scale);
		context.drawText(textRenderer, text, 0, 0, color, false);
		context.getMatrices().popMatrix();
	}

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
