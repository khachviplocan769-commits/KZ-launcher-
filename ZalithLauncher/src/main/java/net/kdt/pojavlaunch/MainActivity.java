package net.kdt.pojavlaunch;

import static net.kdt.pojavlaunch.Tools.currentDisplayMetrics;
import static org.lwjgl.glfw.CallbackBridge.sendKeyPress;
import static org.lwjgl.glfw.CallbackBridge.windowHeight;
import static org.lwjgl.glfw.CallbackBridge.windowWidth;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.media.projection.MediaProjectionManager;
import android.os.Bundle;
import android.provider.Settings;
import android.os.IBinder;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.view.WindowManager;
import android.widget.CompoundButton;
import android.widget.SeekBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.movtery.anim.AnimPlayer;
import com.movtery.anim.animations.Animations;
import com.movtery.zalithlauncher.R;
import com.movtery.zalithlauncher.context.ContextExecutor;
import com.movtery.zalithlauncher.databinding.ActivityGameBinding;
import com.movtery.zalithlauncher.databinding.ViewControlMenuBinding;
import com.movtery.zalithlauncher.databinding.ViewGameMenuBinding;
import com.movtery.zalithlauncher.event.single.RefreshHotbarEvent;
import com.movtery.zalithlauncher.event.value.HotbarChangeEvent;
import com.movtery.zalithlauncher.feature.MCOptions;
import com.movtery.zalithlauncher.feature.ProfileLanguageSelector;
import com.movtery.zalithlauncher.feature.background.BackgroundManager;
import com.movtery.zalithlauncher.feature.background.BackgroundType;
import com.movtery.zalithlauncher.feature.log.Logging;
import com.movtery.zalithlauncher.feature.music.SpotifyMediaController;
import com.movtery.zalithlauncher.feature.recorder.KzScreenRecorderService;
import com.movtery.zalithlauncher.feature.version.Version;
import com.movtery.zalithlauncher.feature.version.VersionInfo;
import com.movtery.zalithlauncher.launch.LaunchGame;
import com.movtery.zalithlauncher.listener.SimpleTextWatcher;
import com.movtery.zalithlauncher.plugins.driver.DriverPluginManager;
import com.movtery.zalithlauncher.renderer.Renderers;
import com.movtery.zalithlauncher.setting.AllSettings;
import com.movtery.zalithlauncher.setting.AllStaticSettings;
import com.movtery.zalithlauncher.task.Task;
import com.movtery.zalithlauncher.task.TaskExecutors;
import com.movtery.zalithlauncher.ui.activity.BaseActivity;
import com.movtery.zalithlauncher.ui.dialog.KeyboardDialog;
import com.movtery.zalithlauncher.ui.dialog.SelectControlsDialog;
import com.movtery.zalithlauncher.ui.dialog.SelectMouseDialog;
import com.movtery.zalithlauncher.ui.fragment.settings.VideoSettingsFragment;
import com.movtery.zalithlauncher.ui.subassembly.adapter.ObjectSpinnerAdapter;
import com.movtery.zalithlauncher.ui.subassembly.hotbar.HotbarType;
import com.movtery.zalithlauncher.ui.subassembly.hotbar.HotbarUtils;
import com.movtery.zalithlauncher.ui.subassembly.menu.ControlMenu;
import com.movtery.zalithlauncher.ui.subassembly.menu.MenuUtils;
import com.movtery.zalithlauncher.ui.subassembly.view.GameMenuViewWrapper;
import com.movtery.zalithlauncher.utils.path.PathManager;
import com.movtery.zalithlauncher.utils.ZHTools;
import com.movtery.zalithlauncher.utils.anim.AnimUtils;
import com.movtery.zalithlauncher.utils.file.FileTools;
import com.movtery.zalithlauncher.utils.stringutils.StringUtils;
import com.skydoves.powerspinner.OnSpinnerItemSelectedListener;

import net.kdt.pojavlaunch.customcontrols.ControlButtonMenuListener;
import net.kdt.pojavlaunch.customcontrols.ControlLayout;
import net.kdt.pojavlaunch.customcontrols.CustomControls;
import net.kdt.pojavlaunch.customcontrols.EditorExitable;
import net.kdt.pojavlaunch.customcontrols.keyboard.LwjglCharSender;
import net.kdt.pojavlaunch.customcontrols.keyboard.TouchCharInput;
import net.kdt.pojavlaunch.customcontrols.mouse.GyroControl;
import net.kdt.pojavlaunch.prefs.LauncherPreferences;
import net.kdt.pojavlaunch.services.GameService;

import org.greenrobot.eventbus.EventBus;
import org.lwjgl.glfw.CallbackBridge;

import java.io.File;
import java.io.IOException;

public class MainActivity extends BaseActivity implements ControlButtonMenuListener, EditorExitable, ServiceConnection, ViewTreeObserver.OnGlobalLayoutListener {
    public static volatile ClipboardManager GLOBAL_CLIPBOARD;
    public static final String INTENT_VERSION = "intent_version";

    volatile public static boolean isInputStackCall;

    @SuppressLint("StaticFieldLeak")
    private static ActivityGameBinding binding = null;
    public static TouchCharInput touchCharInput;
    private GameMenuViewWrapper mGameMenuWrapper;
    private GyroControl mGyroControl;
    private KeyboardDialog keyboardDialog;

    private Version minecraftVersion;

    private ViewGameMenuBinding mGameMenuBinding;
    private android.widget.LinearLayout mKzAssistantActions;
    private android.widget.TextView mKzAssistantHeader;
    private android.widget.TextView mKzAssistantRecorderStatus;
    private android.view.View mKzAssistantPanel;
    private boolean mKzAssistantCollapsed = false;
    private final android.os.Handler mKzAssistantHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable mKzAssistantStatusTask = new Runnable() {
        @Override public void run() {
            if (mKzAssistantPanel == null) return;
            updateKzAssistantRecorderStatus();
            mKzAssistantHandler.postDelayed(this, 1000);
        }
    };

    private ViewControlMenuBinding mControlSettingsBinding;
    private MenuSettingsInitListener mMenuSettingsInitListener;
    boolean isInEditor;

    private SimpleTextWatcher mInputWatcher;
    private final AnimPlayer mInputPreviewAnim = new AnimPlayer();
    boolean isKeyboardVisible = false;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        minecraftVersion = getIntent().getParcelableExtra(INTENT_VERSION);
        if (minecraftVersion == null) throw new RuntimeException("The game version is not selected!");

        MCOptions.INSTANCE.setup(this, () -> minecraftVersion);
        if (AllSettings.getAutoSetGameLanguage().getValue()) {
            ProfileLanguageSelector.setGameLanguage(minecraftVersion, AllSettings.getGameLanguageOverridden().getValue());
        }

        Intent gameServiceIntent = new Intent(this, GameService.class);
        // Start the service a bit early
        ContextCompat.startForegroundService(this, gameServiceIntent);
        initLayout();
        CallbackBridge.addGrabListener(binding.mainTouchpad);
        CallbackBridge.addGrabListener(binding.mainGameRenderView);
        mGyroControl = new GyroControl(this);

        Window window = getWindow();
        // Enabling this on TextureView results in a broken white result
        if(AllSettings.getAlternateSurface().getValue()) window.setBackgroundDrawable(null);
        else window.setBackgroundDrawable(new ColorDrawable(Color.BLACK));

        // Set the sustained performance mode for available APIs
        window.setSustainedPerformanceMode(AllSettings.getSustainedPerformance().getValue());

        // 防止系统息屏
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        ControlLayout controlLayout = binding.mainControlLayout;
        mControlSettingsBinding = ViewControlMenuBinding.inflate(getLayoutInflater());
        new ControlMenu(this, this, mControlSettingsBinding, controlLayout, false);
        mControlSettingsBinding.saveAndExport.setVisibility(View.GONE);

        binding.mainControlLayout.setModifiable(false);

        //Now, attach to the service. The game will only start when this happens, to make sure that we know the right state.
        bindService(gameServiceIntent, this, 0);

        //初始化输入监听器，当输入法遮挡了游戏画面时，将设置这个监听器
        mInputWatcher = s -> binding.inputPreview.setText(s.toString().trim());
        getWindow().getDecorView().getViewTreeObserver().addOnGlobalLayoutListener(this);
    }

    protected void initLayout() {
        binding = ActivityGameBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mGameMenuWrapper = new GameMenuViewWrapper(this, v -> onClickedMenu(), true);
        touchCharInput = binding.mainTouchCharInput;

        BackgroundManager.setBackgroundImage(this, BackgroundType.IN_GAME, binding.backgroundView, null);

        keyboardDialog = new KeyboardDialog(this).setShowSpecialButtons(false);

        binding.mainControlLayout.setMenuListener(this);

        binding.mainDrawerOptions.setScrimColor(Color.TRANSPARENT);
        binding.mainDrawerOptions.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED);

        try {
            File latestLogFile = new File(PathManager.DIR_GAME_HOME, "latestlog.txt");
            if(!latestLogFile.exists() && !latestLogFile.createNewFile())
                throw new IOException("Failed to create a new log file");
            Logger.begin(latestLogFile.getAbsolutePath());
            // FIXME: is it safe for multi thread?
            GLOBAL_CLIPBOARD = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            binding.mainTouchCharInput.setCharacterSender(new LwjglCharSender());

            Logging.i("RdrDebug","__P_renderer=" + minecraftVersion.getRenderer());
            Renderers.INSTANCE.setCurrentRenderer(this, minecraftVersion.getRenderer(), false);
            DriverPluginManager.setDriverByName(minecraftVersion.getDriver());

            setTitle("Minecraft " + minecraftVersion.getVersionName());

            // Minecraft 1.13+
            JMinecraftVersionList.Version mVersionInfo = Tools.getVersionInfo(minecraftVersion);
            isInputStackCall = mVersionInfo.arguments != null;
            CallbackBridge.nativeSetUseInputStackQueue(isInputStackCall);

            Tools.getDisplayMetrics(this);
            windowWidth = Tools.getDisplayFriendlyRes(currentDisplayMetrics.widthPixels, 1f);
            windowHeight = Tools.getDisplayFriendlyRes(currentDisplayMetrics.heightPixels, 1f);

            // Menu
            mGameMenuBinding = ViewGameMenuBinding.inflate(getLayoutInflater());
            mMenuSettingsInitListener = new MenuSettingsInitListener(mGameMenuBinding);

            binding.mainNavigationView.removeAllViews();
            binding.mainNavigationView.addView(mGameMenuBinding.getRoot());

            binding.mainDrawerOptions.addDrawerListener(mMenuSettingsInitListener);
            binding.mainDrawerOptions.closeDrawers();

            binding.mainGameRenderView.setSurfaceReadyListener(() -> {
                try {
                    // Setup virtual mouse right before launching
                    if (AllSettings.getVirtualMouseStart().getValue()) {
                        binding.mainTouchpad.post(() -> binding.mainTouchpad.switchState());
                    }
                    LaunchGame.runGame(this, minecraftVersion, mVersionInfo);
                } catch (Throwable e) {
                    Tools.showErrorRemote(e);
                }
            });

            binding.mainGameRenderView.setOnRenderingStartedListener(() -> {
                //彻底清除背景图片，确保一些设备不再出现“半透明渲染”的问题
                BackgroundManager.clearBackgroundImage(binding.backgroundView);
                Logging.i("Rendering Game", "The game rendering has started, " +
                        "and the background image has been cleared to prevent certain issues from occurring.");
            });

            if (AllSettings.getEnableLogOutput().getValue()) binding.mainLoggerView.setVisibilityWithAnim(true);

            String mcInfo = "";
            VersionInfo versionInfo = minecraftVersion.getVersionInfo();
            if (versionInfo != null) {
                mcInfo = versionInfo.getInfoString();
            }
            String tipString = StringUtils.insertNewline(
                    binding.gameTip.getText(),
                    StringUtils.insertSpace(getString(R.string.game_tip_version), minecraftVersion.getVersionName())
            );
            if (!mcInfo.isEmpty()) {
                tipString = StringUtils.insertNewline(tipString, StringUtils.insertSpace(getString(R.string.game_tip_mc_info), mcInfo));
            }
            binding.gameTip.setText(tipString);
            AnimUtils.setVisibilityAnim(binding.gameTip, 1000, true, 300, new AnimUtils.AnimationListener() {
                @Override public void onStart() {}
                @Override public void onEnd() {
                    AnimUtils.setVisibilityAnim(binding.gameTip, 15000, false, 300, null);
                }
            });
        } catch (Throwable e) {
            Tools.showError(this, e, true);
        }
    }

    private void loadControls() {
        try {
            // Load keys
            binding.mainControlLayout.loadLayout(minecraftVersion.getControl());
        } catch(IOException e) {
            try {
                Logging.w("MainActivity", "Unable to load the control file, loading the default now", e);
                binding.mainControlLayout.loadLayout((String) null);
            } catch (IOException ioException) {
                Tools.showError(this, ioException);
            }
        } catch (Throwable th) {
            Tools.showError(this, th);
        }
        mGameMenuWrapper.setVisibility(!binding.mainControlLayout.hasMenuButton());
        binding.mainControlLayout.toggleControlVisible();
    }

    @Override
    public void onAttachedToWindow() {
        LauncherPreferences.computeNotchSize(this);
        loadControls();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshInGameRecorder();
        if (AllStaticSettings.enableGyro) mGyroControl.enable();
        CallbackBridge.nativeSetWindowAttrib(LwjglGlfwKeycode.GLFW_HOVERED, 1);
        refreshInGameSpotify();
    }

    private void refreshInGameSpotify() {
        if (mGameMenuBinding == null) return;

        boolean hasAccess = SpotifyMediaController.hasNotificationAccess(this);
        android.media.session.MediaController controller =
                SpotifyMediaController.getController(this);

        mGameMenuBinding.gameSpotifyTrackTitle.setText(
                SpotifyMediaController.getTitle(controller));
        mGameMenuBinding.gameSpotifyTrackArtist.setText(
                SpotifyMediaController.getArtist(controller));

        android.graphics.Bitmap artwork = SpotifyMediaController.getArtwork(controller);
        if (artwork != null) {
            mGameMenuBinding.gameSpotifyAlbumArt.setImageBitmap(artwork);
        } else {
            mGameMenuBinding.gameSpotifyAlbumArt.setImageResource(R.drawable.ic_minecraft);
        }

        mGameMenuBinding.gameSpotifyConnect.setText(
                hasAccess ? "Mở Spotify" : "Cấp quyền Spotify");
        mGameMenuBinding.gameSpotifyToggle.setText(
                SpotifyMediaController.isPlaying(controller) ? "Ⅱ" : "▶");

        boolean sessionAvailable = controller != null;
        mGameMenuBinding.gameSpotifyPrevious.setEnabled(sessionAvailable);
        mGameMenuBinding.gameSpotifyToggle.setEnabled(sessionAvailable);
        mGameMenuBinding.gameSpotifyNext.setEnabled(sessionAvailable);
    }

    private static final int REQUEST_KZ_SCREEN_CAPTURE = 7302;

    private void toggleInGameRecorder() {
        android.content.SharedPreferences prefs = getSharedPreferences(
                KzScreenRecorderService.PREFS, MODE_PRIVATE);
        boolean recording = prefs.getBoolean(KzScreenRecorderService.KEY_RECORDING, false);
        if (recording) {
            startService(new Intent(this, KzScreenRecorderService.class)
                    .setAction(KzScreenRecorderService.ACTION_STOP));
            mGameMenuBinding.gameKzRecorderToggle.setText("● BẮT ĐẦU QUAY MÀN HÌNH");
            mGameMenuBinding.gameKzRecorderStatus.setText("Đang lưu video...");
        } else {
            MediaProjectionManager manager =
                    (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
            startActivityForResult(manager.createScreenCaptureIntent(), REQUEST_KZ_SCREEN_CAPTURE);
        }
    }

    private void refreshInGameRecorder() {
        if (mGameMenuBinding == null) return;
        boolean recording = getSharedPreferences(KzScreenRecorderService.PREFS, MODE_PRIVATE)
                .getBoolean(KzScreenRecorderService.KEY_RECORDING, false);
        mGameMenuBinding.gameKzRecorderToggle.setText(
                recording ? "■ DỪNG & LƯU VIDEO" : "● BẮT ĐẦU QUAY MÀN HÌNH");
        mGameMenuBinding.gameKzRecorderStatus.setText(
                recording ? "KZ Screen Recorder • Đang quay" : "KZ Screen Recorder • Sẵn sàng");
    }

    private void captureInGameScreenshot() {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O) {
            Toast.makeText(this, "Chụp màn hình cần Android 8.0 trở lên.", Toast.LENGTH_LONG).show();
            return;
        }
        if (binding.mainDrawerOptions.isDrawerOpen(binding.mainNavigationView)) {
            binding.mainDrawerOptions.closeDrawer(binding.mainNavigationView);
        }
        View decor = getWindow().getDecorView();
        decor.postDelayed(() -> {
            int width = decor.getWidth();
            int height = decor.getHeight();
            if (width <= 0 || height <= 0) {
                Toast.makeText(this, "Không lấy được kích thước màn hình.", Toast.LENGTH_SHORT).show();
                return;
            }
            android.graphics.Bitmap bitmap = android.graphics.Bitmap.createBitmap(
                    width, height, android.graphics.Bitmap.Config.ARGB_8888);
            android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
            android.view.PixelCopy.request(getWindow(), bitmap, result -> {
                if (result != android.view.PixelCopy.SUCCESS) {
                    bitmap.recycle();
                    Toast.makeText(this, "Chụp ảnh thất bại (" + result + ").", Toast.LENGTH_LONG).show();
                    return;
                }
                java.io.File pictures = getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES);
                if (pictures == null) {
                    bitmap.recycle();
                    Toast.makeText(this, "Bộ nhớ ngoài không khả dụng.", Toast.LENGTH_SHORT).show();
                    return;
                }
                java.io.File folder = new java.io.File(pictures, "KZLauncher");
                if (!folder.exists() && !folder.mkdirs()) {
                    bitmap.recycle();
                    Toast.makeText(this, "Không tạo được thư mục ảnh.", Toast.LENGTH_SHORT).show();
                    return;
                }
                String name = "KZ_" + new java.text.SimpleDateFormat(
                        "yyyyMMdd_HHmmss", java.util.Locale.US).format(new java.util.Date()) + ".png";
                java.io.File output = new java.io.File(folder, name);
                try (java.io.FileOutputStream stream = new java.io.FileOutputStream(output)) {
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream);
                    stream.flush();
                    Toast.makeText(this, "Đã lưu ảnh: " + name, Toast.LENGTH_SHORT).show();
                } catch (java.io.IOException error) {
                    Toast.makeText(this, "Không lưu được ảnh: " + error.getMessage(), Toast.LENGTH_LONG).show();
                } finally {
                    bitmap.recycle();
                }
            }, handler);
        }, 350);
    }

    private void openKzMediaLibrary() {
        java.util.ArrayList<java.io.File> mediaFiles = new java.util.ArrayList<>();
        String[] directories = {
                android.os.Environment.DIRECTORY_PICTURES,
                android.os.Environment.DIRECTORY_MOVIES
        };
        for (String directory : directories) {
            java.io.File base = getExternalFilesDir(directory);
            if (base == null) continue;
            java.io.File folder = new java.io.File(base, "KZLauncher");
            java.io.File[] files = folder.listFiles(file -> file.isFile()
                    && (file.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".png")
                    || file.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".jpg")
                    || file.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".jpeg")
                    || file.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".mp4")));
            if (files != null) java.util.Collections.addAll(mediaFiles, files);
        }
        java.util.Collections.sort(mediaFiles,
                (first, second) -> Long.compare(second.lastModified(), first.lastModified()));
        if (mediaFiles.isEmpty()) {
            new android.app.AlertDialog.Builder(this)
                    .setTitle("KZ Media Library")
                    .setMessage("Chưa có ảnh hoặc video. Hãy chụp ảnh hoặc quay màn hình trước.")
                    .setPositiveButton("Đóng", null)
                    .show();
            return;
        }
        String[] labels = new String[mediaFiles.size()];
        for (int i = 0; i < mediaFiles.size(); i++) {
            java.io.File file = mediaFiles.get(i);
            String type = file.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".mp4")
                    ? "VIDEO" : "ẢNH";
            labels[i] = type + "  •  " + file.getName();
        }
        new android.app.AlertDialog.Builder(this)
                .setTitle("KZ Media Library (" + mediaFiles.size() + ")")
                .setItems(labels, (dialog, which) -> {
                    java.io.File selected = mediaFiles.get(which);
                    try {
                        android.net.Uri uri = androidx.core.content.FileProvider.getUriForFile(
                                this, getPackageName() + ".provider", selected);
                        String mime = selected.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".mp4")
                                ? "video/mp4" : "image/*";
                        Intent open = new Intent(Intent.ACTION_VIEW)
                                .setDataAndType(uri, mime)
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        startActivity(open);
                    } catch (Exception error) {
                        Toast.makeText(this, "Không mở được tệp: " + error.getMessage(), Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton("Đóng", null)
                .show();
    }


    private int kzDp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private android.widget.TextView createKzAssistantAction(String label, Runnable action) {
        android.widget.TextView button = new android.widget.TextView(this);
        button.setText(label);
        button.setTextColor(android.graphics.Color.WHITE);
        button.setTextSize(13);
        button.setGravity(android.view.Gravity.CENTER_VERTICAL);
        button.setPadding(kzDp(12), kzDp(10), kzDp(8), kzDp(10));
        android.graphics.drawable.GradientDrawable background = new android.graphics.drawable.GradientDrawable();
        background.setColor(android.graphics.Color.rgb(48, 43, 67));
        background.setCornerRadius(kzDp(9));
        button.setBackground(background);
        android.widget.LinearLayout.LayoutParams params = new android.widget.LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = kzDp(5);
        button.setLayoutParams(params);
        button.setOnClickListener(v -> action.run());
        return button;
    }

    private static final String KZ_ASSISTANT_PREFS = "kz_game_assistant";
    private static final String KZ_ASSISTANT_X = "panel_x";
    private static final String KZ_ASSISTANT_Y = "panel_y";

    private void removeKzGameAssistant() {
        if (mKzAssistantPanel != null) {
            android.view.ViewParent parent = mKzAssistantPanel.getParent();
            if (parent instanceof android.view.ViewGroup) {
                ((android.view.ViewGroup) parent).removeView(mKzAssistantPanel);
            }
            mKzAssistantHandler.removeCallbacks(mKzAssistantStatusTask);
            mKzAssistantPanel = null;
            mKzAssistantActions = null;
            mKzAssistantHeader = null;
            mKzAssistantRecorderStatus = null;
        }
    }

    private void saveKzAssistantPosition(android.widget.FrameLayout.LayoutParams params) {
        getSharedPreferences(KZ_ASSISTANT_PREFS, MODE_PRIVATE).edit()
                .putInt(KZ_ASSISTANT_X, params.leftMargin)
                .putInt(KZ_ASSISTANT_Y, params.topMargin)
                .apply();
    }

    private void clampKzAssistantPosition(android.widget.LinearLayout panel,
                                          android.widget.FrameLayout host,
                                          android.widget.FrameLayout.LayoutParams params) {
        int maxX = Math.max(0, host.getWidth() - panel.getWidth());
        int maxY = Math.max(0, host.getHeight() - panel.getHeight());
        params.leftMargin = Math.max(0, Math.min(maxX, params.leftMargin));
        params.topMargin = Math.max(0, Math.min(maxY, params.topMargin));
        panel.setLayoutParams(params);
    }

    private void setKzAssistantCollapsed(boolean collapsed) {
        if (mKzAssistantPanel == null || mKzAssistantActions == null || mKzAssistantHeader == null) return;
        mKzAssistantCollapsed = collapsed;
        mKzAssistantActions.setVisibility(collapsed ? android.view.View.GONE : android.view.View.VISIBLE);
        android.widget.LinearLayout panel = (android.widget.LinearLayout) mKzAssistantPanel;
        android.widget.LinearLayout header = (android.widget.LinearLayout) mKzAssistantHeader.getParent();
        android.widget.TextView quickRecord = (android.widget.TextView) header.getChildAt(1);
        quickRecord.setVisibility(android.view.View.VISIBLE);
        quickRecord.setText(collapsed
                ? (getSharedPreferences(KzScreenRecorderService.PREFS, MODE_PRIVATE)
                        .getBoolean(KzScreenRecorderService.KEY_RECORDING, false) ? "■" : "●")
                : "×");
        quickRecord.setTextSize(collapsed ? 15 : 22);
        quickRecord.setTextColor(collapsed
                && getSharedPreferences(KzScreenRecorderService.PREFS, MODE_PRIVATE)
                        .getBoolean(KzScreenRecorderService.KEY_RECORDING, false)
                ? android.graphics.Color.rgb(255, 90, 110) : android.graphics.Color.WHITE);
        android.widget.LinearLayout.LayoutParams quickParams =
                (android.widget.LinearLayout.LayoutParams) quickRecord.getLayoutParams();
        quickParams.width = kzDp(collapsed ? 24 : 32);
        quickRecord.setLayoutParams(quickParams);
        mKzAssistantHeader.setText(collapsed ? "✦" : "✦ KZ GAME ASSISTANT  ⋮");
        mKzAssistantHeader.setGravity(collapsed
                ? android.view.Gravity.CENTER : android.view.Gravity.CENTER_VERTICAL);
        header.setPadding(collapsed ? 0 : kzDp(8), collapsed ? 0 : kzDp(5),
                collapsed ? 0 : kzDp(4), collapsed ? 0 : kzDp(5));
        panel.setPadding(collapsed ? kzDp(4) : kzDp(8), collapsed ? kzDp(4) : kzDp(8),
                collapsed ? kzDp(4) : kzDp(8), collapsed ? kzDp(4) : kzDp(8));
        android.widget.FrameLayout.LayoutParams params =
                (android.widget.FrameLayout.LayoutParams) panel.getLayoutParams();
        params.width = collapsed ? kzDp(56) : kzDp(210);
        params.height = android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
        panel.setLayoutParams(params);
        panel.post(() -> {
            if (mKzAssistantPanel == panel) {
                clampKzAssistantPosition(panel, (android.widget.FrameLayout) panel.getParent(),
                        (android.widget.FrameLayout.LayoutParams) panel.getLayoutParams());
            }
        });
    }

    private void toggleKzGameAssistant() {
        if (mKzAssistantPanel != null) {
            removeKzGameAssistant();
            return;
        }

        android.widget.FrameLayout host = binding.contentFrame;
        android.widget.LinearLayout panel = new android.widget.LinearLayout(this);
        panel.setOrientation(android.widget.LinearLayout.VERTICAL);
        panel.setPadding(kzDp(8), kzDp(8), kzDp(8), kzDp(8));
        panel.setElevation(kzDp(12));
        android.graphics.drawable.GradientDrawable panelBg = new android.graphics.drawable.GradientDrawable();
        panelBg.setColor(android.graphics.Color.rgb(25, 22, 36));
        panelBg.setCornerRadius(kzDp(13));
        panelBg.setStroke(kzDp(1), android.graphics.Color.rgb(130, 85, 220));
        panel.setBackground(panelBg);

        android.widget.LinearLayout header = new android.widget.LinearLayout(this);
        header.setGravity(android.view.Gravity.CENTER_VERTICAL);
        header.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        header.setPadding(kzDp(8), kzDp(5), kzDp(4), kzDp(5));
        header.setBackgroundColor(android.graphics.Color.rgb(73, 48, 112));

        mKzAssistantHeader = new android.widget.TextView(this);
        mKzAssistantHeader.setText("✦ KZ GAME ASSISTANT  ⋮");
        mKzAssistantHeader.setTextColor(android.graphics.Color.WHITE);
        mKzAssistantHeader.setTextSize(12);
        mKzAssistantHeader.setTypeface(null, android.graphics.Typeface.BOLD);
        mKzAssistantHeader.setGravity(android.view.Gravity.CENTER_VERTICAL);
        header.addView(mKzAssistantHeader, new android.widget.LinearLayout.LayoutParams(0, kzDp(34), 1));

        android.widget.TextView close = new android.widget.TextView(this);
        close.setText("×");
        close.setTextColor(android.graphics.Color.WHITE);
        close.setTextSize(22);
        close.setGravity(android.view.Gravity.CENTER);
        header.addView(close, new android.widget.LinearLayout.LayoutParams(kzDp(32), kzDp(34)));
        close.setOnClickListener(v -> {
            if (mKzAssistantCollapsed) {
                toggleInGameRecorder();
                updateKzAssistantRecorderStatus();
            } else {
                removeKzGameAssistant();
            }
        });
        panel.addView(header);

        mKzAssistantActions = new android.widget.LinearLayout(this);
        mKzAssistantActions.setOrientation(android.widget.LinearLayout.VERTICAL);
        mKzAssistantRecorderStatus = new android.widget.TextView(this);
        mKzAssistantRecorderStatus.setTextColor(android.graphics.Color.rgb(205, 190, 230));
        mKzAssistantRecorderStatus.setTextSize(11);
        mKzAssistantRecorderStatus.setPadding(kzDp(10), kzDp(7), kzDp(8), kzDp(3));
        mKzAssistantActions.addView(mKzAssistantRecorderStatus);
        mKzAssistantActions.addView(createKzAssistantAction("▣  Chụp ảnh màn hình", this::captureInGameScreenshot));
        mKzAssistantActions.addView(createKzAssistantAction("●  Quay / dừng video", () -> {
            toggleInGameRecorder();
            updateKzAssistantRecorderStatus();
        }));
        mKzAssistantActions.addView(createKzAssistantAction("▤  Thông tin hiệu năng", this::showKzPerformanceInfo));
        mKzAssistantActions.addView(createKzAssistantAction("▶  Thư viện ảnh & video", this::openKzMediaLibrary));
        panel.addView(mKzAssistantActions);

        android.widget.FrameLayout.LayoutParams params = new android.widget.FrameLayout.LayoutParams(
                kzDp(210), android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                android.view.Gravity.TOP | android.view.Gravity.START);
        android.content.SharedPreferences assistantPrefs =
                getSharedPreferences(KZ_ASSISTANT_PREFS, MODE_PRIVATE);
        params.leftMargin = assistantPrefs.getInt(KZ_ASSISTANT_X, kzDp(12));
        params.topMargin = assistantPrefs.getInt(KZ_ASSISTANT_Y, kzDp(90));
        host.addView(panel, params);
        mKzAssistantPanel = panel;
        mKzAssistantCollapsed = false;
        updateKzAssistantRecorderStatus();
        mKzAssistantHandler.removeCallbacks(mKzAssistantStatusTask);
        mKzAssistantHandler.post(mKzAssistantStatusTask);
        panel.addOnLayoutChangeListener((view, left, top, right, bottom,
                                         oldLeft, oldTop, oldRight, oldBottom) -> {
            android.widget.FrameLayout.LayoutParams current =
                    (android.widget.FrameLayout.LayoutParams) panel.getLayoutParams();
            int maxX = Math.max(0, host.getWidth() - panel.getWidth());
            int maxY = Math.max(0, host.getHeight() - panel.getHeight());
            int safeX = Math.max(0, Math.min(maxX, current.leftMargin));
            int safeY = Math.max(0, Math.min(maxY, current.topMargin));
            if (safeX != current.leftMargin || safeY != current.topMargin) {
                current.leftMargin = safeX;
                current.topMargin = safeY;
                panel.setLayoutParams(current);
            }
        });
        panel.post(() -> {
            if (mKzAssistantPanel != panel) return;
            android.widget.FrameLayout.LayoutParams current =
                    (android.widget.FrameLayout.LayoutParams) panel.getLayoutParams();
            clampKzAssistantPosition(panel, host, current);
        });

        final float[] down = new float[2];
        final int[] origin = new int[2];
        final boolean[] dragged = new boolean[1];
        android.view.View.OnTouchListener assistantDragListener = (view, event) -> {
            android.widget.FrameLayout.LayoutParams lp =
                    (android.widget.FrameLayout.LayoutParams) panel.getLayoutParams();
            switch (event.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    down[0] = event.getRawX();
                    down[1] = event.getRawY();
                    origin[0] = lp.leftMargin;
                    origin[1] = lp.topMargin;
                    dragged[0] = false;
                    return true;
                case android.view.MotionEvent.ACTION_MOVE:
                    int dx = (int) (event.getRawX() - down[0]);
                    int dy = (int) (event.getRawY() - down[1]);
                    if (Math.abs(dx) + Math.abs(dy) > kzDp(5)) dragged[0] = true;
                    if (dragged[0]) {
                        int maxX = Math.max(0, host.getWidth() - panel.getWidth());
                        int maxY = Math.max(0, host.getHeight() - panel.getHeight());
                        lp.leftMargin = Math.max(0, Math.min(maxX, origin[0] + dx));
                        lp.topMargin = Math.max(0, Math.min(maxY, origin[1] + dy));
                        panel.setLayoutParams(lp);
                    }
                    return true;
                case android.view.MotionEvent.ACTION_UP:
                    if (!dragged[0]) {
                        setKzAssistantCollapsed(!mKzAssistantCollapsed);
                    } else {
                        saveKzAssistantPosition((android.widget.FrameLayout.LayoutParams) panel.getLayoutParams());
                    }
                    return true;
                case android.view.MotionEvent.ACTION_CANCEL:
                    return true;
            }
            return false;
        };
        // The title TextView receives touches before its parent; bind both so dragging
        // works from the visible title area in expanded and compact modes.
        header.setOnTouchListener(assistantDragListener);
        mKzAssistantHeader.setOnTouchListener(assistantDragListener);
    }

    private void updateKzAssistantRecorderStatus() {
        if (mKzAssistantRecorderStatus == null) return;
        android.content.SharedPreferences prefs =
                getSharedPreferences(KzScreenRecorderService.PREFS, MODE_PRIVATE);
        boolean recording = prefs.getBoolean(KzScreenRecorderService.KEY_RECORDING, false);
        if (mKzAssistantPanel != null && mKzAssistantCollapsed
                && mKzAssistantHeader != null && mKzAssistantHeader.getParent() instanceof android.widget.LinearLayout) {
            android.widget.LinearLayout header =
                    (android.widget.LinearLayout) mKzAssistantHeader.getParent();
            if (header.getChildCount() > 1 && header.getChildAt(1) instanceof android.widget.TextView) {
                android.widget.TextView quickRecord = (android.widget.TextView) header.getChildAt(1);
                quickRecord.setText(recording ? "■" : "●");
                quickRecord.setTextColor(recording
                        ? android.graphics.Color.rgb(255, 90, 110) : android.graphics.Color.WHITE);
                quickRecord.setContentDescription(recording
                        ? "Dừng và lưu quay màn hình" : "Bắt đầu quay màn hình");
            }
        }
        long startedAt = prefs.getLong(KzScreenRecorderService.KEY_STARTED_AT, 0L);
        if (recording && startedAt > 0L) {
            long seconds = Math.max(0L, (System.currentTimeMillis() - startedAt) / 1000L);
            mKzAssistantRecorderStatus.setText(String.format(java.util.Locale.getDefault(),
                    "● ĐANG QUAY  •  %02d:%02d", seconds / 60L, seconds % 60L));
            mKzAssistantRecorderStatus.setTextColor(android.graphics.Color.rgb(255, 115, 135));
        } else {
            mKzAssistantRecorderStatus.setText("○ TRÌNH QUAY ĐANG TẮT");
            mKzAssistantRecorderStatus.setTextColor(android.graphics.Color.rgb(205, 190, 230));
        }
    }

    private void showKzPerformanceInfo() {
        android.app.ActivityManager activityManager =
                (android.app.ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        android.app.ActivityManager.MemoryInfo memoryInfo = new android.app.ActivityManager.MemoryInfo();
        activityManager.getMemoryInfo(memoryInfo);
        Runtime runtime = Runtime.getRuntime();
        long heapUsed = runtime.totalMemory() - runtime.freeMemory();
        long heapMax = runtime.maxMemory();
        android.util.DisplayMetrics metrics = new android.util.DisplayMetrics();
        getWindowManager().getDefaultDisplay().getRealMetrics(metrics);
        String details = "RAM hệ thống còn trống: " + android.text.format.Formatter.formatFileSize(this, memoryInfo.availMem)
                + "\nRAM hệ thống: " + android.text.format.Formatter.formatFileSize(this, memoryInfo.totalMem)
                + "\nHeap launcher đang dùng: " + android.text.format.Formatter.formatFileSize(this, heapUsed)
                + " / " + android.text.format.Formatter.formatFileSize(this, heapMax)
                + "\nCPU logic: " + runtime.availableProcessors()
                + "\nĐộ phân giải màn hình: " + metrics.widthPixels + " × " + metrics.heightPixels
                + "\nAndroid: " + android.os.Build.VERSION.RELEASE;
        new android.app.AlertDialog.Builder(this)
                .setTitle("KZ Performance")
                .setMessage(details)
                .setPositiveButton("Làm mới", (dialog, which) -> showKzPerformanceInfo())
                .setNegativeButton("Đóng", null)
                .show();
    }

    private void openSpotifyFromGameMenu() {
        if (!SpotifyMediaController.hasNotificationAccess(this)) {
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
            return;
        }

        Intent spotifyIntent = getPackageManager().getLaunchIntentForPackage("com.spotify.music");
        if (spotifyIntent != null) {
            startActivity(spotifyIntent);
        } else {
            Toast.makeText(this, "Spotify chưa được cài đặt.", Toast.LENGTH_SHORT).show();
        }
        refreshInGameSpotify();
    }

    @Override
    protected void onPause() {
        mGyroControl.disable();
        if (CallbackBridge.isGrabbing()){
            sendKeyPress(LwjglGlfwKeycode.GLFW_KEY_ESCAPE);
        }
        CallbackBridge.nativeSetWindowAttrib(LwjglGlfwKeycode.GLFW_HOVERED, 0);
        super.onPause();
    }

    @Override
    protected void onStart() {
        super.onStart();
        CallbackBridge.nativeSetWindowAttrib(LwjglGlfwKeycode.GLFW_VISIBLE, 1);
    }

    @Override
    protected void onStop() {
        CallbackBridge.nativeSetWindowAttrib(LwjglGlfwKeycode.GLFW_VISIBLE, 0);
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mMenuSettingsInitListener.closeSpinner();
        CallbackBridge.removeGrabListener(binding.mainTouchpad);
        CallbackBridge.removeGrabListener(binding.mainGameRenderView);
        getWindow().getDecorView().getViewTreeObserver().removeOnGlobalLayoutListener(this);
        ContextExecutor.clearActivity();
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);

        mGyroControl.updateOrientation();
        Tools.updateWindowSize(this);
        binding.mainGameRenderView.refreshSize();
        runOnUiThread(() -> binding.mainControlLayout.refreshControlButtonPositions());
    }

    @Override
    protected void onPostResume() {
        super.onPostResume();
        TaskExecutors.getUIHandler().postDelayed(() -> binding.mainGameRenderView.refreshSize(), 500);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == 1 && resultCode == Activity.RESULT_OK) {
            try {
                binding.mainControlLayout.loadLayout((String) null);
            } catch (IOException e) {
                Logging.e("LoadLayout", Tools.printToString(e));
            }
        }
        if (requestCode == REQUEST_KZ_SCREEN_CAPTURE) {
            if (resultCode == Activity.RESULT_OK && data != null) {
                getSharedPreferences(KzScreenRecorderService.PREFS, MODE_PRIVATE).edit()
                        .putBoolean(KzScreenRecorderService.KEY_FLOATING_ENABLED, false).apply();
                Intent service = new Intent(this, KzScreenRecorderService.class)
                        .setAction(KzScreenRecorderService.ACTION_START)
                        .putExtra(KzScreenRecorderService.EXTRA_RESULT_CODE, resultCode)
                        .putExtra(KzScreenRecorderService.EXTRA_DATA, data);
                ContextCompat.startForegroundService(this, service);
                mGameMenuBinding.gameKzRecorderStatus.setText("Đang khởi động trình quay...");
                mGameMenuBinding.gameKzRecorderToggle.setText("■ DỪNG & LƯU VIDEO");
            } else {
                Toast.makeText(this, "Bạn chưa cấp quyền quay màn hình.", Toast.LENGTH_SHORT).show();
            }
            refreshInGameRecorder();
        }
    }

    @Override
    public boolean shouldIgnoreNotch() {
        return AllSettings.getIgnoreNotch().getValue();
    }

    @Override
    public void onGlobalLayout() {
        Rect rect = new Rect();
        View decorView = getWindow().getDecorView();
        decorView.getWindowVisibleDisplayFrame(rect);

        int screenHeight = decorView.getHeight();
        if (screenHeight * 2 / 3 > rect.bottom) {
            if (!isKeyboardVisible) {
                binding.mainTouchCharInput.addTextChangedListener(mInputWatcher);
                setInputPreview(true);
            }
            isKeyboardVisible = true;
        } else if (isKeyboardVisible) {
            binding.mainTouchCharInput.removeTextChangedListener(mInputWatcher);
            setInputPreview(false);
            isKeyboardVisible = false;
        }
    }

    //使用一个输入预览框来展示用户输入的内容
    private void setInputPreview(boolean show) {
        mInputPreviewAnim.clearEntries();
        mInputPreviewAnim.apply(new AnimPlayer.Entry(binding.inputPreviewLayout, show ? Animations.FadeIn : Animations.FadeOut))
                .setOnStart(() -> binding.inputPreviewLayout.setVisibility(View.VISIBLE))
                .setOnEnd(() -> binding.inputPreviewLayout.setVisibility(show ? View.VISIBLE : View.GONE))
                .start();
    }

    public static void toggleMouse(Context ctx) {
        if (CallbackBridge.isGrabbing()) return;

        if (binding != null) {
            Toast.makeText(ctx, binding.mainTouchpad.switchState()
                            ? R.string.control_mouseon : R.string.control_mouseoff,
                    Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if(isInEditor) {
            if(event.getKeyCode() == KeyEvent.KEYCODE_BACK) {
                if(event.getAction() == KeyEvent.ACTION_DOWN) binding.mainControlLayout.askToExit(this);
                return true;
            }
            return super.dispatchKeyEvent(event);
        }
        boolean handleEvent;
        if(!(handleEvent = binding.mainGameRenderView.processKeyEvent(event))) {
            if (event.getKeyCode() == KeyEvent.KEYCODE_BACK && !binding.mainTouchCharInput.isEnabled()) {
                if(event.getAction() != KeyEvent.ACTION_UP) return true; // We eat it anyway
                sendKeyPress(LwjglGlfwKeycode.GLFW_KEY_ESCAPE);
                return true;
            }
        }
        return handleEvent;
    }

    public static void switchKeyboardState() {
        if (binding != null) binding.mainTouchCharInput.switchKeyboardState();
    }

    private static void setUri(Context context, String input) {
        if(input.startsWith("file:")) {
            int truncLength = 5;
            if(input.startsWith("file://")) truncLength = 7;
            input = input.substring(truncLength);
            Logging.i("MainActivity", input);

            File inputFile = new File(input);
            FileTools.shareFile(context, inputFile);
            Logging.i("In-game Share File/Folder", "Start!");
        } else {
            ZHTools.openLink(context, input, "*/*");
        }
    }

    public static void openLink(String link) {
        Context ctx = binding.mainTouchpad.getContext(); // no more better way to obtain a context statically
        ((Activity)ctx).runOnUiThread(() -> {
            try {
                setUri(ctx, link);
            } catch (Throwable th) {
                Tools.showError(ctx, th);
            }
        });
    }

    public static void querySystemClipboard() {
        TaskExecutors.runInUIThread(()->{
            ClipData clipData = GLOBAL_CLIPBOARD.getPrimaryClip();
            if(clipData == null) {
                AWTInputBridge.nativeClipboardReceived(null, null);
                return;
            }
            ClipData.Item firstClipItem = clipData.getItemAt(0);
            //TODO: coerce to HTML if the clip item is styled
            CharSequence clipItemText = firstClipItem.getText();
            if(clipItemText == null) {
                AWTInputBridge.nativeClipboardReceived(null, null);
                return;
            }
            AWTInputBridge.nativeClipboardReceived(clipItemText.toString(), "plain");
        });
    }

    public static void putClipboardData(String data, String mimeType) {
        TaskExecutors.runInUIThread(()-> {
            ClipData clipData = null;
            switch(mimeType) {
                case "text/plain":
                    clipData = ClipData.newPlainText("AWT Paste", data);
                    break;
                case "text/html":
                    clipData = ClipData.newHtmlText("AWT Paste", data, data);
            }
            if(clipData != null) GLOBAL_CLIPBOARD.setPrimaryClip(clipData);
        });
    }

    @Override
    public void onClickedMenu() {
        DrawerLayout drawerLayout = binding.mainDrawerOptions;
        View navigationView = binding.mainNavigationView;

        boolean open = drawerLayout.isDrawerOpen(navigationView);
        if (open) drawerLayout.closeDrawer(navigationView);
        else drawerLayout.openDrawer(navigationView);

        navigationView.requestLayout();
    }

    @Override
    public void exitEditor() {
        try {
            MainActivity.binding.mainControlLayout.loadLayout((CustomControls)null);
            MainActivity.binding.mainControlLayout.setModifiable(false);
            System.gc();
            MainActivity.binding.mainControlLayout.loadLayout(minecraftVersion.getControl());
            mGameMenuWrapper.setVisibility(!binding.mainControlLayout.hasMenuButton());
        } catch (IOException e) {
            Tools.showError(this,e);
        }
        binding.mainNavigationView.removeAllViews();
        binding.mainNavigationView.addView(mGameMenuBinding.getRoot());
        isInEditor = false;
    }

    @Override
    public void onServiceConnected(ComponentName name, IBinder service) {
        binding.mainGameRenderView.start(GameService.isActive(), binding.mainTouchpad);
        GameService.setActive(true);
    }

    @Override
    public void onServiceDisconnected(ComponentName name) {

    }

    /*
     * Android 14 (or some devices, at least) seems to dispatch the the captured mouse events as trackball events
     * due to a bug(?) somewhere(????)
     */
    private boolean checkCaptureDispatchConditions(MotionEvent event) {
        int eventSource = event.getSource();
        // On my device, the mouse sends events as a relative mouse device.
        // Not comparing with == here because apparently `eventSource` is a mask that can
        // sometimes indicate multiple sources, like in the case of InputDevice.SOURCE_TOUCHPAD
        // (which is *also* an InputDevice.SOURCE_MOUSE when controlling a cursor)
        return (eventSource & InputDevice.SOURCE_MOUSE_RELATIVE) != 0 ||
                (eventSource & InputDevice.SOURCE_MOUSE) != 0;
    }

    @Override
    public boolean dispatchTrackballEvent(MotionEvent ev) {
        if(checkCaptureDispatchConditions(ev))
            return binding.mainGameRenderView.dispatchCapturedPointerEvent(ev);
        else return super.dispatchTrackballEvent(ev);
    }

    private class MenuSettingsInitListener implements View.OnClickListener, SeekBar.OnSeekBarChangeListener, CompoundButton.OnCheckedChangeListener, OnSpinnerItemSelectedListener<HotbarType>, DrawerLayout.DrawerListener {
        private final ViewGameMenuBinding binding;

        public MenuSettingsInitListener(ViewGameMenuBinding binding) {
            this.binding = binding;
            //初始化状态
            this.binding.hotbarWidth.setMax(currentDisplayMetrics.widthPixels / 2);
            this.binding.hotbarHeight.setMax(currentDisplayMetrics.heightPixels / 2);

            //初始化Seekbar的值
            MenuUtils.initSeekBarValue(this.binding.resolutionScaler, AllSettings.getResolutionRatio().getValue(), this.binding.resolutionScalerValue, "%");
            binding.resolutionScalerPreview.setText(VideoSettingsFragment.getResolutionRatioPreview(getResources(), AllSettings.getResolutionRatio().getValue()));
            MenuUtils.initSeekBarValue(this.binding.timeLongPressTrigger, AllSettings.getTimeLongPressTrigger().getValue(), this.binding.timeLongPressTriggerValue, "ms");
            MenuUtils.initSeekBarValue(this.binding.mouseSpeed, AllSettings.getMouseSpeed().getValue(), this.binding.mouseSpeedValue, "%");
            MenuUtils.initSeekBarValue(this.binding.gyroSensitivity, AllSettings.getGyroSensitivity().getValue(), this.binding.gyroSensitivityValue, "%");
            MenuUtils.initSeekBarValue(this.binding.hotbarHeight, AllSettings.getHotbarHeight().getValue().getValue(), this.binding.hotbarHeightValue, "px");
            MenuUtils.initSeekBarValue(this.binding.hotbarWidth, AllSettings.getHotbarWidth().getValue().getValue(), this.binding.hotbarWidthValue, "px");

            //初始化Switch的状态
            this.binding.openMemoryInfo.setChecked(AllSettings.getGameMenuShowMemory().getValue());
            this.binding.openFpsInfo.setChecked(AllSettings.getGameMenuShowFPS().getValue());
            this.binding.disableGestures.setChecked(AllSettings.getDisableGestures().getValue());
            this.binding.disableDoubleTap.setChecked(AllSettings.getDisableDoubleTap().getValue());
            this.binding.enableGyro.setChecked(AllSettings.getEnableGyro().getValue());
            this.binding.gyroInvertX.setChecked(AllSettings.getGyroInvertX().getValue());
            this.binding.gyroInvertY.setChecked(AllSettings.getGyroInvertY().getValue());

            refreshLayoutVisible(this.binding.timeLongPressTriggerLayout, !AllSettings.getDisableGestures().getValue());
            refreshLayoutVisible(this.binding.gyroLayout, AllSettings.getEnableGyro().getValue());

            //初始化点击事件
            this.binding.forceClose.setOnClickListener(this);
            this.binding.logOutput.setOnClickListener(this);
            this.binding.sendCustomKey.setOnClickListener(this);
            this.binding.openMemoryInfo.setOnCheckedChangeListener(this);
            this.binding.openMemoryInfoLayout.setOnClickListener(this);
            this.binding.openFpsInfo.setOnCheckedChangeListener(this);
            this.binding.openFpsInfoLayout.setOnClickListener(this);

            this.binding.gameSpotifyConnect.setOnClickListener(v -> openSpotifyFromGameMenu());
            this.binding.gameKzRecorderToggle.setOnClickListener(v -> toggleInGameRecorder());
            refreshInGameRecorder();
            this.binding.gameKzScreenshot.setOnClickListener(v -> captureInGameScreenshot());
            this.binding.gameKzMediaLibrary.setOnClickListener(v -> openKzMediaLibrary());
            this.binding.gameKzPerformance.setOnClickListener(v -> showKzPerformanceInfo());
            this.binding.gameKzAssistant.setOnClickListener(v -> {
                toggleKzGameAssistant();
                MainActivity.binding.mainDrawerOptions.closeDrawer(MainActivity.binding.mainNavigationView);
            });
            this.binding.gameSpotifyPrevious.setOnClickListener(v -> {
                SpotifyMediaController.previous(SpotifyMediaController.getController(MainActivity.this));
                refreshInGameSpotify();
            });
            this.binding.gameSpotifyToggle.setOnClickListener(v -> {
                SpotifyMediaController.toggle(SpotifyMediaController.getController(MainActivity.this));
                refreshInGameSpotify();
            });
            this.binding.gameSpotifyNext.setOnClickListener(v -> {
                SpotifyMediaController.next(SpotifyMediaController.getController(MainActivity.this));
                refreshInGameSpotify();
            });
            refreshInGameSpotify();

            this.binding.resolutionScaler.setOnSeekBarChangeListener(this);
            this.binding.resolutionScalerRemove.setOnClickListener(this);
            this.binding.resolutionScalerAdd.setOnClickListener(this);

            this.binding.disableGestures.setOnCheckedChangeListener(this);
            this.binding.disableGesturesLayout.setOnClickListener(this);

            this.binding.disableDoubleTap.setOnCheckedChangeListener(this);
            this.binding.disableDoubleTapLayout.setOnClickListener(this);

            this.binding.timeLongPressTrigger.setOnSeekBarChangeListener(this);
            this.binding.timeLongPressTriggerRemove.setOnClickListener(this);
            this.binding.timeLongPressTriggerAdd.setOnClickListener(this);

            this.binding.mouseSpeed.setOnSeekBarChangeListener(this);
            this.binding.mouseSpeedRemove.setOnClickListener(this);
            this.binding.mouseSpeedAdd.setOnClickListener(this);

            this.binding.customMouse.setOnClickListener(this);
            this.binding.replacementCustomcontrol.setOnClickListener(this);
            this.binding.editControl.setOnClickListener(this);

            this.binding.enableGyro.setOnCheckedChangeListener(this);
            this.binding.enableGyroLayout.setOnClickListener(this);

            this.binding.gyroSensitivity.setOnSeekBarChangeListener(this);
            this.binding.gyroSensitivityRemove.setOnClickListener(this);
            this.binding.gyroSensitivityAdd.setOnClickListener(this);

            this.binding.gyroInvertX.setOnCheckedChangeListener(this);
            this.binding.gyroInvertXLayout.setOnClickListener(this);

            this.binding.gyroInvertY.setOnCheckedChangeListener(this);
            this.binding.gyroInvertYLayout.setOnClickListener(this);

            ObjectSpinnerAdapter<HotbarType> hotbarTypeAdapter = new ObjectSpinnerAdapter<>(
                    this.binding.hotbarType,
                    hotbarType -> getString(hotbarType.getNameId())
            );
            hotbarTypeAdapter.setItems(HotbarType.getEntries());
            this.binding.hotbarType.setSpinnerAdapter(hotbarTypeAdapter);
            this.binding.hotbarType.setIsFocusable(true);
            this.binding.hotbarType.setOnSpinnerItemSelectedListener(this);
            this.binding.hotbarType.selectItemByIndex(HotbarUtils.getCurrentTypeIndex());

            this.binding.hotbarHeight.setOnSeekBarChangeListener(this);
            this.binding.hotbarHeightRemove.setOnClickListener(this);
            this.binding.hotbarHeightAdd.setOnClickListener(this);

            this.binding.hotbarWidth.setOnSeekBarChangeListener(this);
            this.binding.hotbarWidthRemove.setOnClickListener(this);
            this.binding.hotbarWidthAdd.setOnClickListener(this);
        }

        private void dialogSendCustomKey() {
            keyboardDialog.setOnMultiKeycodeSelectListener(selectedKeycodes -> {
                //模拟同时按下，同时松开按键
                Task.runTask(() -> {
                    selectedKeycodes.forEach(keycode -> sendKeyPress(keycode, true));
                    return null;
                }).ended(a -> {
                    try {
                        Thread.sleep(50);
                    } catch (InterruptedException ignore) {
                    }
                    selectedKeycodes.forEach(keycode -> sendKeyPress(keycode, false));
                }).execute();
            }).show();
        }

        private void sendKeyPress(int keycode, boolean isDown) {
            System.out.println("Test keycode: " + keycode);
            int lwjglKeycode = EfficientAndroidLWJGLKeycode.getValueByIndex(keycode);
            System.out.println("Test lwjglKeycode: " + lwjglKeycode);
            if (keycode >= LwjglGlfwKeycode.GLFW_KEY_UNKNOWN) {
                CallbackBridge.sendKeyPress(lwjglKeycode, CallbackBridge.getCurrentMods(), isDown);
                CallbackBridge.setModifiers(lwjglKeycode, isDown);
            }
        }

        private void replacementCustomControls() {
            SelectControlsDialog dialog = new SelectControlsDialog(MainActivity.this, file -> {
                try {
                    MainActivity.binding.mainControlLayout.loadLayout(file.getAbsolutePath());
                    //刷新：是否隐藏菜单按钮
                    mGameMenuWrapper.setVisibility(!MainActivity.binding.mainControlLayout.hasMenuButton());
                } catch (IOException ignored) {}
            });
            dialog.setTitleText(R.string.replacement_customcontrol);
            dialog.show();
        }

        private void openCustomControls() {
            MainActivity.binding.mainControlLayout.setModifiable(true);
            MainActivity.binding.mainNavigationView.removeAllViews();
            MainActivity.binding.mainNavigationView.addView(mControlSettingsBinding.getRoot());
            mGameMenuWrapper.setVisibility(true);
            isInEditor = true;
        }

        @Override public void onClick(View v) {
            if (v == binding.forceClose) ZHTools.dialogForceClose(MainActivity.this);
            else if (v == binding.logOutput) MainActivity.binding.mainLoggerView.toggleViewWithAnim();
            else if (v == binding.sendCustomKey) dialogSendCustomKey();
            else if (v == binding.openMemoryInfoLayout) MenuUtils.toggleSwitchState(binding.openMemoryInfo);
            else if (v == binding.openFpsInfoLayout) MenuUtils.toggleSwitchState(binding.openFpsInfo);
            else if (v == binding.resolutionScalerRemove) MenuUtils.adjustSeekbar(binding.resolutionScaler, -1);
            else if (v == binding.resolutionScalerAdd) MenuUtils.adjustSeekbar(binding.resolutionScaler, 1);
            else if (v == binding.disableGesturesLayout) MenuUtils.toggleSwitchState(binding.disableGestures);
            else if (v == binding.disableDoubleTapLayout) MenuUtils.toggleSwitchState(binding.disableDoubleTap);
            else if (v == binding.timeLongPressTriggerRemove) MenuUtils.adjustSeekbar(binding.timeLongPressTrigger, -1);
            else if (v == binding.timeLongPressTriggerAdd) MenuUtils.adjustSeekbar(binding.timeLongPressTrigger, 1);
            else if (v == binding.mouseSpeedRemove) MenuUtils.adjustSeekbar(binding.mouseSpeed, -1);
            else if (v == binding.mouseSpeedAdd) MenuUtils.adjustSeekbar(binding.mouseSpeed, 1);
            else if (v == binding.customMouse) new SelectMouseDialog(MainActivity.this, () -> MainActivity.binding.mainTouchpad.updateMouseDrawable()).show();
            else if (v == binding.replacementCustomcontrol) replacementCustomControls();
            else if (v == binding.editControl) openCustomControls();
            else if (v == binding.enableGyroLayout) MenuUtils.toggleSwitchState(binding.enableGyro);
            else if (v == binding.gyroSensitivityRemove) MenuUtils.adjustSeekbar(binding.gyroSensitivity, -1);
            else if (v == binding.gyroSensitivityAdd) MenuUtils.adjustSeekbar(binding.gyroSensitivity, 1);
            else if (v == binding.gyroInvertXLayout) MenuUtils.toggleSwitchState(binding.gyroInvertX);
            else if (v == binding.gyroInvertYLayout) MenuUtils.toggleSwitchState(binding.gyroInvertY);
            else if (v == binding.hotbarWidthRemove) MenuUtils.adjustSeekbar(binding.hotbarWidth, -1);
            else if (v == binding.hotbarWidthAdd) MenuUtils.adjustSeekbar(binding.hotbarWidth, 1);
            else if (v == binding.hotbarHeightRemove) MenuUtils.adjustSeekbar(binding.hotbarHeight, -1);
            else if (v == binding.hotbarHeightAdd) MenuUtils.adjustSeekbar(binding.hotbarHeight, 1);
        }

        @Override
        @SuppressLint("SetTextI18n")
        public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
            updateSeekbarValue(s, !fromUser);
        }
        @Override public void onStartTrackingTouch(SeekBar s) {}
        @Override public void onStopTrackingTouch(SeekBar s) {
            updateSeekbarValue(s, true);
        }

        private void updateSeekbarValue(SeekBar seekbar, boolean saveValue) {
            int progress = seekbar == null ? 0 : seekbar.getProgress();

            if (seekbar == binding.resolutionScaler) {
                if (saveValue) AllSettings.getResolutionRatio().put(progress).save();

                MenuUtils.updateSeekbarValue(progress, binding.resolutionScalerValue, "%");
                binding.resolutionScalerPreview.setText(VideoSettingsFragment.getResolutionRatioPreview(getResources(), progress));

                AllStaticSettings.scaleFactor = progress / 100f;
                MainActivity.binding.mainGameRenderView.refreshSize();
            } else if (seekbar == binding.timeLongPressTrigger) {
                if (saveValue) AllSettings.getTimeLongPressTrigger().put(progress).save();

                MenuUtils.updateSeekbarValue(progress, binding.timeLongPressTriggerValue, "ms");
                AllStaticSettings.timeLongPressTrigger = progress;
            } else if (seekbar == binding.mouseSpeed) {
                if (saveValue) AllSettings.getMouseSpeed().put(progress).save();

                MenuUtils.updateSeekbarValue(progress, binding.mouseSpeedValue, "%");
            } else if (seekbar == binding.gyroSensitivity) {
                if (saveValue) AllSettings.getGyroSensitivity().put(progress).save();

                MenuUtils.updateSeekbarValue(progress, binding.gyroSensitivityValue, "%");
                AllStaticSettings.gyroSensitivity = progress;
            } else if (seekbar == binding.hotbarWidth) {
                if (saveValue) AllSettings.getHotbarWidth().getValue().put(progress).save();

                MenuUtils.updateSeekbarValue(progress, binding.hotbarWidthValue, "px");
                EventBus.getDefault().post(new HotbarChangeEvent(progress, binding.hotbarHeight.getProgress()));
            } else if (seekbar == binding.hotbarHeight) {
                if (saveValue) AllSettings.getHotbarHeight().getValue().put(progress).save();

                MenuUtils.updateSeekbarValue(progress, binding.hotbarHeightValue, "px");
                EventBus.getDefault().post(new HotbarChangeEvent(binding.hotbarWidth.getProgress(), progress));
            }
        }

        @Override public void onCheckedChanged(CompoundButton v, boolean isChecked) {
            if (v == binding.openMemoryInfo) {
                AllSettings.getGameMenuShowMemory().put(isChecked).save();
                mGameMenuWrapper.refreshSettingsState();
            } else if (v == binding.openFpsInfo) {
                AllSettings.getGameMenuShowFPS().put(isChecked).save();
                mGameMenuWrapper.refreshSettingsState();
            } else if (v == binding.disableGestures) {
                refreshLayoutVisible(binding.timeLongPressTriggerLayout, !isChecked);
                AllSettings.getDisableGestures().put(isChecked).save();
            } else if (v == binding.disableDoubleTap) {
                AllSettings.getDisableDoubleTap().put(isChecked).save();
                AllStaticSettings.disableDoubleTap = isChecked;
            } else if (v == binding.enableGyro) {
                refreshLayoutVisible(binding.gyroLayout, isChecked);
                AllSettings.getEnableGyro().put(isChecked).save();
                //刷新陀螺仪的启用状态
                AllStaticSettings.enableGyro = isChecked;
                mGyroControl.updateOrientation();
                if (isChecked) mGyroControl.enable();
                else mGyroControl.disable();
            } else if (v == binding.gyroInvertX) {
                AllSettings.getGyroInvertX().put(isChecked).save();
                AllStaticSettings.gyroInvertX = isChecked;
            } else if (v == binding.gyroInvertY) {
                AllSettings.getGyroInvertY().put(isChecked).save();
                AllStaticSettings.gyroInvertY = isChecked;
            }
        }

        /**
         * 刷新View的可见状态
         */
        private void refreshLayoutVisible(View view, boolean visible) {
            view.setVisibility(visible ? View.VISIBLE : View.GONE);
        }

        @Override public void onItemSelected(int i, @Nullable HotbarType t, int i1, HotbarType t1) {
            if (t1 == HotbarType.AUTO) {
                binding.hotbarWidthLayout.setVisibility(View.GONE);
                binding.hotbarHeightLayout.setVisibility(View.GONE);
            } else if (t1 == HotbarType.MANUALLY) {
                binding.hotbarWidthLayout.setVisibility(View.VISIBLE);
                binding.hotbarHeightLayout.setVisibility(View.VISIBLE);
                binding.hotbarWidth.setProgress(AllSettings.getHotbarWidth().getValue().getValue());
                binding.hotbarHeight.setProgress(AllSettings.getHotbarHeight().getValue().getValue());
            }

            AllSettings.getHotbarType().put(t1.getValueName()).save();
            EventBus.getDefault().post(new RefreshHotbarEvent());
        }
        @Override public void onDrawerSlide(@NonNull View drawerView, float slideOffset) {}
        @Override public void onDrawerOpened(@NonNull View drawerView) {
            refreshInGameSpotify();
        }
        @Override public void onDrawerClosed(@NonNull View drawerView) {}
        @Override public void onDrawerStateChanged(int newState) {
            //需要在菜单状态改变的时候，关闭Hotbar类型的Spinner，这个库并没有自动关闭的功能，所以需要这么做
            //关掉！关掉！一定要关掉！
            closeSpinner();
        }

        public void closeSpinner() {
            binding.hotbarType.dismiss();
        }
    }
}
