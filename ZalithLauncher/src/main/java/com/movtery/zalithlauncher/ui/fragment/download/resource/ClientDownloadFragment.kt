package com.movtery.zalithlauncher.ui.fragment.download.resource

import androidx.fragment.app.Fragment
import com.movtery.zalithlauncher.feature.download.enums.Platform

/**
 * Client projects are distributed as regular Minecraft mods (.jar).
 * Reuse the existing mod version selection and installation pipeline,
 * while defaulting the catalog search to Modrinth's "client" query.
 */
class ClientDownloadFragment(parentFragment: Fragment? = null) : ModDownloadFragment(
    parentFragment,
    "client",
    Platform.MODRINTH
)
