package com.mirageforge.manager.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import com.mirageforge.manager.ui.component.coui.rememberMirageOverscrollEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mirageforge.manager.BuildConfig
import com.mirageforge.manager.R
import com.mirageforge.manager.ui.components.GroupCategoryLabel
import com.mirageforge.manager.ui.components.GroupDivider
import com.mirageforge.manager.ui.components.LargePageHeader
import com.mirageforge.manager.ui.components.MirageGroupCard
import com.mirageforge.manager.ui.components.PreferenceRow
import com.mirageforge.manager.ui.theme.LocalMiragePalette
import com.mirageforge.manager.ui.theme.tr

private data class OpenSourceCredit(
    val name: String,
    val description: String,
    val url: String
)

private val MirageCredits = listOf(
    OpenSourceCredit(
        name = "KernelSU Manager",
        description = "双流派 Miuix / Material 架构与液态玻璃底栏参考",
        url = "https://github.com/tiann/KernelSU"
    ),
    OpenSourceCredit(
        name = "FinaSU",
        description = "COUI 17 光学胶囊底栏、分段组件与现代视觉架构参考",
        url = "https://github.com/FinaSU"
    ),
    OpenSourceCredit(
        name = "Miuix (compose-miuix-ui)",
        description = "HyperOS 风格 Compose 组件与模糊渲染库",
        url = "https://github.com/compose-miuix-ui/miuix"
    ),
    OpenSourceCredit(
        name = "Material-Kolor",
        description = "Material You 动态取色与 SPEC_2025 调色板引擎",
        url = "https://github.com/jordond/MaterialKolor"
    ),
    OpenSourceCredit(
        name = "libsu",
        description = "RootService AIDL 跨进程特权通信框架",
        url = "https://github.com/topjohnwu/libsu"
    )
)

@Composable
fun AboutScreen(
    onBack: () -> Unit
) {
    val palette = LocalMiragePalette.current
    val context = LocalContext.current

    fun openUrl(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    LazyColumn(
        overscrollEffect = rememberMirageOverscrollEffect(),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp)
    ) {
        item {
            LargePageHeader(title = tr("关于", "About"), onBack = onBack)
        }

        // Centered Hero Logo & Brand Block (FinaSU-inspired clean aesthetic)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .shadow(12.dp, RoundedCornerShape(24.dp), ambientColor = palette.accent.copy(alpha = 0.25f))
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.dp, palette.glassBorder, RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_background),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                        contentDescription = "MirageForge Logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(88.dp)
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "MirageForge",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.accentContainer)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · Native Manager",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onAccentContainer
                    )
                }

                Text(
                    text = "千面万象，一念幻化 · 独立原生 Android 管理器",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted
                )
            }
        }

        // Author, License & Repository Card
        item { GroupCategoryLabel("项目信息") }
        item {
            MirageGroupCard {
                PreferenceRow(
                    title = "作者",
                    subtitle = "jjh138792",
                    icon = Icons.Rounded.Person,
                    showChevron = true,
                    onClick = { openUrl("https://github.com/jjh138792") }
                )
                GroupDivider()
                PreferenceRow(
                    title = "开源协议",
                    subtitle = "GPL-3.0 or later (GNU General Public License v3.0+)",
                    icon = Icons.Rounded.Gavel,
                    showChevron = true,
                    onClick = { openUrl("https://www.gnu.org/licenses/gpl-3.0.html") }
                )
                GroupDivider()
                PreferenceRow(
                    title = "项目主页",
                    subtitle = "github.com/jjh138792/MirageForge",
                    icon = Icons.Rounded.Code,
                    showChevron = true,
                    onClick = { openUrl("https://github.com/jjh138792/MirageForge") }
                )
            }
        }

        // Open Source Credits Card
        item { GroupCategoryLabel("开源致谢") }
        item {
            MirageGroupCard {
                MirageCredits.forEachIndexed { idx, credit ->
                    if (idx > 0) GroupDivider()
                    PreferenceRow(
                        title = credit.name,
                        subtitle = credit.description,
                        showChevron = true,
                        onClick = { openUrl(credit.url) }
                    )
                }
            }
        }
    }
}
