package com.movtery.zalithlauncher.ui.fragment.download.resource

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.gson.JsonArray
import com.movtery.anim.AnimPlayer
import com.movtery.anim.animations.Animations
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.databinding.FragmentDownloadResourceBinding
import com.movtery.zalithlauncher.databinding.ItemDownloadInfoBinding
import com.movtery.zalithlauncher.feature.download.install.InstallHelper
import com.movtery.zalithlauncher.feature.download.item.VersionItem
import com.movtery.zalithlauncher.feature.download.enums.VersionType
import com.movtery.zalithlauncher.feature.download.platform.AbstractPlatformHelper.Companion.getModsPath
import com.movtery.zalithlauncher.task.Task
import com.movtery.zalithlauncher.task.TaskExecutors
import com.movtery.zalithlauncher.ui.fragment.FragmentWithAnim
import com.movtery.zalithlauncher.utils.file.FileTools
import net.kdt.pojavlaunch.Tools
import net.kdt.pojavlaunch.modloaders.modpacks.api.ApiHandler
import com.kdt.mcgui.ProgressLayout
import java.io.File
import java.util.Date

/**
 * Curated Minecraft client catalogue backed by each project's official GitHub Releases API.
 * Only real .jar release assets are offered for direct installation. Projects without
 * GitHub release assets link to their official download page instead of fabricating a file.
 */
class ClientDownloadFragment :
    FragmentWithAnim(R.layout.fragment_download_resource) {

    private lateinit var binding: FragmentDownloadResourceBinding
    private val projects = mutableListOf<ClientProject>()
    private lateinit var adapter: ClientAdapter
    private var loading = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentDownloadResourceBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        adapter = ClientAdapter()
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        // Client catalogue has its own GitHub release/version flow, not generic mod filters.
        binding.searchTitle.text = getString(R.string.download_classify_client)
        binding.installButton.visibility = View.GONE
        binding.mcVersionLayout.visibility = View.GONE
        binding.platformLayout.visibility = View.GONE
        binding.sortLayout.visibility = View.GONE
        binding.categoryLayout.visibility = View.GONE
        binding.modloaderLayout.visibility = View.GONE
        binding.reset.visibility = View.GONE
        binding.nameEdit.hint = getString(R.string.download_classify_client)
        binding.searchView.setOnClickListener { filterProjects() }
        binding.nameEdit.doAfterTextChanged { filterProjects() }
        binding.nameEdit.setOnEditorActionListener { _, _, _ ->
            filterProjects()
            binding.nameEdit.clearFocus()
            false
        }
        binding.returnButton.setOnClickListener {
            com.movtery.zalithlauncher.utils.ZHTools.onBackPressed(requireActivity())
        }
        binding.statusText.text = getString(R.string.generic_loading)
        binding.statusText.visibility = View.VISIBLE
        loadCatalog()
    }

    private fun loadCatalog() {
        if (loading || projects.isNotEmpty()) return
        loading = true
        Task.runTask {
            val api = ApiHandler("https://api.github.com")
            CLIENTS.map { definition ->
                val releases = definition.repository?.let { repository ->
                    runCatching {
                        api.get("repos/$repository/releases?per_page=10", JsonArray::class.java)
                            ?.let(::parseReleases).orEmpty()
                    }.getOrElse { emptyList() }
                }.orEmpty()
                definition.toProject(releases)
            }
        }.ended(TaskExecutors.getAndroidUI()) { result ->
            loading = false
            if (!isAdded || view == null) return@ended
            projects.clear()
            projects.addAll(result.orEmpty())
            filterProjects()
            if (projects.isEmpty()) showStatus(getString(R.string.download_search_no_result))
        }.onThrowable { error ->
            loading = false
            Tools.showErrorRemote(error)
            TaskExecutors.runInUIThread {
                if (isAdded && view != null) {
                    showStatus(getString(R.string.download_search_failed))
                }
            }
        }.execute()
    }

    private fun parseReleases(array: JsonArray): List<ClientRelease> {
        return array.mapNotNull { element ->
            runCatching {
                val release = element.asJsonObject
                val tag = release.get("tag_name")?.asString ?: return@runCatching null
                val assets = release.getAsJsonArray("assets")?.mapNotNull { assetElement ->
                    runCatching {
                        val asset = assetElement.asJsonObject
                        val name = asset.get("name")?.asString ?: return@runCatching null
                        val url = asset.get("browser_download_url")?.asString ?: return@runCatching null
                        if (!isInstallableClientJar(name, url)) return@runCatching null
                        ClientAsset(name, url)
                    }.getOrNull()
                }.orEmpty()
                ClientRelease(tag, assets, release.get("html_url")?.asString)
            }.getOrNull()
        }
    }

    /**
     * Do not offer source archives, development builds or injector sidecars as game clients.
     * Release metadata is external input, so only accept HTTPS GitHub release asset URLs.
     */
    private fun isInstallableClientJar(fileName: String, downloadUrl: String): Boolean {
        if (!fileName.endsWith(".jar", ignoreCase = true)) return false

        val normalizedName = fileName.lowercase()
        val excludedSuffixes = listOf(
            "-sources.jar",
            "-source.jar",
            "-javadoc.jar",
            "-tests.jar",
            "-test.jar",
            "-dev.jar"
        )
        if (excludedSuffixes.any(normalizedName::endsWith)) return false
        if (listOf("inject", "installer", "sources", "javadoc").any(normalizedName::contains)) {
            return false
        }

        val uri = runCatching { Uri.parse(downloadUrl) }.getOrNull() ?: return false
        val host = uri.host?.lowercase() ?: return false
        return uri.scheme.equals("https", ignoreCase = true) &&
            (host == "github.com" || host == "objects.githubusercontent.com" ||
                host.endsWith(".githubusercontent.com"))
    }

    private fun filterProjects() {
        if (!::adapter.isInitialized) return
        val query = binding.nameEdit.text?.toString()?.trim().orEmpty()
        val filtered = projects.filter {
            query.isBlank() ||
                it.name.contains(query, true) ||
                it.repository?.contains(query, true) == true ||
                it.supportedVersions.contains(query, true) ||
                it.description.contains(query, true)
        }
        adapter.submit(filtered)
        showStatus(if (filtered.isEmpty() && !loading) getString(R.string.download_search_no_result) else null)
    }

    private fun showStatus(message: String? = null) {
        binding.statusText.text = message.orEmpty()
        binding.statusText.visibility = if (message.isNullOrBlank()) View.GONE else View.VISIBLE
        binding.recyclerView.visibility = if (message.isNullOrBlank()) View.VISIBLE else View.GONE
    }

    private inner class ClientAdapter : RecyclerView.Adapter<ClientViewHolder>() {
        private val items = mutableListOf<ClientProject>()

        fun submit(newItems: List<ClientProject>) {
            items.clear()
            items.addAll(newItems)
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ClientViewHolder {
            return ClientViewHolder(
                ItemDownloadInfoBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            )
        }

        override fun onBindViewHolder(holder: ClientViewHolder, position: Int) {
            holder.bind(items[position])
        }

        override fun getItemCount(): Int = items.size
    }

    private inner class ClientViewHolder(
        private val itemBinding: ItemDownloadInfoBinding
    ) : RecyclerView.ViewHolder(itemBinding.root) {
        fun bind(project: ClientProject) {
            itemBinding.apply {
                titleTextview.text = project.name
                descriptionTextview.text = project.description
                platformTextview.text = if (project.repository != null) "GitHub" else "Official"
                platformImageview.visibility = View.GONE
                thumbnailImageview.setImageResource(R.drawable.ic_profile_mods)
                categoriesLayout.removeAllViews()
                listOf(project.loader, project.supportedVersions).forEach { label ->
                    if (label.isNotBlank()) {
                        categoriesLayout.addView(
                            com.movtery.zalithlauncher.feature.download.InfoAdapter
                                .createCategoryView(itemView.context).apply { text = label }
                        )
                    }
                }
                tagsLayout.removeAllViews()
                val latest = project.releases.firstOrNull()?.tag ?: "Manual download"
                tagsLayout.addView(
                    com.movtery.zalithlauncher.feature.download.InfoAdapter.getTagTextView(
                        itemView.context, R.string.download_info_latest_version, latest
                    )
                )
                val assetCount = project.releases.sumOf { it.assets.size }
                tagsLayout.addView(
                    com.movtery.zalithlauncher.feature.download.InfoAdapter.getTagTextView(
                        itemView.context, R.string.download_info_downloads,
                        if (assetCount > 0) "$assetCount JAR" else "Official site"
                    )
                )
                root.setOnClickListener { showProjectOptions(project) }
            }
        }
    }

    private fun showProjectOptions(project: ClientProject) {
        val assets = project.releases.flatMap { release ->
            release.assets.map { asset -> Pair(release, asset) }
        }
        if (assets.isEmpty()) {
            AlertDialog.Builder(requireContext())
                .setTitle(project.name)
                .setMessage(
                    (if (project.repository == null) {
                        "Đây là client độc lập. KZ Launcher không cài client desktop như một mod .jar. " +
                            "Mở trang chính thức để tải và cài đặt trên nền tảng được hỗ trợ.\n\n"
                    } else {
                        "Repository GitHub không có file .jar phù hợp trong Releases. " +
                            "Hãy tải bản chính thức từ trang dự án.\n\n"
                    }) +
                        "Minecraft: ${project.supportedVersions}\nLoader: ${project.loader}"
                )
                .setPositiveButton(R.string.generic_open) { _, _ -> openExternal(project.downloadUrl) }
                .apply {
                    if (project.repository != null) {
                        setNeutralButton("GitHub source") { _, _ ->
                            openExternal("https://github.com/${project.repository}")
                        }
                    }
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
            return
        }

        val labels = assets.map { (release, asset) ->
            "${release.tag}  •  ${asset.fileName}${detectMcVersion(asset.fileName)?.let { "  •  MC $it" } ?: ""}"
        }.toTypedArray()
        AlertDialog.Builder(requireContext())
            .setTitle("${project.name} — Releases")
            .setItems(labels) { _, index ->
                val (release, asset) = assets[index]
                installAsset(project, release, asset)
            }
            .apply {
                if (project.repository != null) {
                    setNeutralButton("GitHub source") { _, _ ->
                        openExternal("https://github.com/${project.repository}")
                    }
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun installAsset(project: ClientProject, release: ClientRelease, asset: ClientAsset) {
        runCatching {
            val directory = getModsPath()
            if (!directory.exists() && !directory.mkdirs()) {
                throw IllegalStateException("Không thể tạo thư mục mods.")
            }
            val target = File(directory, FileTools.ensureValidFilename(asset.fileName))
            if (target.exists()) {
                AlertDialog.Builder(requireContext())
                    .setTitle("Replace existing client?")
                    .setMessage("${asset.fileName} đã tồn tại. Ghi đè bằng bản ${release.tag}?")
                    .setPositiveButton(R.string.generic_confirm) { _, _ ->
                        downloadAsset(project, release, asset, target)
                    }
                    .setNegativeButton(android.R.string.cancel, null)
                    .show()
            } else {
                downloadAsset(project, release, asset, target)
            }
        }.onFailure { error ->
            Tools.showErrorRemote(error)
        }
    }

    private fun downloadAsset(
        project: ClientProject,
        release: ClientRelease,
        asset: ClientAsset,
        target: File
    ) {
        val progressKey = target.absolutePath
        ProgressLayout.setProgress(progressKey, 0, R.string.generic_waiting)
        val repository = project.repository
            ?: throw IllegalStateException("Client độc lập không thể cài bằng file mod .jar.")
        val version = VersionItem(
            repository,
            release.tag,
            0L,
            Date(),
            listOfNotNull(detectMcVersion(asset.fileName)),
            VersionType.RELEASE,
            target.name,
            null,
            asset.downloadUrl
        )
        InstallHelper.downloadFile(version, target, progressKey)
        Toast.makeText(requireContext(), "Đang tải ${project.name}…", Toast.LENGTH_SHORT).show()
    }

    private fun detectMcVersion(fileName: String): String? {
        val match = Regex("""(?<![0-9])1\.\d+(?:\.\d+)?(?![0-9])""")
            .find(fileName) ?: return null
        return match.value
    }

    private fun openExternal(url: String) {
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure { Tools.showErrorRemote(it) }
    }

    override fun slideIn(animPlayer: AnimPlayer) {
        animPlayer.apply(AnimPlayer.Entry(binding.operateLayout, Animations.BounceInLeft))
            .apply(AnimPlayer.Entry(binding.downloadLayout, Animations.BounceInDown))
    }

    override fun slideOut(animPlayer: AnimPlayer) {
        animPlayer.apply(AnimPlayer.Entry(binding.operateLayout, Animations.FadeOutRight))
            .apply(AnimPlayer.Entry(binding.downloadLayout, Animations.FadeOutUp))
    }

    private data class ClientDefinition(
        val name: String,
        val repository: String?,
        val description: String,
        val loader: String,
        val supportedVersions: String,
        val downloadUrl: String,
        val archived: Boolean = false
    ) {
        fun toProject(releases: List<ClientRelease>) = ClientProject(
            name,
            repository,
            description + (if (archived) " (Archived project)" else "") + " Android/Pojav compatibility chưa được xác minh.",
            loader,
            supportedVersions,
            downloadUrl,
            releases
        )
    }

    private data class ClientProject(
        val name: String,
        val repository: String?,
        val description: String,
        val loader: String,
        val supportedVersions: String,
        val downloadUrl: String,
        val releases: List<ClientRelease>
    )

    private data class ClientRelease(
        val tag: String,
        val assets: List<ClientAsset>,
        val releaseUrl: String?
    )

    private data class ClientAsset(val fileName: String, val downloadUrl: String)

    companion object {
        private val CLIENTS = listOf(
            ClientDefinition(
                "Meteor Client", "MeteorDevelopment/meteor-client",
                "Open-source utility client. Tải trực tiếp từ trang chính thức; GitHub Releases không đính kèm JAR.",
                "Fabric", "26.4.1 hiện tại; archive từ 1.21.4 trở lên",
                "https://meteorclient.com/download"
            ),
            ClientDefinition(
                "LiquidBounce", "CCBlueX/LiquidBounce",
                "Fabric hacked client. GitHub Releases không đính kèm JAR; dùng trang tải chính thức.",
                "Fabric", "26.3; legacy 1.21.11",
                "https://liquidbounce.net/download"
            ),
            ClientDefinition(
                "Wurst Client", "Wurst-Imperium/Wurst7",
                "Wurst 7 — cài như một Fabric mod; GitHub Releases không có JAR.",
                "Fabric", "26.3, 26.2, 26.1.2, 1.21.11",
                "https://www.wurstclient.net/download/"
            ),
            ClientDefinition(
                "FDPClient", "SkidderMC/FDPClient",
                "Hacked client dựa trên LiquidBounce; bản phát hành chính dành cho Minecraft 1.8.9.",
                "Forge", "1.8.9",
                "https://github.com/SkidderMC/FDPClient/releases"
            ),
            ClientDefinition(
                "BleachHack", "BleachDev/BleachHack",
                "Fabric client. Release 1.2.6 có JAR riêng cho từng phiên bản Minecraft.",
                "Fabric", "1.17.1, 1.18.2, 1.19.x, 1.20.4 (theo JAR release 1.2.6)",
                "https://github.com/BleachDev/BleachHack/releases"
            ),
            ClientDefinition(
                "3arthh4ck (Fabric)", "3arthh4ckDevelopment/3arthh4ck-Fabric",
                "Bản tiếp nối cộng đồng của 3arthh4ck; dự án cảnh báo một số module chưa hoàn thiện.",
                "Fabric", "1.20.4 và 1.21",
                "https://github.com/3arthh4ckDevelopment/3arthh4ck-Fabric/releases"
            ),
            ClientDefinition(
                "3arthh4ck Legacy", "3arthqu4ke/3arthh4ck",
                "Client utility cũ; repository đã lưu trữ.",
                "Forge", "1.12.2",
                "https://github.com/3arthqu4ke/3arthh4ck/releases",
                archived = true
            ),
            // Standalone desktop clients with built-in performance features.
            // These are launchers/clients, not installable Minecraft .jar mods.
            ClientDefinition(
                "Lunar Client", null,
                "FPS Boost Client — client độc lập tích hợp tối ưu hiệu năng và nhiều tính năng PvP. Chỉ có installer desktop; không cài trực tiếp vào PojavLauncher.",
                "Standalone • FPS Boost • Windows/macOS/Linux",
                "Minecraft Java 1.7.10 đến các phiên bản mới; chọn trong launcher",
                "https://www.lunarclient.com/download"
            ),
            ClientDefinition(
                "Dawn Client (formerly Feather)", null,
                "FPS Boost Client — kế thừa Feather, tích hợp performance enhancements và mod manager. Chỉ dành cho desktop; không có bản Android chính thức.",
                "Standalone • FPS Boost • Windows/macOS/Linux",
                "Nhiều phiên bản Java; kiểm tra danh sách trong launcher",
                "https://dawn.gg/"
            ),
            ClientDefinition(
                "Laby Client (formerly LabyMod)", null,
                "FPS Boost Client — client desktop tích hợp tối ưu hiệu năng, PvP và hơn 190 tính năng/mod. Trang chính thức ghi rõ chỉ dành cho máy tính.",
                "Standalone • FPS Boost • Windows/macOS/Linux",
                "Forge 1.12.2, 1.20.1–26.3; NeoForge 26.1.2 và 26.3",
                "https://laby.net/client"
            ),
            ClientDefinition(
                "Badlion Client", null,
                "FPS Boost Client — client PvP có tối ưu FPS; hiện được khởi chạy thông qua Lunar Client Launcher, không phải APK Android.",
                "Standalone • FPS Boost • Desktop (qua Lunar)",
                "Nhiều phiên bản Minecraft; chọn trong Lunar Launcher",
                "https://www.badlion.net/en"
            )
        )
    }
}
