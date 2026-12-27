package net.kdt.pojavlaunch.fragments;

import static com.movtery.zalithlauncher.event.single.RefreshVersionsEvent.MODE.END;

import android.os.Bundle;
import android.content.Intent;
import android.provider.Settings;
import android.media.session.MediaController;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.movtery.anim.AnimPlayer;
import com.movtery.anim.animations.Animations;
import com.movtery.zalithlauncher.InfoCenter;
import com.movtery.zalithlauncher.R;
import com.movtery.zalithlauncher.databinding.FragmentLauncherBinding;
import com.movtery.zalithlauncher.event.single.AccountUpdateEvent;
import com.movtery.zalithlauncher.event.single.LaunchGameEvent;
import com.movtery.zalithlauncher.event.single.RefreshVersionsEvent;
import com.movtery.zalithlauncher.feature.music.SpotifyMediaController;
import com.movtery.zalithlauncher.ui.compose.KzHomeHeader;
import com.movtery.zalithlauncher.ui.compose.KzAccountCard;
import com.movtery.zalithlauncher.ui.compose.KzLaunchButton;
import com.movtery.zalithlauncher.ui.compose.KzQuickActions;
import com.movtery.zalithlauncher.feature.recorder.KzRecorderActivity;
import com.movtery.zalithlauncher.ui.compose.KzProfileButton;
import com.movtery.zalithlauncher.ui.compose.KzSpotifyCard;
import com.movtery.zalithlauncher.ui.compose.KzVersionSelector;
import com.movtery.zalithlauncher.feature.version.Version;
import com.movtery.zalithlauncher.feature.version.utils.VersionIconUtils;
import com.movtery.zalithlauncher.feature.version.VersionInfo;
import com.movtery.zalithlauncher.feature.version.VersionsManager;
import com.movtery.zalithlauncher.task.TaskExecutors;
import com.movtery.zalithlauncher.ui.fragment.AboutFragment;
import com.movtery.zalithlauncher.ui.fragment.ControlButtonFragment;
import com.movtery.zalithlauncher.ui.fragment.FilesFragment;
import com.movtery.zalithlauncher.ui.fragment.FragmentWithAnim;
import com.movtery.zalithlauncher.ui.fragment.VersionManagerFragment;
import com.movtery.zalithlauncher.ui.fragment.VersionsListFragment;
import com.movtery.zalithlauncher.feature.accounts.AccountsManager;
import com.movtery.zalithlauncher.ui.fragment.AccountFragment;
import com.movtery.zalithlauncher.utils.path.PathManager;
import com.movtery.zalithlauncher.utils.ZHTools;
import com.movtery.zalithlauncher.utils.anim.ViewAnimUtils;

import net.kdt.pojavlaunch.Tools;
import net.kdt.pojavlaunch.progresskeeper.ProgressKeeper;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

public class MainMenuFragment extends FragmentWithAnim {
    public static final String TAG = "MainMenuFragment";
    private FragmentLauncherBinding binding;

    public MainMenuFragment() {
        super(R.layout.fragment_launcher);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentLauncherBinding.inflate(getLayoutInflater());
        KzHomeHeader.install(binding.kzHomeHeader);
        KzVersionSelector.install(binding.versionContent);
        KzProfileButton.install(binding.managerProfileButton);
        KzAccountCard.install(
                binding.viewAccount,
                () -> ZHTools.swapFragmentWithAnim(this, AccountFragment.class, AccountFragment.TAG, null)
        );
        refreshAccountCard();
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        KzQuickActions.install(
                binding.homeQuickActions,
                () -> ZHTools.swapFragmentWithAnim(this, AboutFragment.class, AboutFragment.TAG, null),
                () -> ZHTools.swapFragmentWithAnim(this, ControlButtonFragment.class, ControlButtonFragment.TAG, null),
                () -> {
                    Bundle bundle = new Bundle();
                    bundle.putString(FilesFragment.BUNDLE_LIST_PATH, PathManager.DIR_GAME_HOME);
                    ZHTools.swapFragmentWithAnim(this, FilesFragment.class, FilesFragment.TAG, bundle);
                },
                () -> runInstallerWithConfirmation(false),
                () -> runInstallerWithConfirmation(true),
                () -> ZHTools.shareLogs(requireActivity()),
                () -> startActivity(new Intent(requireActivity(), KzRecorderActivity.class))
        );

        binding.version.setOnClickListener(v -> {
            if (!isTaskRunning()) {
                ZHTools.swapFragmentWithAnim(this, VersionsListFragment.class, VersionsListFragment.TAG, null);
            } else {
                ViewAnimUtils.setViewAnim(binding.version, Animations.Shake);
                TaskExecutors.runInUIThread(() -> Toast.makeText(requireContext(), R.string.version_manager_task_in_progress, Toast.LENGTH_SHORT).show());
            }
        });
        binding.managerProfileButton.setOnClickListener(v -> {
            if (!isTaskRunning()) {
                ViewAnimUtils.setViewAnim(binding.managerProfileButton, Animations.Pulse);
                ZHTools.swapFragmentWithAnim(this, VersionManagerFragment.class, VersionManagerFragment.TAG, null);
            } else {
                ViewAnimUtils.setViewAnim(binding.managerProfileButton, Animations.Shake);
                TaskExecutors.runInUIThread(() -> Toast.makeText(requireContext(), R.string.version_manager_task_in_progress, Toast.LENGTH_SHORT).show());
            }
        });

        KzLaunchButton.install(
                binding.playButton,
                getString(R.string.main_launch),
                () -> EventBus.getDefault().post(new LaunchGameEvent())
        );

        KzSpotifyCard.install(
                binding.spotifyPlayerCard,
                () -> {
                    if (!SpotifyMediaController.hasNotificationAccess(requireContext())) {
                        startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
                    } else {
                        Intent spotify = requireActivity().getPackageManager()
                                .getLaunchIntentForPackage("com.spotify.music");
                        if (spotify != null) startActivity(spotify);
                        refreshSpotifyPlayer();
                    }
                },
                () -> {
                    SpotifyMediaController.previous(SpotifyMediaController.getController(requireContext()));
                    refreshSpotifyPlayer();
                },
                () -> {
                    SpotifyMediaController.toggle(SpotifyMediaController.getController(requireContext()));
                    refreshSpotifyPlayer();
                },
                () -> {
                    SpotifyMediaController.next(SpotifyMediaController.getController(requireContext()));
                    refreshSpotifyPlayer();
                }
        );
        refreshSpotifyPlayer();

        refreshCurrentVersion();
    }

    private void refreshSpotifyPlayer() {
        if (binding == null || getContext() == null) return;
        boolean hasAccess = SpotifyMediaController.hasNotificationAccess(requireContext());
        MediaController controller = SpotifyMediaController.getController(requireContext());
        KzSpotifyCard.update(
                SpotifyMediaController.getTitle(controller),
                SpotifyMediaController.getArtist(controller),
                SpotifyMediaController.getArtwork(controller),
                hasAccess,
                SpotifyMediaController.isPlaying(controller)
        );
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshSpotifyPlayer();
    }

    private void refreshCurrentVersion() {
        Version version = VersionsManager.INSTANCE.getCurrentVersion();

        if (version != null) {
            VersionInfo versionInfo = version.getVersionInfo();
            KzVersionSelector.update(
                    version.getVersionName(),
                    versionInfo != null ? versionInfo.getInfoString() : null
            );
            new VersionIconUtils(version).start(binding.versionIcon);
            binding.managerProfileButton.setVisibility(View.VISIBLE);
        } else {
            KzVersionSelector.update(getString(R.string.version_no_versions), null);
            binding.versionIcon.setImageResource(R.drawable.ic_minecraft);
            binding.managerProfileButton.setVisibility(View.GONE);
        }
    }

    @Subscribe()
    public void event(RefreshVersionsEvent event) {
        if (event.getMode() == END) {
            TaskExecutors.runInUIThread(this::refreshCurrentVersion);
        }
    }

    private void refreshAccountCard() {
        if (binding != null && getContext() != null) {
            KzAccountCard.update(requireContext(), AccountsManager.INSTANCE.getCurrentAccount());
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void event(AccountUpdateEvent event) {
        refreshAccountCard();
    }

    @Override
    public void onStart() {
        super.onStart();
        EventBus.getDefault().register(this);
    }

    @Override
    public void onStop() {
        super.onStop();
        EventBus.getDefault().unregister(this);
    }

    private void runInstallerWithConfirmation(boolean isCustomArgs) {
        if (ProgressKeeper.getTaskCount() == 0)
            Tools.installMod(requireActivity(), isCustomArgs);
        else
            Toast.makeText(requireContext(), R.string.tasks_ongoing, Toast.LENGTH_LONG).show();
    }

    @Override
    public void slideIn(AnimPlayer animPlayer) {
        animPlayer.apply(new AnimPlayer.Entry(binding.playLayout, Animations.BounceInLeft))
                .apply(new AnimPlayer.Entry(binding.playButtonsLayout, Animations.BounceEnlarge));
    }

    @Override
    public void slideOut(AnimPlayer animPlayer) {
        animPlayer.apply(new AnimPlayer.Entry(binding.playLayout, Animations.FadeOutRight))
                .apply(new AnimPlayer.Entry(binding.playButtonsLayout, Animations.BounceShrink));
    }
}
